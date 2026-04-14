# Requirements Document

## Introduction

This document specifies the requirements for a production-ready Staff Management module with a fully database-driven Role-Based Access Control (RBAC) system for the SmartServe AI-Powered Restaurant Management System. The existing codebase uses a hardcoded `Role` enum (`OWNER`, `STAFF`) and a hardcoded `StaffCapability` enum with an in-memory `CapabilityChecker`. This feature replaces those with database-driven entities (`roles`, `capabilities`, `role_capabilities` tables), adds granular staff roles (MANAGER, WAITER, CHEF, CASHIER), extends the User entity with additional profile fields, introduces multi-session attendance with overtime detection, payroll calculation, audit logging, customer management, and dynamic capability-checked operational APIs for orders, tables, menus, and dishes. All data is tenant-isolated by `restaurantId`.

## Glossary

- **System**: The SmartServe Restaurant Management backend application (Spring Boot 3, PostgreSQL, JPA/Hibernate)
- **User_Entity**: The JPA entity mapped to the `users` table, representing any authenticated person (owner or staff)
- **Role_Entity**: A JPA entity mapped to the `roles` table, replacing the current `Role` enum; stores role name and restaurant association
- **Capability_Entity**: A JPA entity mapped to the `capabilities` table, storing a unique capability name and description
- **Role_Capability_Mapping**: A JPA join entity or join table (`role_capabilities`) linking Role_Entity to Capability_Entity
- **Capability_Checker**: The service component that resolves a user's capabilities from the database (with caching) and enforces access control
- **Attendance_Session**: A JPA entity mapped to `attendance_sessions`, representing a single clock-in/clock-out period within a day
- **Attendance_Day_Summary**: A JPA entity mapped to `attendance_day_summary`, aggregating all sessions for a staff member on a given date
- **Audit_Log**: A JPA entity mapped to `audit_logs`, recording before/after JSON snapshots of significant operations
- **Customer_Entity**: A JPA entity mapped to `customers`, storing customer profile data per restaurant
- **Payroll_Record**: A computed or persisted structure representing monthly payroll for a staff member, including absence deductions and overtime bonuses
- **Tenant_Isolation**: The constraint that all database queries filter by `restaurantId` extracted from the JWT
- **OWNER_Role**: A system-seeded role that bypasses all capability checks
- **Soft_Delete**: Setting a `deleted` flag to `true` instead of removing the database row

## Requirements

### Requirement 1: Database-Driven Role Management

**User Story:** As a restaurant owner, I want roles stored in the database with per-restaurant customization, so that I can create custom roles beyond the default system roles.

#### Acceptance Criteria

1. WHEN the System starts for a new restaurant, THE System SHALL seed default roles (OWNER, MANAGER, WAITER, CHEF, CASHIER) into the Role_Entity table for that restaurant
2. WHEN an owner creates a custom role, THE System SHALL persist the new Role_Entity with the associated restaurantId
3. THE System SHALL store each Role_Entity with a unique name scoped to the restaurantId
4. WHEN a role is queried, THE System SHALL return only roles belonging to the requesting user's restaurantId
5. THE System SHALL prevent deletion of the OWNER_Role for any restaurant

### Requirement 2: Database-Driven Capability Management

**User Story:** As a restaurant owner, I want capabilities stored in the database and mapped to roles, so that I can customize what each role is allowed to do.

#### Acceptance Criteria

1. WHEN the System starts, THE System SHALL seed all defined capabilities (PROFILE_VIEW_SELF, PROFILE_EDIT_SELF, PROFILE_UPLOAD_PHOTO, ATTENDANCE_SELF, PASSWORD_CHANGE_SELF, ORDER_VIEW, ORDER_CREATE, ORDER_UPDATE, ORDER_CANCEL, ORDER_ASSIGN_SELF, ORDER_ADD_NOTE, ORDER_MARK_PRIORITY, TABLE_VIEW, TABLE_OPEN, TABLE_CLOSE, TABLE_TRANSFER, TABLE_MERGE, TABLE_UPDATE_GUESTS, MENU_VIEW, DISH_VIEW, DISH_TOGGLE_AVAILABILITY, DISH_MARK_OUT_OF_STOCK, MENU_MANAGE, PROFILE_VIEW_ALL, ATTENDANCE_VIEW_ALL, ATTENDANCE_APPROVE_LEAVE, PAYROLL_VIEW_SELF, PAYROLL_VIEW_ALL, PAYROLL_MANAGE, STAFF_CREATE, STAFF_UPDATE, STAFF_SOFT_DELETE, STAFF_RESTORE, STAFF_RESET_PASSWORD, CUSTOMER_CREATE, CUSTOMER_UPDATE, CUSTOMER_VIEW) into the Capability_Entity table
2. WHEN the System seeds default roles, THE System SHALL create default Role_Capability_Mapping entries assigning appropriate capabilities to each default role
3. WHEN an owner updates a role's capabilities, THE System SHALL persist the updated Role_Capability_Mapping entries for that role
4. THE Capability_Checker SHALL resolve a user's capabilities by loading the Role_Capability_Mapping from the database for the user's assigned role
5. THE Capability_Checker SHALL cache capability lookups per role to avoid repeated database queries
6. WHEN a cached role's capabilities are modified, THE System SHALL invalidate the cache entry for that role
7. WHEN the OWNER_Role is the user's role, THE Capability_Checker SHALL bypass all capability checks and grant access

### Requirement 3: User Entity Extension and Role Assignment

**User Story:** As a restaurant owner, I want staff profiles to include detailed personal and employment information, so that I can manage my workforce comprehensively.

#### Acceptance Criteria

1. THE User_Entity SHALL include the fields: profileImageUrl, phone, address, dateOfBirth, emergencyContact, idProofNumber, joiningDate, basicSalary, active, and deleted
2. THE User_Entity SHALL reference a Role_Entity (database foreign key) instead of the current Role enum
3. WHEN a staff member is created, THE System SHALL assign exactly one Role_Entity to the User_Entity
4. WHEN the User_Entity is queried, THE System SHALL exclude records where deleted is true unless explicitly requested
5. THE System SHALL enforce that all User_Entity queries filter by restaurantId

### Requirement 4: Staff Core Operations

**User Story:** As a restaurant owner or manager, I want to create, update, soft-delete, restore, and reset passwords for staff members, so that I can manage the staff lifecycle.

#### Acceptance Criteria

1. WHEN a user with STAFF_CREATE capability creates a staff member, THE System SHALL persist the User_Entity with a generated temporary password and mustChangePassword set to true
2. WHEN a user with STAFF_UPDATE capability updates a staff member, THE System SHALL persist the modified fields on the User_Entity
3. WHEN a user with STAFF_SOFT_DELETE capability soft-deletes a staff member, THE System SHALL set the deleted flag to true on the User_Entity
4. WHEN a user attempts to soft-delete a user with the OWNER_Role, THE System SHALL reject the operation with an error
5. WHEN a user with STAFF_RESTORE capability restores a soft-deleted staff member, THE System SHALL set the deleted flag to false on the User_Entity
6. WHEN a user with STAFF_RESET_PASSWORD capability resets a staff member's password, THE System SHALL generate a new temporary password and set mustChangePassword to true
7. WHEN a staff member uploads a profile photo, THE System SHALL store the file locally and persist the file URL in the profileImageUrl field of the User_Entity

### Requirement 5: JWT and Security Integration

**User Story:** As a developer, I want the JWT and security layer to work with database-driven roles, so that authentication and authorization remain seamless.

#### Acceptance Criteria

1. WHEN a JWT is generated, THE System SHALL include the user's role name (from Role_Entity) in the token claims
2. WHEN the JwtAuthenticationFilter processes a request, THE System SHALL set the Spring Security authority from the user's Role_Entity name
3. WHEN the SecurityConfig authorizes requests, THE System SHALL use role names from the database rather than hardcoded enum values
4. THE System SHALL maintain backward compatibility with existing `/api/auth/**` and `/api/public/**` endpoints

### Requirement 6: Multi-Session Attendance

**User Story:** As a staff member, I want to clock in and out multiple times per day, so that split shifts and breaks are tracked accurately.

#### Acceptance Criteria

1. WHEN a staff member clocks in, THE System SHALL create a new Attendance_Session with the current timestamp
2. WHEN a staff member clocks out, THE System SHALL update the most recent open Attendance_Session with the clock-out timestamp and computed duration
3. IF a staff member attempts to clock in while an open Attendance_Session exists, THEN THE System SHALL reject the request with an error indicating an existing open session
4. THE System SHALL allow multiple completed Attendance_Sessions per staff member per day
5. WHEN all sessions for a day are completed, THE System SHALL compute or update the Attendance_Day_Summary with total hours, overtime hours (hours exceeding 8), and attendance status (PRESENT, ABSENT, HALF_DAY, OVERTIME)
6. WHEN a user with ATTENDANCE_VIEW_ALL capability requests attendance records, THE System SHALL return attendance data for all staff in the restaurant
7. WHEN a staff member with ATTENDANCE_SELF capability requests attendance records, THE System SHALL return only that staff member's attendance data

### Requirement 7: Payroll Calculation

**User Story:** As a restaurant owner or manager, I want monthly payroll calculated automatically, so that salary processing accounts for absences and overtime.

#### Acceptance Criteria

1. WHEN a user with PAYROLL_MANAGE capability triggers payroll calculation for a given month, THE System SHALL compute each staff member's payroll based on basicSalary, working days, absent days, and overtime hours
2. THE System SHALL calculate absence deductions as (basicSalary / total working days in month) multiplied by absent days
3. THE System SHALL calculate overtime bonus as (basicSalary / total working days in month / 8) multiplied by total overtime hours
4. THE System SHALL compute net salary as basicSalary minus absence deduction plus overtime bonus
5. THE System SHALL use BigDecimal for all monetary calculations
6. WHEN a staff member with PAYROLL_VIEW_SELF capability requests payroll, THE System SHALL return only that staff member's payroll records
7. WHEN a user with PAYROLL_VIEW_ALL capability requests payroll, THE System SHALL return payroll records for all staff in the restaurant

### Requirement 8: Audit Logging

**User Story:** As a restaurant owner, I want an audit trail of significant staff operations, so that I can review changes for accountability.

#### Acceptance Criteria

1. WHEN a staff member is created, THE System SHALL record an Audit_Log entry with action STAFF_CREATED and the afterValue as JSON
2. WHEN a staff member's salary is updated, THE System SHALL record an Audit_Log entry with action SALARY_UPDATED, beforeValue, and afterValue as JSON
3. WHEN a staff member clocks in or out, THE System SHALL record an Audit_Log entry with action ATTENDANCE_CLOCK_IN or ATTENDANCE_CLOCK_OUT
4. WHEN a staff member's password is reset, THE System SHALL record an Audit_Log entry with action PASSWORD_RESET (without storing password values)
5. WHEN a staff member is deactivated or soft-deleted, THE System SHALL record an Audit_Log entry with action STAFF_DEACTIVATED or STAFF_DELETED
6. THE Audit_Log SHALL store: id, restaurantId, performedByUserId, targetUserId, action, entityType, entityId, beforeValue (JSON), afterValue (JSON), and timestamp
7. THE System SHALL filter all Audit_Log queries by restaurantId

### Requirement 9: Operational APIs with Dynamic Capability Checks

**User Story:** As a staff member, I want to perform order, table, menu, and dish operations based on my role's capabilities, so that access is enforced dynamically from the database.

#### Acceptance Criteria

1. WHEN a user with ORDER_VIEW capability requests orders, THE System SHALL return orders for the user's restaurant
2. WHEN a user with ORDER_CREATE capability creates an order, THE System SHALL persist the order for the user's restaurant
3. WHEN a user with ORDER_UPDATE capability updates an order status, THE System SHALL persist the status change
4. WHEN a user with ORDER_CANCEL capability cancels an order, THE System SHALL update the order status to CANCELLED
5. WHEN a user with TABLE_VIEW capability requests tables, THE System SHALL return tables for the user's restaurant
6. WHEN a user with TABLE_OPEN capability opens a table, THE System SHALL create or update the table session
7. WHEN a user with TABLE_CLOSE capability closes a table, THE System SHALL close the table session
8. WHEN a user with MENU_VIEW capability requests menus, THE System SHALL return menus for the user's restaurant
9. WHEN a user with DISH_VIEW capability requests dishes, THE System SHALL return dishes for the user's restaurant
10. WHEN a user with DISH_TOGGLE_AVAILABILITY capability toggles a dish, THE System SHALL update the dish availability
11. WHEN a user without the required capability attempts an operation, THE System SHALL reject the request with a 403 Forbidden response

### Requirement 10: Customer Management

**User Story:** As a staff member with customer capabilities, I want to create, update, and view customer records, so that the restaurant can track its clientele.

#### Acceptance Criteria

1. WHEN a user with CUSTOMER_CREATE capability creates a customer, THE System SHALL persist the Customer_Entity with the restaurant's restaurantId
2. WHEN a user with CUSTOMER_UPDATE capability updates a customer, THE System SHALL persist the modified fields on the Customer_Entity
3. WHEN a user with CUSTOMER_VIEW capability requests customers, THE System SHALL return only customers belonging to the user's restaurantId
4. THE Customer_Entity SHALL include: id, restaurantId, name, phone, email, and address

### Requirement 11: Database Schema and Indexing

**User Story:** As a developer, I want proper database schema with indexes, so that queries perform well under production load.

#### Acceptance Criteria

1. THE System SHALL create indexes on restaurantId columns for all tenant-scoped tables (users, roles, attendance_sessions, attendance_day_summary, audit_logs, customers)
2. THE System SHALL create a composite unique constraint on (role_id, capability_id) in the role_capabilities table
3. THE System SHALL create a composite unique constraint on (staff_id, clock_in) in the attendance_sessions table to prevent duplicate sessions
4. THE System SHALL create an index on (staff_id, date) in the attendance_day_summary table
5. THE System SHALL use Flyway or JPA auto-DDL to manage schema creation consistently
