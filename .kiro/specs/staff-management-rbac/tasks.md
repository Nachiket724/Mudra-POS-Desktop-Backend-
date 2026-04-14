# Implementation Plan: Staff Management RBAC

## Overview

This plan transforms the SmartServe system from hardcoded roles/capabilities to a fully database-driven RBAC system. Tasks are ordered to build foundational entities first (roles, capabilities), then update the User entity, then build features on top (staff CRUD, attendance, payroll, audit, customer, operational APIs). Each task builds incrementally on the previous.

## Tasks

- [x] 1. Add jqwik dependency and set up RBAC core entities
  - [x] 1.1 Add jqwik property-based testing dependency to pom.xml
    - Add `net.jqwik:jqwik:1.9.1` with test scope
    - _Requirements: Testing Strategy_

  - [x] 1.2 Create CapabilityEntity JPA entity
    - Create `staff/capability/entity/CapabilityEntity.java` with fields: id, name (unique), description
    - Create `staff/capability/repository/CapabilityRepository.java`
    - _Requirements: 2.1_

  - [x] 1.3 Create RoleEntity JPA entity
    - Create `staff/domain/entity/RoleEntity.java` with fields: id, name, restaurant (ManyToOne), systemRole (boolean)
    - Add unique constraint on (name, restaurant_id)
    - Create `staff/domain/repository/RoleEntityRepository.java`
    - _Requirements: 1.1, 1.3_

  - [x] 1.4 Create RoleCapability join entity
    - Create `staff/capability/entity/RoleCapability.java` with fields: id, role (ManyToOne to RoleEntity), capability (ManyToOne to CapabilityEntity)
    - Add unique constraint on (role_id, capability_id)
    - Create `staff/capability/repository/RoleCapabilityRepository.java` with method `findByRoleId(Long roleId)`
    - _Requirements: 2.2, 11.2_

  - [ ]* 1.5 Write property test for role-capability unique constraint
    - **Property 22: Role-capability mapping unique constraint**
    - **Validates: Requirements 11.2**

- [x] 2. Update User entity and migrate from Role enum to RoleEntity
  - [x] 2.1 Extend User entity with new profile fields and RoleEntity FK
    - Add fields: profileImageUrl, address, dateOfBirth, emergencyContact, idProofNumber, deleted (default false)
    - Replace `@Enumerated Role role` with `@ManyToOne RoleEntity roleEntity`
    - Keep existing fields (phone, designation, department, joiningDate, basicSalary, active, mustChangePassword)
    - _Requirements: 3.1, 3.2_

  - [x] 2.2 Update UserRepository with soft-delete and tenant-scoped queries
    - Add `findByRestaurantIdAndDeletedFalse(Long restaurantId)`
    - Add `findByIdAndRestaurantIdAndDeletedFalse(Long id, Long restaurantId)`
    - Add `findByRestaurantIdAndRoleEntityNameAndDeletedFalse(Long restaurantId, String roleName)`
    - Update existing queries to account for deleted flag
    - _Requirements: 3.4, 3.5_

  - [x] 2.3 Delete the old Role enum file and StaffCapability enum file
    - Remove `entity/Role.java`
    - Remove `staff/capability/StaffCapability.java`
    - Update all references throughout the codebase to use RoleEntity and string-based capabilities
    - _Requirements: 3.2_

  - [x] 2.4 Update JwtUtil to use RoleEntity name instead of Role enum
    - Change `user.getRole().name()` to `user.getRoleEntity().getName()`
    - _Requirements: 5.1_

  - [x] 2.5 Update JwtAuthenticationFilter to use RoleEntity name for authorities
    - Change authority creation from `"ROLE_" + user.getRole().name()` to `"ROLE_" + user.getRoleEntity().getName()`
    - _Requirements: 5.2_

  - [x] 2.6 Update SecurityConfig to use dynamic role names
    - Replace `.hasRole("OWNER")` with string-based role checks where needed
    - Maintain backward compatibility for `/api/auth/**` and `/api/public/**`
    - _Requirements: 5.3, 5.4_

  - [x] 2.7 Update UserService (register/login) to use RoleEntity
    - Update register to look up OWNER RoleEntity and assign it
    - Update login to work with RoleEntity
    - _Requirements: 5.1_

  - [ ]* 2.8 Write property test for JWT role claim round-trip
    - **Property 12: JWT role claim round-trip**
    - **Validates: Requirements 5.1**

- [x] 3. Implement CapabilityChecker with caching and data seeder
  - [x] 3.1 Rewrite CapabilityChecker to use database lookups with Spring Cache
    - Add `@EnableCaching` to a config class
    - Implement `requireCapability(String capabilityName)` that loads capabilities from RoleCapabilityRepository
    - Cache by roleId using `@Cacheable("roleCapabilities")`
    - Implement `evictRoleCache(Long roleId)` with `@CacheEvict`
    - OWNER role bypasses all checks (short-circuit before cache/DB)
    - _Requirements: 2.4, 2.5, 2.6, 2.7_

  - [x] 3.2 Create DataSeeder component
    - Implement `ApplicationRunner` that seeds all 36 capabilities (idempotent, check before insert)
    - Create a method to seed default roles and role-capability mappings for a given restaurant
    - Call role seeding from restaurant registration flow
    - _Requirements: 1.1, 2.1, 2.2_

  - [ ]* 3.3 Write property test for OWNER bypasses all capability checks
    - **Property 4: OWNER bypasses all capability checks**
    - **Validates: Requirements 2.7**

  - [ ]* 3.4 Write property test for role-capability resolution round-trip
    - **Property 3: Role-capability resolution round-trip**
    - **Validates: Requirements 2.3, 2.4**

  - [ ]* 3.5 Write property test for capability-gated access denied
    - **Property 6: Capability-gated access denied**
    - **Validates: Requirements 9.11**

- [x] 4. Checkpoint - Ensure RBAC core compiles and tests pass
  - Ensure all tests pass, ask the user if questions arise.

- [x] 5. Implement RoleService and role management API
  - [x] 5.1 Create RoleService with CRUD operations
    - `getRolesForRestaurant(Long restaurantId)` — returns roles filtered by restaurantId
    - `createRole(String name, Long restaurantId)` — creates custom role, checks uniqueness
    - `deleteRole(Long roleId, Long restaurantId)` — prevents system role deletion
    - `updateRoleCapabilities(Long roleId, Set<Long> capabilityIds, Long restaurantId)` — updates mappings, evicts cache
    - _Requirements: 1.2, 1.3, 1.4, 1.5, 2.3_

  - [x] 5.2 Create RoleController with endpoints
    - `GET /api/staff/roles` — list roles
    - `POST /api/staff/roles` — create custom role
    - `DELETE /api/staff/roles/{id}` — delete role (not system roles)
    - `PUT /api/staff/roles/{id}/capabilities` — update role capabilities
    - All endpoints require OWNER role or STAFF_CREATE/STAFF_UPDATE capability
    - _Requirements: 1.2, 1.4, 2.3_

  - [ ]* 5.3 Write property test for role name uniqueness per restaurant
    - **Property 2: Role name uniqueness per restaurant**
    - **Validates: Requirements 1.3**

- [x] 6. Rewrite StaffService with RBAC and soft-delete
  - [x] 6.1 Rewrite StaffService CRUD operations
    - `createStaff` — accepts roleId, generates temp password, sets mustChangePassword=true, calls AuditLogService
    - `updateStaff` — validates capability, persists changes, calls AuditLogService for salary changes
    - `softDeleteStaff` — sets deleted=true, blocks OWNER deletion, calls AuditLogService
    - `restoreStaff` — sets deleted=false
    - `resetPassword` — generates new temp password, sets mustChangePassword=true, calls AuditLogService
    - `getStaff` — returns non-deleted staff for restaurant
    - `getMyProfile` — returns current user's profile
    - Update `CreateStaffRequestDTO` to include roleId and new profile fields
    - Create `UpdateStaffRequestDTO`
    - Update `StaffResponseDTO` to include new fields and role name
    - _Requirements: 4.1, 4.2, 4.3, 4.4, 4.5, 4.6_

  - [x] 6.2 Implement profile photo upload
    - Add endpoint `POST /api/staff/{id}/photo` accepting multipart file
    - Store file locally in a configurable directory
    - Persist URL in profileImageUrl field
    - _Requirements: 4.7_

  - [x] 6.3 Update StaffController with new endpoints
    - `PUT /api/staff/{id}` — update staff (requires STAFF_UPDATE)
    - `PUT /api/staff/{id}/soft-delete` — soft delete (requires STAFF_SOFT_DELETE)
    - `PUT /api/staff/{id}/restore` — restore (requires STAFF_RESTORE)
    - `POST /api/staff/{id}/reset-password` — reset password (requires STAFF_RESET_PASSWORD)
    - `POST /api/staff/{id}/photo` — upload photo
    - Update existing endpoints to use capability checks instead of @PreAuthorize
    - _Requirements: 4.1, 4.2, 4.3, 4.5, 4.6, 4.7_

  - [ ]* 6.4 Write property test for staff creation assigns role and temp password
    - **Property 7: Staff creation assigns role and sets temporary password**
    - **Validates: Requirements 3.3, 4.1**

  - [ ]* 6.5 Write property test for soft-delete excludes from queries
    - **Property 8: Soft-deleted users excluded from default queries**
    - **Validates: Requirements 3.4**

  - [ ]* 6.6 Write property test for soft-delete/restore round-trip
    - **Property 9: Soft-delete and restore round-trip**
    - **Validates: Requirements 4.3, 4.5**

  - [ ]* 6.7 Write property test for password reset
    - **Property 11: Password reset sets mustChangePassword**
    - **Validates: Requirements 4.6**

- [x] 7. Implement AuditLogService
  - [x] 7.1 Create AuditLog entity and repository
    - Create `common/audit/AuditLog.java` with fields: id, restaurantId, performedByUserId, targetUserId, action, entityType, entityId, beforeValue (TEXT), afterValue (TEXT), timestamp
    - Create `common/audit/AuditLogRepository.java` with `findByRestaurantIdOrderByTimestampDesc`
    - Add index on restaurant_id
    - _Requirements: 8.6, 8.7_

  - [x] 7.2 Create AuditLogService
    - Implement `log(String action, String entityType, Long entityId, Long targetUserId, String beforeValue, String afterValue)` — auto-populates restaurantId and performedByUserId from SecurityUtil
    - Use Jackson ObjectMapper to serialize before/after values to JSON
    - _Requirements: 8.1, 8.2, 8.3, 8.4, 8.5_

  - [x] 7.3 Wire AuditLogService calls into StaffService
    - Add audit logging to: createStaff, updateStaff (salary changes), softDeleteStaff, resetPassword
    - Ensure password values are never included in audit log JSON
    - _Requirements: 8.1, 8.2, 8.4, 8.5_

  - [ ]* 7.4 Write property test for audit log creation
    - **Property 19: Audit log creation for auditable operations**
    - **Validates: Requirements 8.1, 8.2, 8.3, 8.5**

  - [ ]* 7.5 Write property test for audit log excludes passwords
    - **Property 20: Audit log excludes password values**
    - **Validates: Requirements 8.4**

- [x] 8. Checkpoint - Ensure staff CRUD and audit logging tests pass
  - Ensure all tests pass, ask the user if questions arise.

- [x] 9. Rewrite attendance system for multi-session support
  - [x] 9.1 Create AttendanceSession and AttendanceDaySummary entities
    - Create `staff/attendance/entity/AttendanceSession.java` — replaces old StaffAttendance
    - Create `staff/attendance/entity/AttendanceDaySummary.java`
    - Create repositories for both with tenant-scoped queries
    - Add unique constraint on (staff_id, clock_in) for AttendanceSession
    - Add index on (staff_id, date) for AttendanceDaySummary
    - Remove old `StaffAttendance` entity and `StaffAttendanceRepository`
    - _Requirements: 6.1, 6.4, 11.3, 11.4_

  - [x] 9.2 Rewrite AttendanceService for multi-session
    - `clockIn()` — creates new session, rejects if open session exists, calls AuditLogService
    - `clockOut()` — closes most recent open session, computes duration, updates day summary, calls AuditLogService
    - `computeDaySummary(Long staffId, LocalDate date)` — aggregates sessions, computes totalHours, overtimeHours, status
    - `getMyAttendance(from, to)` — returns day summaries for current user
    - `getAllAttendance(from, to)` — returns day summaries for all staff (requires ATTENDANCE_VIEW_ALL)
    - _Requirements: 6.1, 6.2, 6.3, 6.4, 6.5, 6.6, 6.7_

  - [x] 9.3 Update StaffAttendanceController
    - Update endpoints to use new AttendanceService
    - Add date range query parameters for attendance listing
    - Wire capability checks (ATTENDANCE_SELF, ATTENDANCE_VIEW_ALL)
    - _Requirements: 6.6, 6.7_

  - [ ]* 9.4 Write property test for clock-in creates session
    - **Property 13: Clock-in creates a new attendance session**
    - **Validates: Requirements 6.1**

  - [ ]* 9.5 Write property test for clock-out computes duration
    - **Property 14: Clock-out computes session duration**
    - **Validates: Requirements 6.2**

  - [ ]* 9.6 Write property test for multiple sessions per day
    - **Property 15: Multiple completed sessions per day**
    - **Validates: Requirements 6.4**

  - [ ]* 9.7 Write property test for day summary aggregation
    - **Property 16: Day summary aggregation**
    - **Validates: Requirements 6.5**

- [x] 10. Implement PayrollService
  - [x] 10.1 Create PayrollService and PayrollDTO
    - Create `staff/payroll/PayrollService.java`
    - Create `staff/payroll/PayrollDTO.java` with fields: staffId, staffName, year, month, basicSalary, totalWorkingDays, presentDays, absentDays, totalOvertimeHours, dailyRate, hourlyRate, absenceDeduction, overtimeBonus, netSalary
    - Implement `calculateMonthlyPayroll(int year, int month)` — computes payroll for all active staff
    - Implement `getMyPayroll(int year, int month)` — returns current user's payroll
    - Implement `getAllPayroll(int year, int month)` — returns all staff payroll (requires PAYROLL_VIEW_ALL)
    - All monetary calculations use BigDecimal with RoundingMode.HALF_UP
    - _Requirements: 7.1, 7.2, 7.3, 7.4, 7.5_

  - [x] 10.2 Create PayrollController
    - `POST /api/staff/payroll/calculate?year=&month=` — requires PAYROLL_MANAGE
    - `GET /api/staff/payroll/me?year=&month=` — requires PAYROLL_VIEW_SELF
    - `GET /api/staff/payroll?year=&month=` — requires PAYROLL_VIEW_ALL
    - _Requirements: 7.1, 7.6, 7.7_

  - [ ]* 10.3 Write property test for payroll computation formula
    - **Property 18: Payroll computation formula**
    - **Validates: Requirements 7.1, 7.2, 7.3, 7.4**

  - [ ]* 10.4 Write property test for self-view returns only own records
    - **Property 17: Self-view returns only own records**
    - **Validates: Requirements 6.7, 7.6**

- [x] 11. Implement CustomerService and API
  - [x] 11.1 Create Customer entity, repository, service, and controller
    - Create `customer/entity/Customer.java` with fields: id, restaurant (ManyToOne), name, phone, email, address
    - Create `customer/repository/CustomerRepository.java` with `findByRestaurantId`
    - Create `customer/service/CustomerService.java` with create, update, list (all tenant-scoped)
    - Create `customer/controller/CustomerController.java` with endpoints:
      - `POST /api/customers` — requires CUSTOMER_CREATE
      - `PUT /api/customers/{id}` — requires CUSTOMER_UPDATE
      - `GET /api/customers` — requires CUSTOMER_VIEW
    - Create DTOs: CreateCustomerDTO, UpdateCustomerDTO, CustomerDTO
    - _Requirements: 10.1, 10.2, 10.3, 10.4_

  - [ ]* 11.2 Write property test for customer CRUD with tenant scoping
    - **Property 21: Customer CRUD with tenant scoping**
    - **Validates: Requirements 10.1, 10.2, 10.3**

- [x] 12. Update operational APIs to use database-driven capability checks
  - [x] 12.1 Update OperationalOrderService
    - Replace `StaffCapability.ORDER_VIEW` with `"ORDER_VIEW"` string
    - Replace `StaffCapability.ORDER_UPDATE` with `"ORDER_UPDATE"` string
    - Add new operations: createOrder (ORDER_CREATE), cancelOrder (ORDER_CANCEL)
    - _Requirements: 9.1, 9.2, 9.3, 9.4_

  - [x] 12.2 Update OperationalDishService
    - Replace `StaffCapability.DISH_VIEW` with `"DISH_VIEW"` string
    - Replace `StaffCapability.DISH_TOGGLE` with `"DISH_TOGGLE_AVAILABILITY"` string
    - Add markOutOfStock operation (DISH_MARK_OUT_OF_STOCK)
    - _Requirements: 9.9, 9.10_

  - [x] 12.3 Create OperationalTableService
    - Implement table operations: viewTables (TABLE_VIEW), openTable (TABLE_OPEN), closeTable (TABLE_CLOSE), transferTable (TABLE_TRANSFER), mergeTables (TABLE_MERGE), updateGuests (TABLE_UPDATE_GUESTS)
    - All operations check capabilities via CapabilityChecker
    - All queries filter by restaurantId
    - _Requirements: 9.5, 9.6, 9.7_

  - [x] 12.4 Create OperationalMenuService
    - Implement menu operations: viewMenus (MENU_VIEW), manageMenu (MENU_MANAGE)
    - _Requirements: 9.8_

  - [x] 12.5 Update StaffOperationsFacade and StaffOperationsFacadeImpl
    - Update to use string-based capability names
    - Add new facade methods for new operations
    - _Requirements: 9.1-9.10_

  - [x] 12.6 Update operational controllers (StaffOrderController, StaffDishController)
    - Add new endpoints for create order, cancel order, mark out of stock
    - Create new controllers for table and menu operations if needed
    - _Requirements: 9.1-9.10_

  - [ ]* 12.7 Write property test for capability-gated access granted
    - **Property 5: Capability-gated access granted**
    - **Validates: Requirements 9.1, 9.2, 9.3, 9.4, 9.5, 9.6, 9.7, 9.8, 9.9, 9.10**

- [x] 13. Implement tenant isolation and add database indexes
  - [x] 13.1 Add database indexes for all tenant-scoped tables
    - Add `@Index` annotations on restaurantId columns for: users, roles, attendance_sessions, attendance_day_summary, audit_logs, customers
    - Verify composite unique constraints are in place
    - _Requirements: 11.1, 11.2, 11.3, 11.4_

  - [ ]* 13.2 Write property test for tenant isolation
    - **Property 1: Tenant isolation across all entity types**
    - **Validates: Requirements 1.4, 3.5, 6.6, 7.7, 8.7, 9.1, 9.5, 9.8, 9.9, 10.3**

- [x] 14. Final checkpoint - Ensure all tests pass
  - Ensure all tests pass, ask the user if questions arise.

## Notes

- Tasks marked with `*` are optional and can be skipped for faster MVP
- Each task references specific requirements for traceability
- Checkpoints ensure incremental validation
- Property tests validate universal correctness properties using jqwik
- Unit tests validate specific examples and edge cases
- The old `Role` enum and `StaffCapability` enum are removed in task 2.3 — all subsequent tasks use database-driven entities
