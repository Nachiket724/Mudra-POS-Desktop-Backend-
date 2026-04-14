# Design Document: Staff Management RBAC

## Overview

This design transforms the SmartServe Restaurant Management System from a hardcoded two-role model (`OWNER`/`STAFF` enum, in-memory capability set) to a fully database-driven RBAC system. The core change is replacing the `Role` enum and `StaffCapability` enum with JPA entities (`roles`, `capabilities`, `role_capabilities`) that are queried at runtime and cached. The `User` entity gains additional profile fields and a foreign key to the `roles` table. The existing `CapabilityChecker` is rewritten to resolve capabilities from the database with Spring Cache. The attendance system is redesigned from single-session-per-day to multi-session with daily summaries. Payroll calculation, audit logging, and customer management are added as new modules. All existing operational APIs (orders, dishes, tables) are updated to use the new database-driven capability checker.

## Architecture

The system follows the existing modular monolith pattern within a single Spring Boot 3 application. Each domain module (staff, orders, table, menu, customer) owns its entities, repositories, services, and controllers. Cross-module communication happens through service interfaces, never direct repository access.

```mermaid
graph TB
    subgraph "Security Layer"
        JWT[JwtAuthenticationFilter]
        SC[SecurityConfig]
        SU[SecurityUtil]
    end

    subgraph "RBAC Core"
        RE[Role Entity]
        CE[Capability Entity]
        RCM[Role-Capability Mapping]
        CC[CapabilityChecker]
        CACHE[Spring Cache - Role Capabilities]
    end

    subgraph "Staff Module"
        SCTRL[StaffController]
        SS[StaffService]
        ACTRL[AttendanceController]
        AS[AttendanceService]
        PCTRL[PayrollController]
        PS[PayrollService]
    end

    subgraph "Operations Module"
        OCTRL[StaffOrderController]
        OOS[OperationalOrderService]
        DCTRL[StaffDishController]
        ODS[OperationalDishService]
        TCTRL[TableController]
        OTS[OperationalTableService]
    end

    subgraph "Audit Module"
        AL[AuditLogService]
        ALE[AuditLog Entity]
    end

    subgraph "Customer Module"
        CCTRL[CustomerController]
        CS[CustomerService]
        CUE[Customer Entity]
    end

    JWT --> SU
    SU --> CC
    CC --> CACHE
    CACHE --> RCM
    RCM --> RE
    RCM --> CE

    SCTRL --> SS
    SS --> CC
    SS --> AL
    ACTRL --> AS
    AS --> CC
    AS --> AL
    PCTRL --> PS
    PS --> CC

    OCTRL --> OOS
    OOS --> CC
    DCTRL --> ODS
    ODS --> CC
    TCTRL --> OTS
    OTS --> CC

    CCTRL --> CS
    CS --> CC
```

### Key Architectural Decisions

1. **Single role per user**: Each `User` has exactly one `Role` FK. This keeps the model simple and matches the requirement. Multi-role can be added later by introducing a join table.
2. **Capabilities are global, role-capability mappings are per-restaurant**: The `capabilities` table is a system-wide reference table. The `role_capabilities` table links restaurant-scoped roles to capabilities.
3. **OWNER bypass at CapabilityChecker level**: The checker short-circuits for OWNER role, never hitting the cache or DB.
4. **Spring Cache for capability lookups**: Keyed by `roleId`, invalidated on role-capability mutation.
5. **Audit logging via service calls**: Not AOP-based. Explicit `AuditLogService.log(...)` calls in service methods for full control over what gets logged and what before/after values are captured.
6. **Soft delete via `deleted` boolean**: Queries default to `deleted = false`. Restore sets it back.
7. **Multi-session attendance**: Replaces the current single-session `StaffAttendance` entity with `AttendanceSession` (multiple per day) and `AttendanceDaySummary` (aggregated).

## Components and Interfaces

### 1. RBAC Core Components

#### RoleEntity
```java
@Entity
@Table(name = "roles", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"name", "restaurant_id"})
})
public class RoleEntity {
    Long id;
    String name;                    // e.g. "OWNER", "MANAGER", "WAITER", custom names
    @ManyToOne Restaurant restaurant;
    boolean systemRole;             // true for seeded roles, prevents deletion
}
```

#### CapabilityEntity
```java
@Entity
@Table(name = "capabilities")
public class CapabilityEntity {
    Long id;
    @Column(unique = true)
    String name;                    // e.g. "ORDER_VIEW", "STAFF_CREATE"
    String description;
}
```

#### RoleCapabilityMapping
```java
@Entity
@Table(name = "role_capabilities", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"role_id", "capability_id"})
})
public class RoleCapability {
    Long id;
    @ManyToOne RoleEntity role;
    @ManyToOne CapabilityEntity capability;
}
```

#### CapabilityChecker (rewritten)
```java
@Component
public class CapabilityChecker {
    // Loads capabilities for a role from DB, cached by roleId
    // OWNER role bypasses all checks
    void requireCapability(String capabilityName);
    boolean hasCapability(User user, String capabilityName);
    Set<String> getCapabilitiesForRole(Long roleId);
    void evictRoleCache(Long roleId);
}
```

#### RoleService
```java
@Service
public class RoleService {
    List<RoleDTO> getRolesForRestaurant(Long restaurantId);
    RoleDTO createRole(String name, Long restaurantId);
    void deleteRole(Long roleId, Long restaurantId);  // prevents system role deletion
    void updateRoleCapabilities(Long roleId, Set<Long> capabilityIds, Long restaurantId);
}
```

#### DataSeeder
```java
@Component
public class DataSeeder implements ApplicationRunner {
    // Seeds capabilities (global, idempotent)
    // Seeds default roles per restaurant on first restaurant creation
    // Seeds role-capability mappings for default roles
}
```

### 2. Staff Module Components

#### StaffService (rewritten)
```java
@Service
public class StaffService {
    CreateStaffResponseDTO createStaff(CreateStaffRequestDTO dto);
    StaffResponseDTO updateStaff(Long staffId, UpdateStaffRequestDTO dto);
    void softDeleteStaff(Long staffId);
    StaffResponseDTO restoreStaff(Long staffId);
    ResetPasswordResponseDTO resetPassword(Long staffId);
    StaffResponseDTO uploadProfilePhoto(Long staffId, MultipartFile file);
    List<StaffResponseDTO> getStaff();
    StaffResponseDTO getMyProfile();
}
```

#### AttendanceService (rewritten for multi-session)
```java
@Service
public class AttendanceService {
    AttendanceSessionDTO clockIn();
    AttendanceSessionDTO clockOut();
    List<AttendanceDaySummaryDTO> getMyAttendance(LocalDate from, LocalDate to);
    List<AttendanceDaySummaryDTO> getAllAttendance(LocalDate from, LocalDate to);
    AttendanceDaySummary computeDaySummary(Long staffId, LocalDate date);
}
```

#### PayrollService
```java
@Service
public class PayrollService {
    List<PayrollDTO> calculateMonthlyPayroll(int year, int month);
    PayrollDTO getMyPayroll(int year, int month);
    List<PayrollDTO> getAllPayroll(int year, int month);
}
```

### 3. Audit Module

#### AuditLogService
```java
@Service
public class AuditLogService {
    void log(String action, String entityType, Long entityId,
             Long targetUserId, String beforeValue, String afterValue);
    List<AuditLogDTO> getAuditLogs(Long restaurantId, Pageable pageable);
}
```

### 4. Customer Module

#### CustomerService
```java
@Service
public class CustomerService {
    CustomerDTO createCustomer(CreateCustomerDTO dto);
    CustomerDTO updateCustomer(Long customerId, UpdateCustomerDTO dto);
    List<CustomerDTO> getCustomers();
}
```

### 5. Updated Operational Services

The existing `OperationalOrderService` and `OperationalDishService` are updated to use string-based capability names instead of the `StaffCapability` enum. A new `OperationalTableService` is added.

```java
// Before:
capabilityChecker.requireCapability(StaffCapability.ORDER_VIEW);
// After:
capabilityChecker.requireCapability("ORDER_VIEW");
```

## Data Models

### Entity Relationship Diagram

```mermaid
erDiagram
    Restaurant ||--o{ User : "has staff"
    Restaurant ||--o{ RoleEntity : "has roles"
    Restaurant ||--o{ AttendanceSession : "has sessions"
    Restaurant ||--o{ AttendanceDaySummary : "has summaries"
    Restaurant ||--o{ AuditLog : "has logs"
    Restaurant ||--o{ Customer : "has customers"

    User }o--|| RoleEntity : "assigned to"
    User ||--o{ AttendanceSession : "records"
    User ||--o{ AttendanceDaySummary : "summarized by"

    RoleEntity ||--o{ RoleCapability : "has"
    CapabilityEntity ||--o{ RoleCapability : "assigned via"

    User {
        Long id PK
        String name
        String email UK
        String password
        Long role_id FK
        Long restaurant_id FK
        String profileImageUrl
        String phone
        String address
        LocalDate dateOfBirth
        String emergencyContact
        String idProofNumber
        LocalDate joiningDate
        BigDecimal basicSalary
        Boolean active
        Boolean deleted
        Boolean mustChangePassword
        String designation
        String department
    }

    RoleEntity {
        Long id PK
        String name
        Long restaurant_id FK
        Boolean systemRole
    }

    CapabilityEntity {
        Long id PK
        String name UK
        String description
    }

    RoleCapability {
        Long id PK
        Long role_id FK
        Long capability_id FK
    }

    AttendanceSession {
        Long id PK
        Long staff_id FK
        Long restaurant_id FK
        LocalDate date
        LocalDateTime clockIn
        LocalDateTime clockOut
        BigDecimal sessionHours
    }

    AttendanceDaySummary {
        Long id PK
        Long staff_id FK
        Long restaurant_id FK
        LocalDate date
        BigDecimal totalHours
        BigDecimal overtimeHours
        Integer sessionCount
        String status
    }

    AuditLog {
        Long id PK
        Long restaurant_id FK
        Long performed_by_user_id FK
        Long target_user_id
        String action
        String entityType
        Long entityId
        String beforeValue
        String afterValue
        LocalDateTime timestamp
    }

    Customer {
        Long id PK
        Long restaurant_id FK
        String name
        String phone
        String email
        String address
    }
```

### Payroll Calculation Model (Computed, not persisted)

```
PayrollRecord {
    Long staffId
    String staffName
    int year
    int month
    BigDecimal basicSalary
    int totalWorkingDays
    int presentDays
    int absentDays
    BigDecimal totalOvertimeHours
    BigDecimal dailyRate            // basicSalary / totalWorkingDays
    BigDecimal hourlyRate           // dailyRate / 8
    BigDecimal absenceDeduction     // dailyRate * absentDays
    BigDecimal overtimeBonus        // hourlyRate * totalOvertimeHours
    BigDecimal netSalary            // basicSalary - absenceDeduction + overtimeBonus
}
```

### Default Role-Capability Seed Matrix

| Capability | OWNER | MANAGER | WAITER | CHEF | CASHIER |
|---|---|---|---|---|---|
| PROFILE_VIEW_SELF | bypass | ✓ | ✓ | ✓ | ✓ |
| PROFILE_EDIT_SELF | bypass | ✓ | ✓ | ✓ | ✓ |
| PROFILE_UPLOAD_PHOTO | bypass | ✓ | ✓ | ✓ | ✓ |
| ATTENDANCE_SELF | bypass | ✓ | ✓ | ✓ | ✓ |
| PASSWORD_CHANGE_SELF | bypass | ✓ | ✓ | ✓ | ✓ |
| ORDER_VIEW | bypass | ✓ | ✓ | ✓ | ✓ |
| ORDER_CREATE | bypass | ✓ | ✓ | ✗ | ✓ |
| ORDER_UPDATE | bypass | ✓ | ✓ | ✓ | ✓ |
| ORDER_CANCEL | bypass | ✓ | ✗ | ✗ | ✗ |
| ORDER_ASSIGN_SELF | bypass | ✗ | ✓ | ✗ | ✗ |
| ORDER_ADD_NOTE | bypass | ✓ | ✓ | ✓ | ✗ |
| ORDER_MARK_PRIORITY | bypass | ✓ | ✗ | ✓ | ✗ |
| TABLE_VIEW | bypass | ✓ | ✓ | ✗ | ✓ |
| TABLE_OPEN | bypass | ✓ | ✓ | ✗ | ✓ |
| TABLE_CLOSE | bypass | ✓ | ✓ | ✗ | ✓ |
| TABLE_TRANSFER | bypass | ✓ | ✓ | ✗ | ✗ |
| TABLE_MERGE | bypass | ✓ | ✗ | ✗ | ✗ |
| TABLE_UPDATE_GUESTS | bypass | ✓ | ✓ | ✗ | ✓ |
| MENU_VIEW | bypass | ✓ | ✓ | ✓ | ✓ |
| DISH_VIEW | bypass | ✓ | ✓ | ✓ | ✓ |
| DISH_TOGGLE_AVAILABILITY | bypass | ✓ | ✗ | ✓ | ✗ |
| DISH_MARK_OUT_OF_STOCK | bypass | ✓ | ✗ | ✓ | ✗ |
| MENU_MANAGE | bypass | ✗ | ✗ | ✗ | ✗ |
| PROFILE_VIEW_ALL | bypass | ✓ | ✗ | ✗ | ✗ |
| ATTENDANCE_VIEW_ALL | bypass | ✓ | ✗ | ✗ | ✗ |
| ATTENDANCE_APPROVE_LEAVE | bypass | ✓ | ✗ | ✗ | ✗ |
| PAYROLL_VIEW_SELF | bypass | ✓ | ✓ | ✓ | ✓ |
| PAYROLL_VIEW_ALL | bypass | ✓ | ✗ | ✗ | ✗ |
| PAYROLL_MANAGE | bypass | ✓ | ✗ | ✗ | ✗ |
| STAFF_CREATE | bypass | ✓ | ✗ | ✗ | ✗ |
| STAFF_UPDATE | bypass | ✓ | ✗ | ✗ | ✗ |
| STAFF_SOFT_DELETE | bypass | ✓ | ✗ | ✗ | ✗ |
| STAFF_RESTORE | bypass | ✓ | ✗ | ✗ | ✗ |
| STAFF_RESET_PASSWORD | bypass | ✓ | ✗ | ✗ | ✗ |
| CUSTOMER_CREATE | bypass | ✓ | ✓ | ✗ | ✓ |
| CUSTOMER_UPDATE | bypass | ✓ | ✓ | ✗ | ✓ |
| CUSTOMER_VIEW | bypass | ✓ | ✓ | ✗ | ✓ |


## Correctness Properties

*A property is a characteristic or behavior that should hold true across all valid executions of a system — essentially, a formal statement about what the system should do. Properties serve as the bridge between human-readable specifications and machine-verifiable correctness guarantees.*

### Property 1: Tenant isolation across all entity types

*For any* two restaurants A and B, and any entity type (User, Role, AttendanceSession, AttendanceDaySummary, AuditLog, Customer), querying from restaurant A's context shall never return entities belonging to restaurant B.

**Validates: Requirements 1.4, 3.5, 6.6, 7.7, 8.7, 9.1, 9.5, 9.8, 9.9, 10.3**

### Property 2: Role name uniqueness per restaurant

*For any* restaurant and any role name, attempting to create a second role with the same name within the same restaurant shall be rejected. Creating a role with the same name in a different restaurant shall succeed.

**Validates: Requirements 1.3**

### Property 3: Role-capability resolution round-trip

*For any* role and any subset of capabilities assigned to that role, resolving the capabilities for a user with that role via the Capability_Checker shall return exactly that subset.

**Validates: Requirements 2.3, 2.4**

### Property 4: OWNER bypasses all capability checks

*For any* capability name (including arbitrary strings), if the user has the OWNER role, the Capability_Checker shall grant access without querying the role-capability mapping.

**Validates: Requirements 2.7**

### Property 5: Capability-gated access granted

*For any* user whose role has a specific capability, and any operation guarded by that capability, the operation shall succeed (not throw InsufficientCapabilityException).

**Validates: Requirements 9.1, 9.2, 9.3, 9.4, 9.5, 9.6, 9.7, 9.8, 9.9, 9.10**

### Property 6: Capability-gated access denied

*For any* user whose role lacks a specific capability, and any operation guarded by that capability, the operation shall be rejected with a 403 Forbidden response.

**Validates: Requirements 9.11**

### Property 7: Staff creation assigns role and sets temporary password

*For any* valid staff creation request with a valid role ID, the resulting User_Entity shall have exactly one Role_Entity assigned, mustChangePassword set to true, and a non-null encoded password.

**Validates: Requirements 3.3, 4.1**

### Property 8: Soft-deleted users excluded from default queries

*For any* set of users where some have deleted=true, a standard staff listing query shall return only users with deleted=false.

**Validates: Requirements 3.4**

### Property 9: Soft-delete and restore round-trip

*For any* non-owner staff member, soft-deleting then restoring shall result in the user having deleted=false and being visible in standard queries again.

**Validates: Requirements 4.3, 4.5**

### Property 10: Staff update persists all modified fields

*For any* staff member and any valid update DTO with changed fields, after the update operation, the persisted User_Entity shall reflect exactly the updated field values while unchanged fields remain the same.

**Validates: Requirements 4.2**

### Property 11: Password reset sets mustChangePassword

*For any* staff member, after a password reset, the User_Entity shall have mustChangePassword=true and the password hash shall differ from the previous hash.

**Validates: Requirements 4.6**

### Property 12: JWT role claim round-trip

*For any* user with a Role_Entity, generating a JWT and extracting the role claim shall return the role's name string.

**Validates: Requirements 5.1**

### Property 13: Clock-in creates a new attendance session

*For any* staff member with no open Attendance_Session, clocking in shall create a new Attendance_Session with a non-null clockIn timestamp and null clockOut.

**Validates: Requirements 6.1**

### Property 14: Clock-out computes session duration

*For any* open Attendance_Session, clocking out shall set the clockOut timestamp and compute sessionHours as the duration between clockIn and clockOut in hours.

**Validates: Requirements 6.2**

### Property 15: Multiple completed sessions per day

*For any* staff member and any positive integer N, completing N clock-in/clock-out cycles on the same day shall result in exactly N Attendance_Sessions persisted for that day.

**Validates: Requirements 6.4**

### Property 16: Day summary aggregation

*For any* set of completed Attendance_Sessions for a staff member on a given day, the Attendance_Day_Summary shall have totalHours equal to the sum of all session hours, overtimeHours equal to max(0, totalHours - 8), and status derived from totalHours (ABSENT if 0, HALF_DAY if < 4, PRESENT if 4-8, OVERTIME if > 8).

**Validates: Requirements 6.5**

### Property 17: Self-view returns only own records

*For any* staff member in a restaurant with multiple staff, requesting own attendance or own payroll shall return only records belonging to that staff member.

**Validates: Requirements 6.7, 7.6**

### Property 18: Payroll computation formula

*For any* staff member with basicSalary > 0, totalWorkingDays > 0, absentDays >= 0, and overtimeHours >= 0, the payroll shall satisfy: dailyRate = basicSalary / totalWorkingDays, hourlyRate = dailyRate / 8, absenceDeduction = dailyRate * absentDays, overtimeBonus = hourlyRate * overtimeHours, netSalary = basicSalary - absenceDeduction + overtimeBonus.

**Validates: Requirements 7.1, 7.2, 7.3, 7.4**

### Property 19: Audit log creation for auditable operations

*For any* auditable operation (staff creation, salary update, clock-in, clock-out, deactivation, soft-delete), the System shall create an Audit_Log entry with the correct action, entityType, entityId, performedByUserId, and restaurantId.

**Validates: Requirements 8.1, 8.2, 8.3, 8.5**

### Property 20: Audit log excludes password values

*For any* password reset audit log entry, the beforeValue and afterValue fields shall not contain any password or password hash strings.

**Validates: Requirements 8.4**

### Property 21: Customer CRUD with tenant scoping

*For any* valid customer creation or update request, the resulting Customer_Entity shall have the restaurantId matching the requesting user's restaurant, and querying customers shall return only those belonging to that restaurant.

**Validates: Requirements 10.1, 10.2, 10.3**

### Property 22: Role-capability mapping unique constraint

*For any* role and capability pair, inserting a duplicate (role_id, capability_id) mapping shall be rejected by the database constraint.

**Validates: Requirements 11.2**

### Property 23: Attendance session unique constraint

*For any* staff member and clock-in timestamp, inserting a duplicate (staff_id, clock_in) pair shall be rejected by the database constraint.

**Validates: Requirements 11.3**

## Error Handling

### Exception Hierarchy

| Exception | HTTP Status | When Thrown |
|---|---|---|
| `InsufficientCapabilityException` | 403 Forbidden | User lacks required capability |
| `ResourceNotFoundException` | 404 Not Found | Entity not found or not in user's restaurant |
| `DuplicateEmailException` | 409 Conflict | Email already exists |
| `IllegalOperationException` | 400 Bad Request | Attempting to delete OWNER, clock-in with open session, etc. |
| `DuplicateAttendanceException` | 409 Conflict | Duplicate attendance session |
| `DuplicateRoleException` (new) | 409 Conflict | Role name already exists for restaurant |
| `InvalidPayrollException` (new) | 400 Bad Request | Invalid payroll parameters (e.g., future month) |

### Error Response Format

All errors use the existing `ErrorResponseDTO` pattern:
```json
{
  "status": 403,
  "message": "You do not have permission to perform this action: ORDER_CREATE",
  "timestamp": "2024-01-15T10:30:00"
}
```

### Error Handling Strategy

1. The `GlobalExceptionHandler` is extended with handlers for new exception types.
2. All service methods validate capability before performing operations.
3. All repository queries include restaurantId — a missing restaurant match throws `ResourceNotFoundException`.
4. Soft-deleted users are excluded by default; attempting to operate on a deleted user throws `ResourceNotFoundException`.
5. OWNER deletion/deactivation is blocked at the service layer with `IllegalOperationException`.

## Testing Strategy

### Testing Framework

- **Unit tests**: JUnit 5 + Mockito (already in project via spring-boot-starter-test)
- **Property-based tests**: jqwik (Java property-based testing library for JUnit 5)
- **Integration tests**: Spring Boot Test with `@DataJpaTest` for repository tests, `@SpringBootTest` for service integration

### Dual Testing Approach

**Unit tests** cover:
- Specific examples and edge cases (OWNER deletion blocked, duplicate email rejection, empty clock-out)
- Integration points between services (StaffService → AuditLogService)
- Error condition handling (missing entities, invalid parameters)

**Property-based tests** cover:
- Universal properties that hold across all valid inputs
- Each property from the Correctness Properties section maps to one jqwik `@Property` test
- Minimum 100 iterations per property test

### Property Test Configuration

Each property test is annotated with a comment referencing the design property:

```java
// Feature: staff-management-rbac, Property 18: Payroll computation formula
@Property(tries = 100)
void payrollComputationFormula(@ForAll @BigRange(...) BigDecimal basicSalary, ...) {
    // ...
}
```

### Test Organization

```
src/test/java/com/smartserve/restaurant/
├── staff/
│   ├── service/
│   │   ├── StaffServiceTest.java          (unit tests)
│   │   ├── AttendanceServiceTest.java     (unit tests)
│   │   └── PayrollServiceTest.java        (unit tests)
│   ├── capability/
│   │   └── CapabilityCheckerTest.java     (unit tests)
│   └── property/
│       ├── TenantIsolationPropertyTest.java
│       ├── CapabilityPropertyTest.java
│       ├── StaffCrudPropertyTest.java
│       ├── AttendancePropertyTest.java
│       ├── PayrollPropertyTest.java
│       └── AuditLogPropertyTest.java
├── customer/
│   └── CustomerServiceTest.java
└── security/
    └── JwtPropertyTest.java
```
