# Backend Staff Management System - Complete Technical Documentation

## Table of Contents
1. [Overview](#overview)
2. [Technology Stack](#technology-stack)
3. [Architecture](#architecture)
4. [Authentication & Authorization](#authentication--authorization)
5. [Role-Based Access Control (RBAC)](#role-based-access-control-rbac)
6. [Capability System](#capability-system)
7. [API Reference](#api-reference)
8. [Data Models](#data-models)
9. [Security Implementation](#security-implementation)
10. [Multi-Tenant Isolation](#multi-tenant-isolation)
11. [Business Logic](#business-logic)
12. [Error Handling](#error-handling)
13. [Future Extensibility](#future-extensibility)

---

## Overview

SmartServe Staff Management is a comprehensive backend system for managing restaurant staff operations. It provides:
- Staff lifecycle management (create, deactivate, delete)
- Attendance tracking (clock-in/clock-out)
- Operational capabilities (orders, dishes)
- Role-based access with capability-based permissions
- Multi-tenant data isolation

### Key Features
| Feature | Description |
|---------|-------------|
| Staff CRUD | Create, read, deactivate, delete staff members |
| Attendance | Clock-in/out with automatic hour calculation |
| Order Operations | View and update order status |
| Dish Operations | View dishes and toggle availability |
| Profile Management | View own profile and attendance history |
| Secure Authentication | JWT-based stateless authentication |
| Multi-Tenancy | Complete data isolation per restaurant |

---

## Technology Stack

### Core Framework
```
Spring Boot 3.x
├── spring-boot-starter-web          # REST API
├── spring-boot-starter-data-jpa     # Database ORM
├── spring-boot-starter-security     # Security framework
├── spring-boot-starter-validation   # Input validation
└── spring-boot-starter-test         # Testing
```

### Security
```
JWT (JSON Web Tokens)
├── io.jsonwebtoken:jjwt-api         # JWT creation/parsing
├── io.jsonwebtoken:jjwt-impl        # JWT implementation
└── io.jsonwebtoken:jjwt-jackson     # JSON serialization
```

### Database
```
PostgreSQL (Production)
├── JPA/Hibernate                    # ORM
├── Spring Data JPA                  # Repository abstraction
└── HikariCP                         # Connection pooling
```

### Build & Development
```
Maven 3.9+
├── Lombok                           # Boilerplate reduction
├── MapStruct (optional)             # DTO mapping
└── Maven Wrapper                    # Consistent builds
```

---

## Architecture

### Package Structure
```
com.smartserve.restaurant/
│
├── config/                          # Configuration classes
│   ├── SecurityConfig.java          # Spring Security configuration
│   └── PasswordConfig.java          # BCrypt encoder bean
│
├── security/                        # Security components
│   ├── JwtUtil.java                 # JWT generation/validation
│   ├── JwtAuthenticationFilter.java # Request filter
│   ├── SecurityUtil.java            # Current user utilities
│   ├── SecurityEntryPoint.java      # 401 handler
│   └── SecurityAccessDeniedHandler.java # 403 handler
│
├── entity/                          # JPA entities
│   ├── User.java                    # Staff/Owner entity
│   ├── Role.java                    # Role enum
│   ├── Restaurant.java              # Restaurant entity
│   └── ...
│
├── staff/                           # Staff module (self-contained)
│   ├── capability/                  # Permission system
│   │   ├── StaffCapability.java     # Capability enum
│   │   └── CapabilityChecker.java   # Permission validator
│   ├── controller/                  # REST endpoints
│   │   ├── StaffController.java     # Staff CRUD
│   │   └── StaffAttendanceController.java
│   ├── dto/                         # Data transfer objects
│   │   ├── CreateStaffRequestDTO.java
│   │   ├── CreateStaffResponseDTO.java
│   │   ├── StaffResponseDTO.java
│   │   └── AttendanceResponseDTO.java
│   ├── entity/                      # Staff-specific entities
│   │   └── StaffAttendance.java
│   ├── exception/                   # Staff exceptions
│   │   ├── DuplicateAttendanceException.java
│   │   ├── IllegalOperationException.java
│   │   └── InsufficientCapabilityException.java
│   ├── facade/                      # Microservice-ready interface
│   │   ├── StaffOperationsFacade.java
│   │   └── StaffOperationsFacadeImpl.java
│   ├── repository/                  # Data access
│   │   └── StaffAttendanceRepository.java
│   └── service/                     # Business logic
│       ├── StaffService.java
│       └── StaffAttendanceService.java
│
├── operations/                      # Staff operational features
│   ├── controller/
│   │   ├── StaffOrderController.java
│   │   └── StaffDishController.java
│   ├── dto/
│   │   └── OrderResponseDTO.java
│   └── service/
│       ├── OperationalOrderService.java
│       └── OperationalDishService.java
│
└── exception/                       # Global exception handling
    └── GlobalExceptionHandler.java
```

### Architectural Principles

1. **Layered Architecture**
   ```
   Controller → Service → Repository → Database
        ↓           ↓
       DTO      Entity
   ```

2. **Separation of Concerns**
   - Controllers: HTTP handling, request validation
   - Services: Business logic, transaction management
   - Repositories: Data access abstraction

3. **Module Independence**
   - `staff/` package is self-contained
   - No circular dependencies
   - Ready for microservice extraction

---

## Authentication & Authorization

### JWT Token Structure

```json
{
  "sub": "staff@restaurant.com",
  "role": "STAFF",
  "restaurantId": 1,
  "iat": 1709500000,
  "exp": 1709586400
}
```

### Token Claims
| Claim | Description | Example |
|-------|-------------|---------|
| `sub` | User email (subject) | `staff@restaurant.com` |
| `role` | User role | `STAFF` or `OWNER` |
| `restaurantId` | Tenant identifier | `1` |
| `iat` | Issued at timestamp | `1709500000` |
| `exp` | Expiration timestamp | `1709586400` |

### Authentication Flow

```
┌─────────┐     ┌─────────────┐     ┌──────────────┐     ┌──────────┐
│ Client  │────▶│ POST /login │────▶│ AuthService  │────▶│ Database │
└─────────┘     └─────────────┘     └──────────────┘     └──────────┘
                                           │
                                           ▼
                                    ┌──────────────┐
                                    │   JwtUtil    │
                                    │ generateToken│
                                    └──────────────┘
                                           │
                                           ▼
                                    ┌──────────────┐
                                    │  JWT Token   │
                                    │  returned    │
                                    └──────────────┘
```

### Request Authentication Flow

```
┌─────────┐     ┌─────────────────────┐     ┌──────────────┐
│ Request │────▶│ JwtAuthFilter       │────▶│ SecurityUtil │
│ + JWT   │     │ extractToken()      │     │ getCurrentUser│
└─────────┘     │ validateToken()     │     └──────────────┘
                │ setAuthentication() │
                └─────────────────────┘
```

### JwtUtil Implementation

```java
@Component
public class JwtUtil {
    
    @Value("${app.jwt.secret}")
    private String secretKey;
    
    @Value("${app.jwt.expiration-ms}")
    private long expirationMs;
    
    public String generateToken(User user) {
        return Jwts.builder()
                .setSubject(user.getEmail())
                .claim("role", user.getRole().name())
                .claim("restaurantId", user.getRestaurant().getId())
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expirationMs))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }
    
    public boolean isTokenValid(String token) {
        try {
            Claims claims = extractClaims(token);
            return claims.getExpiration().after(new Date());
        } catch (JwtException e) {
            return false;
        }
    }
}
```

### SecurityUtil - Current User Access

```java
@Component
public class SecurityUtil {
    
    public static User getCurrentUser() {
        return (User) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
    }
    
    public static Long getCurrentRestaurantId() {
        return getCurrentUser().getRestaurant().getId();
    }
}
```

---

## Role-Based Access Control (RBAC)

### Role Hierarchy

```
┌─────────────────────────────────────────────────────────┐
│                        OWNER                             │
│  • Full system access                                    │
│  • Bypasses all capability checks                        │
│  • Can manage staff, menus, finances                     │
└─────────────────────────────────────────────────────────┘
                          │
                          ▼
┌─────────────────────────────────────────────────────────┐
│                        STAFF                             │
│  • Operational access only                               │
│  • Subject to capability checks                          │
│  • Cannot access admin functions                         │
└─────────────────────────────────────────────────────────┘
```

### Role Enum

```java
public enum Role {
    OWNER,  // Restaurant owner - full access
    STAFF   // Staff member - operational access
}
```

### Permission Matrix

| Action | OWNER | STAFF |
|--------|-------|-------|
| **Staff Management** | | |
| List all staff | ✅ | ❌ |
| Create staff | ✅ | ❌ |
| Deactivate staff | ✅ | ❌ |
| Delete staff | ✅ | ❌ |
| View own profile | ✅ | ✅ |
| **Attendance** | | |
| Clock-in | ✅ | ✅ |
| Clock-out | ✅ | ✅ |
| View own attendance | ✅ | ✅ |
| View all attendance | ✅ | ❌ |
| **Orders** | | |
| View orders | ✅ | ✅ |
| Update order status | ✅ | ✅ |
| **Dishes** | | |
| View dishes | ✅ | ✅ |
| Toggle availability | ✅ | ✅ |
| Create dish | ✅ | ❌ |
| Delete dish | ✅ | ❌ |
| **Menu** | | |
| Create menu | ✅ | ❌ |
| Update menu | ✅ | ❌ |
| Delete menu | ✅ | ❌ |
| **Financial** | | |
| View salary info | ✅ | ❌ |
| Modify salary | ✅ | ❌ |
| View metrics | ✅ | ❌ |

### Controller-Level Enforcement

```java
// OWNER only
@PreAuthorize("hasRole('OWNER')")
public ResponseEntity<List<StaffResponseDTO>> getStaff() { ... }

// Both OWNER and STAFF
@PreAuthorize("hasAnyRole('OWNER', 'STAFF')")
public ResponseEntity<List<OrderResponseDTO>> getOrders() { ... }

// STAFF only (specific operations)
@PreAuthorize("hasRole('STAFF')")
public ResponseEntity<AttendanceResponseDTO> clockIn() { ... }
```

---

## Capability System

### Design Philosophy

The capability system provides fine-grained permission control within the STAFF role, preparing for future sub-role expansion (WAITER, CHEF, CASHIER).

```
Current State:
┌─────────────────────────────────────────┐
│ STAFF Role = ALL Capabilities           │
│ (Single role with full operational      │
│  access for simplicity)                 │
└─────────────────────────────────────────┘

Future State:
┌─────────────────────────────────────────┐
│ WAITER  = ORDER_VIEW, ORDER_UPDATE,     │
│           TABLE_VIEW, ATTENDANCE_SELF   │
├─────────────────────────────────────────┤
│ CHEF    = ORDER_VIEW, DISH_VIEW,        │
│           DISH_TOGGLE, ATTENDANCE_SELF  │
├─────────────────────────────────────────┤
│ CASHIER = ORDER_VIEW, TABLE_CLOSE,      │
│           ATTENDANCE_SELF               │
└─────────────────────────────────────────┘
```

### StaffCapability Enum

```java
public enum StaffCapability {
    
    // Order operations
    ORDER_VIEW("View orders"),
    ORDER_UPDATE("Update order status"),
    
    // Dish operations
    DISH_VIEW("View dishes"),
    DISH_TOGGLE("Toggle dish availability"),
    
    // Table operations
    TABLE_VIEW("View tables"),
    TABLE_CLOSE("Close table session"),
    
    // Attendance operations
    ATTENDANCE_SELF("Manage own attendance"),
    ATTENDANCE_VIEW_ALL("View all attendance records"),
    
    // Profile operations
    PROFILE_VIEW_SELF("View own profile");
    
    private final String description;
    
    StaffCapability(String description) {
        this.description = description;
    }
    
    public String getDescription() {
        return description;
    }
}
```

### CapabilityChecker Service

```java
@Component
public class CapabilityChecker {
    
    // Current: STAFF has ALL capabilities
    private static final Set<StaffCapability> STAFF_CAPABILITIES = 
            EnumSet.allOf(StaffCapability.class);
    
    /**
     * Validates user has required capability.
     * OWNER bypasses all checks.
     */
    public void requireCapability(StaffCapability capability) {
        User user = SecurityUtil.getCurrentUser();
        
        // OWNER bypasses all capability checks
        if (user.getRole() == Role.OWNER) {
            return;
        }
        
        if (!hasCapability(user, capability)) {
            throw new InsufficientCapabilityException(
                "Permission denied: " + capability.getDescription());
        }
    }
    
    public boolean hasCapability(User user, StaffCapability capability) {
        if (user.getRole() == Role.OWNER) return true;
        if (user.getRole() == Role.STAFF) {
            return STAFF_CAPABILITIES.contains(capability);
        }
        return false;
    }
    
    public Set<StaffCapability> getCapabilitiesForRole(Role role) {
        if (role == Role.OWNER) return EnumSet.allOf(StaffCapability.class);
        if (role == Role.STAFF) return EnumSet.copyOf(STAFF_CAPABILITIES);
        return EnumSet.noneOf(StaffCapability.class);
    }
}
```

### Usage in Services

```java
@Service
public class OperationalOrderService {
    
    private final CapabilityChecker capabilityChecker;
    
    public List<OrderResponseDTO> getOrdersByStatus(OrderStatus status) {
        // Capability check at service layer
        capabilityChecker.requireCapability(StaffCapability.ORDER_VIEW);
        
        // Tenant isolation
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        
        return orderRepository.findByRestaurantIdAndOrderStatus(restaurantId, status)
                .stream()
                .map(this::toDTO)
                .toList();
    }
}
```

---

## API Reference

### Base URL
```
http://localhost:8080/api
```

### Authentication Header
```
Authorization: Bearer <jwt_token>
```

---

### Staff Management APIs (OWNER Only)

#### 1. List All Staff
```http
GET /api/users/staff
Authorization: Bearer <owner_token>
```

**Response** `200 OK`
```json
[
  {
    "id": 1,
    "name": "John Doe",
    "email": "john@restaurant.com",
    "role": "STAFF",
    "phone": "+1234567890",
    "designation": "Waiter",
    "department": "Service",
    "joiningDate": "2024-01-15",
    "basicSalary": 3000.00,
    "active": true
  }
]
```

#### 2. Create Staff
```http
POST /api/users/staff
Authorization: Bearer <owner_token>
Content-Type: application/json
```

**Request Body**
```json
{
  "name": "Jane Smith",
  "email": "jane@restaurant.com",
  "phone": "+1234567891",
  "designation": "Chef",
  "department": "Kitchen",
  "basicSalary": 4000.00
}
```

**Response** `200 OK`
```json
{
  "name": "Jane Smith",
  "email": "jane@restaurant.com",
  "temporaryPassword": "Abc123!@#xyz"
}
```

**Notes:**
- Temporary password is auto-generated (12 chars, secure random)
- `mustChangePassword` flag is set to `true`
- Staff must change password on first login

#### 3. Deactivate Staff
```http
PUT /api/users/staff/{id}/deactivate
Authorization: Bearer <owner_token>
```

**Response** `200 OK`
```json
{
  "id": 1,
  "name": "John Doe",
  "email": "john@restaurant.com",
  "active": false,
  ...
}
```

#### 4. Delete Staff
```http
DELETE /api/users/staff/{id}
Authorization: Bearer <owner_token>
```

**Response** `200 OK`
```json
{
  "message": "Staff deleted successfully"
}
```

**Notes:**
- Deletes all associated attendance records
- Cannot delete OWNER accounts

---

### Profile APIs (OWNER + STAFF)

#### 5. Get My Profile
```http
GET /api/users/me
Authorization: Bearer <token>
```

**Response** `200 OK`
```json
{
  "id": 1,
  "name": "John Doe",
  "email": "john@restaurant.com",
  "role": "STAFF",
  "phone": "+1234567890",
  "designation": "Waiter",
  "department": "Service",
  "joiningDate": "2024-01-15",
  "basicSalary": 3000.00,
  "active": true
}
```

---

### Attendance APIs

#### 6. Clock In (STAFF Only)
```http
POST /api/attendance/clock-in
Authorization: Bearer <staff_token>
```

**Response** `200 OK`
```json
{
  "id": 1,
  "staffId": 5,
  "staffName": "John Doe",
  "date": "2024-03-03",
  "clockIn": "2024-03-03T09:00:00",
  "clockOut": null,
  "totalHours": null
}
```

**Error Cases:**
- `409 Conflict` - Already clocked in today

#### 7. Clock Out (STAFF Only)
```http
POST /api/attendance/clock-out
Authorization: Bearer <staff_token>
```

**Response** `200 OK`
```json
{
  "id": 1,
  "staffId": 5,
  "staffName": "John Doe",
  "date": "2024-03-03",
  "clockIn": "2024-03-03T09:00:00",
  "clockOut": "2024-03-03T17:30:00",
  "totalHours": 8.50
}
```

**Error Cases:**
- `404 Not Found` - No clock-in record for today
- `409 Conflict` - Already clocked out today

#### 8. Get My Attendance (OWNER + STAFF)
```http
GET /api/attendance/my
Authorization: Bearer <token>
```

**Response** `200 OK`
```json
[
  {
    "id": 1,
    "staffId": 5,
    "staffName": "John Doe",
    "date": "2024-03-03",
    "clockIn": "2024-03-03T09:00:00",
    "clockOut": "2024-03-03T17:30:00",
    "totalHours": 8.50
  },
  {
    "id": 2,
    "staffId": 5,
    "staffName": "John Doe",
    "date": "2024-03-02",
    "clockIn": "2024-03-02T08:45:00",
    "clockOut": "2024-03-02T17:00:00",
    "totalHours": 8.25
  }
]
```

#### 9. Get All Attendance (OWNER Only)
```http
GET /api/attendance
Authorization: Bearer <owner_token>
```

**Response** `200 OK`
```json
[
  {
    "id": 1,
    "staffId": 5,
    "staffName": "John Doe",
    "date": "2024-03-03",
    "clockIn": "2024-03-03T09:00:00",
    "clockOut": "2024-03-03T17:30:00",
    "totalHours": 8.50
  },
  {
    "id": 2,
    "staffId": 6,
    "staffName": "Jane Smith",
    "date": "2024-03-03",
    "clockIn": "2024-03-03T10:00:00",
    "clockOut": null,
    "totalHours": null
  }
]
```

---

### Order Operations APIs (OWNER + STAFF)

#### 10. Get Orders
```http
GET /api/staff/orders
GET /api/staff/orders?status=CREATED
Authorization: Bearer <token>
```

**Query Parameters:**
| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| status | OrderStatus | No | Filter by status |

**OrderStatus Values:**
- `CREATED` - New order
- `PREPARING` - Being prepared
- `READY` - Ready for pickup
- `SERVED` - Delivered to table
- `COMPLETED` - Finished
- `CANCELLED` - Cancelled

**Response** `200 OK`
```json
[
  {
    "id": 1,
    "tableNumber": "T5",
    "customerPhone": "+1234567890",
    "orderStatus": "CREATED",
    "paymentStatus": "PENDING",
    "totalAmount": 45.50,
    "items": [
      {
        "dishId": 1,
        "dishName": "Margherita Pizza",
        "quantity": 2,
        "price": 15.00
      },
      {
        "dishId": 3,
        "dishName": "Caesar Salad",
        "quantity": 1,
        "price": 15.50
      }
    ]
  }
]
```

#### 11. Update Order Status
```http
PUT /api/staff/orders/{orderId}/status?status=PREPARING
Authorization: Bearer <token>
```

**Response** `200 OK`
```json
{
  "id": 1,
  "tableNumber": "T5",
  "customerPhone": "+1234567890",
  "orderStatus": "PREPARING",
  "paymentStatus": "PENDING",
  "totalAmount": 45.50,
  "items": [...]
}
```

---

### Dish Operations APIs (OWNER + STAFF)

#### 12. Get All Dishes
```http
GET /api/staff/dishes
Authorization: Bearer <token>
```

**Response** `200 OK`
```json
[
  {
    "id": 1,
    "name": "Margherita Pizza",
    "price": 15.00,
    "category": "Pizza",
    "available": true
  },
  {
    "id": 2,
    "name": "Pepperoni Pizza",
    "price": 18.00,
    "category": "Pizza",
    "available": false
  }
]
```

#### 13. Toggle Dish Availability
```http
PUT /api/staff/dishes/{dishId}/toggle-availability
Authorization: Bearer <token>
```

**Response** `200 OK`
```json
{
  "id": 2,
  "name": "Pepperoni Pizza",
  "price": 18.00,
  "category": "Pizza",
  "available": true
}
```

**Use Case:** Staff can mark dishes as unavailable when ingredients run out.

---

## Data Models

### User Entity (Staff/Owner)

```java
@Entity
@Table(name = "users")
public class User {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @NotBlank
    private String name;
    
    @Column(unique = true)
    private String email;
    
    private String password;
    
    @Enumerated(EnumType.STRING)
    private Role role;
    
    @ManyToOne
    @JoinColumn(name = "restaurant_id")
    private Restaurant restaurant;
    
    @Builder.Default
    private Boolean mustChangePassword = false;
    
    // Staff profile fields
    private String phone;
    private String designation;
    private String department;
    private LocalDate joiningDate;
    
    @Column(precision = 10, scale = 2)
    private BigDecimal basicSalary;
    
    @Builder.Default
    private Boolean active = true;
}
```

### Database Schema

```sql
CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) UNIQUE,
    password VARCHAR(255),
    role VARCHAR(50),
    restaurant_id BIGINT REFERENCES restaurants(id),
    must_change_password BOOLEAN DEFAULT false,
    phone VARCHAR(50),
    designation VARCHAR(100),
    department VARCHAR(100),
    joining_date DATE,
    basic_salary DECIMAL(10,2),
    active BOOLEAN DEFAULT true
);

CREATE INDEX idx_users_restaurant_role ON users(restaurant_id, role);
CREATE INDEX idx_users_email ON users(email);
```

### StaffAttendance Entity

```java
@Entity
@Table(name = "staff_attendance", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"staff_id", "date"})
})
public class StaffAttendance {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "staff_id", nullable = false)
    private User staff;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "restaurant_id", nullable = false)
    private Restaurant restaurant;
    
    @Column(nullable = false)
    private LocalDate date;
    
    @Column(nullable = false)
    private LocalDateTime clockIn;
    
    private LocalDateTime clockOut;
    
    @Column(precision = 5, scale = 2)
    private BigDecimal totalHours;
}
```

### Database Schema

```sql
CREATE TABLE staff_attendance (
    id BIGSERIAL PRIMARY KEY,
    staff_id BIGINT NOT NULL REFERENCES users(id),
    restaurant_id BIGINT NOT NULL REFERENCES restaurants(id),
    date DATE NOT NULL,
    clock_in TIMESTAMP NOT NULL,
    clock_out TIMESTAMP,
    total_hours DECIMAL(5,2),
    UNIQUE(staff_id, date)
);

CREATE INDEX idx_attendance_restaurant ON staff_attendance(restaurant_id);
CREATE INDEX idx_attendance_staff_date ON staff_attendance(staff_id, date);
```

### DTO Definitions

#### CreateStaffRequestDTO
```java
@Data
public class CreateStaffRequestDTO {
    @NotBlank
    private String name;
    
    @Email
    private String email;
    
    private String phone;
    private String designation;
    private String department;
    private BigDecimal basicSalary;
}
```

#### CreateStaffResponseDTO
```java
@Data
@Builder
public class CreateStaffResponseDTO {
    private String name;
    private String email;
    private String temporaryPassword;  // Shown only once
}
```

#### StaffResponseDTO
```java
@Data
@Builder
public class StaffResponseDTO {
    private Long id;
    private String name;
    private String email;
    private String role;
    private String phone;
    private String designation;
    private String department;
    private LocalDate joiningDate;
    private BigDecimal basicSalary;
    private Boolean active;
}
```

#### AttendanceResponseDTO
```java
@Data
@Builder
public class AttendanceResponseDTO {
    private Long id;
    private Long staffId;
    private String staffName;
    private LocalDate date;
    private LocalDateTime clockIn;
    private LocalDateTime clockOut;
    private BigDecimal totalHours;
}
```

#### OrderResponseDTO
```java
@Data
@Builder
public class OrderResponseDTO {
    private Long id;
    private String tableNumber;
    private String customerPhone;
    private String orderStatus;
    private String paymentStatus;
    private BigDecimal totalAmount;
    private List<OrderItemDTO> items;
    
    @Data
    @Builder
    public static class OrderItemDTO {
        private Long dishId;
        private String dishName;
        private Integer quantity;
        private BigDecimal price;
    }
}
```

---

## Security Implementation

### Spring Security Configuration

```java
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {
    
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**", "/api/public/**").permitAll()
                .requestMatchers("/api/admin/**").hasRole("OWNER")
                .anyRequest().authenticated()
            )
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(securityEntryPoint)
                .accessDeniedHandler(securityAccessDeniedHandler)
            )
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .addFilterBefore(jwtAuthenticationFilter, 
                    UsernamePasswordAuthenticationFilter.class);
        
        return http.build();
    }
}
```

### JWT Authentication Filter

```java
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    
    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;
    
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) {
        
        String authHeader = request.getHeader("Authorization");
        
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }
        
        String token = authHeader.substring(7);
        
        if (jwtUtil.isTokenValid(token)) {
            String email = jwtUtil.extractEmail(token);
            User user = userRepository.findByEmail(email).orElse(null);
            
            if (user != null && user.getActive()) {
                UsernamePasswordAuthenticationToken auth = 
                    new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))
                    );
                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        }
        
        filterChain.doFilter(request, response);
    }
}
```

### Password Security

```java
@Configuration
public class PasswordConfig {
    
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);  // Strength 12
    }
}
```

### Secure Password Generation

```java
private static final SecureRandom SECURE_RANDOM = new SecureRandom();
private static final String PASSWORD_CHARS = 
    "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%&*";

private String generateSecurePassword(int length) {
    StringBuilder sb = new StringBuilder(length);
    for (int i = 0; i < length; i++) {
        sb.append(PASSWORD_CHARS.charAt(
            SECURE_RANDOM.nextInt(PASSWORD_CHARS.length())));
    }
    return sb.toString();
}
```

---

## Multi-Tenant Isolation

### Tenant Isolation Strategy

Every data access operation is filtered by `restaurantId` extracted from the JWT token.

```
┌─────────────────────────────────────────────────────────────┐
│                    Request Flow                              │
├─────────────────────────────────────────────────────────────┤
│  1. JWT Token contains restaurantId                          │
│  2. SecurityUtil.getCurrentRestaurantId() extracts it        │
│  3. All repository queries filter by restaurantId            │
│  4. No cross-tenant data access possible                     │
└─────────────────────────────────────────────────────────────┘
```

### Repository Pattern

```java
// ✅ CORRECT - Tenant-isolated query
Optional<Order> findByIdAndRestaurantId(Long id, Long restaurantId);

// ❌ WRONG - Never use without tenant validation
Optional<Order> findById(Long id);
```

### Service Layer Implementation

```java
@Service
public class OperationalOrderService {
    
    @Transactional
    public OrderResponseDTO updateOrderStatus(Long orderId, OrderStatus newStatus) {
        // Always get restaurantId from security context
        Long restaurantId = SecurityUtil.getCurrentRestaurantId();
        
        // Use tenant-isolated query
        Order order = orderRepository.findByIdAndRestaurantId(orderId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        
        // Update and save
        order.setOrderStatus(newStatus);
        orderRepository.save(order);
        
        return toDTO(order);
    }
}
```

### Tenant-Isolated Repository Methods

```java
// OrderRepository
public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByRestaurantId(Long restaurantId);
    List<Order> findByRestaurantIdAndOrderStatus(Long restaurantId, OrderStatus status);
    Optional<Order> findByIdAndRestaurantId(Long id, Long restaurantId);
}

// DishRepository
public interface DishRepository extends JpaRepository<Dish, Long> {
    List<Dish> findByMenuRestaurantId(Long restaurantId);
    Optional<Dish> findByIdAndMenuRestaurantId(Long id, Long restaurantId);
}

// StaffAttendanceRepository
public interface StaffAttendanceRepository extends JpaRepository<StaffAttendance, Long> {
    List<StaffAttendance> findByRestaurantIdOrderByDateDesc(Long restaurantId);
    List<StaffAttendance> findByStaffIdAndRestaurantIdOrderByDateDesc(Long staffId, Long restaurantId);
    Optional<StaffAttendance> findByStaffIdAndDate(Long staffId, LocalDate date);
}

// UserRepository
public interface UserRepository extends JpaRepository<User, Long> {
    List<User> findByRestaurantIdAndRole(Long restaurantId, Role role);
    Optional<User> findByIdAndRestaurantId(Long id, Long restaurantId);
}
```

---

## Business Logic

### Staff Creation Flow

```
┌─────────────┐     ┌─────────────┐     ┌─────────────┐
│   Owner     │────▶│ Validate    │────▶│ Check Email │
│   Request   │     │ Input       │     │ Unique      │
└─────────────┘     └─────────────┘     └─────────────┘
                                               │
                                               ▼
┌─────────────┐     ┌─────────────┐     ┌─────────────┐
│   Return    │◀────│ Save User   │◀────│ Generate    │
│   Response  │     │ to DB       │     │ Password    │
└─────────────┘     └─────────────┘     └─────────────┘
```

### Attendance Calculation

```java
@Transactional
public AttendanceResponseDTO clockOut() {
    User staff = SecurityUtil.getCurrentUser();
    LocalDate today = LocalDate.now();
    
    StaffAttendance attendance = attendanceRepository
            .findByStaffIdAndDate(staff.getId(), today)
            .orElseThrow(() -> new ResourceNotFoundException(
                "No clock-in record found for today"));
    
    if (attendance.getClockOut() != null) {
        throw new DuplicateAttendanceException("Already clocked out today");
    }
    
    LocalDateTime now = LocalDateTime.now();
    attendance.setClockOut(now);
    
    // Calculate total hours
    Duration duration = Duration.between(attendance.getClockIn(), now);
    BigDecimal hours = BigDecimal.valueOf(duration.toMinutes())
            .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
    attendance.setTotalHours(hours);
    
    attendanceRepository.save(attendance);
    return toDTO(attendance);
}
```

### Order Status Workflow

```
CREATED → PREPARING → READY → SERVED → COMPLETED
    │                                       │
    └──────────────→ CANCELLED ←────────────┘
```

---

## Error Handling

### Global Exception Handler

```java
@RestControllerAdvice
public class GlobalExceptionHandler {
    
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponseDTO> handleNotFound(
            ResourceNotFoundException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }
    
    @ExceptionHandler(InsufficientCapabilityException.class)
    public ResponseEntity<ErrorResponseDTO> handleInsufficientCapability(
            InsufficientCapabilityException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.FORBIDDEN, ex.getMessage(), request);
    }
    
    @ExceptionHandler(DuplicateAttendanceException.class)
    public ResponseEntity<ErrorResponseDTO> handleDuplicateAttendance(
            DuplicateAttendanceException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.CONFLICT, ex.getMessage(), request);
    }
    
    @ExceptionHandler(IllegalOperationException.class)
    public ResponseEntity<ErrorResponseDTO> handleIllegalOperation(
            IllegalOperationException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }
    
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponseDTO> handleAccessDenied(
            AccessDeniedException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.FORBIDDEN, "Access denied", request);
    }
}
```

### Error Response Format

```java
@Data
@Builder
public class ErrorResponseDTO {
    private String timestamp;
    private int status;
    private String error;
    private String message;
    private String path;
}
```

### Example Error Responses

**401 Unauthorized**
```json
{
  "timestamp": "2024-03-03T10:30:00Z",
  "status": 401,
  "error": "Unauthorized",
  "message": "Invalid or expired token",
  "path": "/api/staff/orders"
}
```

**403 Forbidden**
```json
{
  "timestamp": "2024-03-03T10:30:00Z",
  "status": 403,
  "error": "Forbidden",
  "message": "Permission denied: Update order status",
  "path": "/api/staff/orders/1/status"
}
```

**404 Not Found**
```json
{
  "timestamp": "2024-03-03T10:30:00Z",
  "status": 404,
  "error": "Not Found",
  "message": "Order not found",
  "path": "/api/staff/orders/999/status"
}
```

**409 Conflict**
```json
{
  "timestamp": "2024-03-03T10:30:00Z",
  "status": 409,
  "error": "Conflict",
  "message": "Already clocked in for today",
  "path": "/api/attendance/clock-in"
}
```

---

## Future Extensibility

### Sub-Role Implementation Plan

**Phase 1: Add Sub-Roles to Enum**
```java
public enum Role {
    OWNER,
    STAFF,      // Base role (backward compatible)
    WAITER,     // Sub-role
    CHEF,       // Sub-role
    CASHIER     // Sub-role
}
```

**Phase 2: Update CapabilityChecker**
```java
private static final Map<Role, Set<StaffCapability>> ROLE_CAPABILITIES = Map.of(
    Role.STAFF, EnumSet.allOf(StaffCapability.class),
    Role.WAITER, EnumSet.of(
        ORDER_VIEW, ORDER_UPDATE, TABLE_VIEW, ATTENDANCE_SELF, PROFILE_VIEW_SELF
    ),
    Role.CHEF, EnumSet.of(
        ORDER_VIEW, DISH_VIEW, DISH_TOGGLE, ATTENDANCE_SELF, PROFILE_VIEW_SELF
    ),
    Role.CASHIER, EnumSet.of(
        ORDER_VIEW, TABLE_CLOSE, ATTENDANCE_SELF, PROFILE_VIEW_SELF
    )
);
```

**Phase 3: Update JWT Claims**
```json
{
  "sub": "waiter@restaurant.com",
  "role": "WAITER",
  "capabilities": ["ORDER_VIEW", "ORDER_UPDATE", "TABLE_VIEW"],
  "restaurantId": 1
}
```

### Dynamic Capabilities (Optional)

```java
@Entity
@Table(name = "user_capabilities")
public class UserCapability {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;
    
    @Enumerated(EnumType.STRING)
    private StaffCapability capability;
}
```

### Microservice Extraction

The `staff/` package is designed for extraction:

```
staff-service/
├── src/main/java/
│   └── com.smartserve.staff/
│       ├── api/              # REST controllers
│       ├── domain/           # Entities
│       ├── service/          # Business logic
│       ├── repository/       # Data access
│       └── client/           # Feign clients
├── src/main/resources/
│   └── application.yml
└── pom.xml
```

**Communication Pattern:**
```
┌─────────────┐     ┌─────────────┐     ┌─────────────┐
│ API Gateway │────▶│ Staff       │────▶│ Auth        │
│             │     │ Service     │     │ Service     │
└─────────────┘     └─────────────┘     └─────────────┘
                           │
                           ▼
                    ┌─────────────┐
                    │ Staff DB    │
                    └─────────────┘
```

---

## Configuration

### Application Properties

```yaml
# application.yml
app:
  jwt:
    secret: ${JWT_SECRET:your-256-bit-secret-key-here}
    expiration-ms: 86400000  # 24 hours
  cors:
    allowed-origins: http://localhost:3000,http://localhost:5173

spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/smartserve
    username: ${DB_USERNAME:postgres}
    password: ${DB_PASSWORD:postgres}
  jpa:
    hibernate:
      ddl-auto: validate
    show-sql: false
```

---

## Summary

This Staff Management System provides:

1. **Secure Authentication** - JWT-based stateless auth with role claims
2. **Fine-Grained Authorization** - Role + Capability based access control
3. **Multi-Tenant Isolation** - Complete data separation per restaurant
4. **Operational Features** - Orders, dishes, attendance management
5. **Extensible Design** - Ready for sub-roles and microservice extraction
6. **Comprehensive Error Handling** - Consistent error responses
7. **Audit Trail** - Logging of all state changes

The system is production-ready while maintaining flexibility for future enhancements.
