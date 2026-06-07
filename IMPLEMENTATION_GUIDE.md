# Inventory Management System - Security & Statistics Module

## Project Overview

This is a Spring Boot microservice for an inventory management system with JWT-based security and Stream API-based data statistics. The system demonstrates:

1. **JWT Authentication**: Access Token (10 min) & Refresh Token (3 days)
2. **Token Revocation Management**: Database-backed token revocation for logout
3. **Stream API Statistics**: Using Java Stream API for data transformation and analysis
4. **Spring Security Integration**: Protected endpoints and role-based access control

## Technology Stack

- **Framework**: Spring Boot 4.0.6
- **Security**: Spring Security with JWT (jjwt 0.12.3)
- **Database**: MySQL 8.0+
- **ORM**: Spring Data JPA with Hibernate
- **Java Version**: Java 21
- **Build Tool**: Gradle

## Database Schema

### Entity Relationship Diagram

```
AppUser (1) ──┬─→ (Many) UserToken
              └─→ (Many) PurchaseOrder (1) ──→ (Many) OrderItem ──┬─→ Product
                                                                   └─→ (Stored Prices)
```

### Core Entities

#### 1. AppUser
- `id` (Long): Primary key
- `username` (String, UNIQUE): Username for login
- `password` (String): BCrypt hashed password
- `email` (String, UNIQUE): User email
- Relations: OneToMany with UserToken and PurchaseOrder

#### 2. UserToken
- `id` (Long): Primary key
- `refreshToken` (String, UNIQUE): JWT Refresh Token
- `isRevoked` (Boolean): Revocation status flag
- `isExpired` (Boolean): Expiration status flag
- `expiryDate` (LocalDateTime): Token expiration date
- `user_id` (Foreign Key): Reference to AppUser
- **Purpose**: Manages token lifecycle and enables logout functionality

#### 3. PurchaseOrder
- `id` (Long): Primary key
- `orderDate` (LocalDate): Order creation date
- `status` (Enum: PENDING, COMPLETED, CANCELED): Order status
- `user_id` (Foreign Key): Reference to AppUser
- Relations: OneToMany with OrderItem

#### 4. OrderItem
- `id` (Long): Primary key
- `order_id` (Foreign Key): Reference to PurchaseOrder
- `product_id` (Foreign Key): Reference to Product
- `quantity` (Integer): Item quantity
- `unitPrice` (Double): Price at time of purchase

#### 5. Product
- `id` (Long): Primary key
- `name` (String): Product name
- `price` (Double): Current product price
- Relations: OneToMany with OrderItem

## API Endpoints

### Authentication Endpoints

#### 1. POST /api/inventory/auth/register
**Description**: Register a new user
**Request Body**:
```json
{
  "username": "john_doe",
  "password": "secure_password",
  "email": "john@example.com"
}
```
**Response**:
```json
{
  "id": 1,
  "username": "john_doe",
  "email": "john@example.com"
}
```

#### 2. POST /api/inventory/auth/login
**Description**: Authenticate user and receive tokens
**Request Body**:
```json
{
  "username": "john_doe",
  "password": "secure_password"
}
```
**Response** (200 OK):
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiIs...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIs..."
}
```
**Token Validity**:
- Access Token: 10 minutes
- Refresh Token: 3 days

#### 3. POST /api/inventory/auth/refresh
**Description**: Refresh expired access token
**Request Body**:
```json
{
  "refreshToken": "eyJhbGciOiJIUzI1NiIs..."
}
```
**Response** (200 OK):
```
eyJhbGciOiJIUzI1NiIs...
```
**Validation**:
- Refresh token must exist in database
- Must not be revoked (is_revoked = false)
- Must not be expired (is_expired = false || expiryDate > now)

#### 4. POST /api/inventory/auth/logout
**Description**: Revoke all active tokens for current user
**Headers**: 
- Authorization: Bearer {accessToken}
**Response** (200 OK):
```
"Logged out successfully"
```
**Side Effects**:
- All UserToken entries for current user marked with `is_revoked = true`
- User cannot use any existing access or refresh tokens
- New login required to continue

### Statistics Endpoints

#### GET /api/inventory/orders/my-summary
**Description**: Retrieve order statistics for authenticated user using Stream API processing
**Headers**: 
- Authorization: Bearer {accessToken}
**Response** (200 OK):
```json
{
  "totalSpent": 1775.00,
  "purchasedItems": ["Laptop", "Mouse", "Keyboard", "Monitor", "Headphones"]
}
```

**Stream API Processing Steps** (in OrderService.getMyOrderSummary()):

```java
// Step 1: Identify current user
String userIdStr = SecurityContextHolder.getContext().getAuthentication().getName();
Long userId = Long.parseLong(userIdStr);

// Step 2: Fetch all orders with items
List<PurchaseOrder> orders = purchaseOrderRepository.findByUserIdWithOrderItems(userId);

// Step 3: Calculate total spent for COMPLETED orders only
Double totalSpent = orders.stream()
    .filter(order -> order.getStatus() == OrderStatus.COMPLETED)     // Filter Step
    .flatMap(order -> order.getOrderItems().stream())                // Flatten: orders → items
    .mapToDouble(item -> item.getQuantity() * item.getUnitPrice())   // Map to prices
    .sum();                                                           // Aggregate sum

// Step 4: Extract unique product names from COMPLETED orders
List<String> purchasedItems = orders.stream()
    .filter(order -> order.getStatus() == OrderStatus.COMPLETED)     // Filter Step
    .flatMap(order -> order.getOrderItems().stream())                // Flatten: orders → items
    .map(item -> item.getProduct().getName())                        // Extract names
    .distinct()                                                       // Remove duplicates
    .toList();                                                        // Collect results
```

**Design Constraints Satisfied**:
- ❌ NO traditional loops (for, while)
- ❌ NO array usage
- ✅ 100% Java Stream API
- ✅ All filtering, mapping, and aggregation via streams
- ✅ Distinct operation for unique items

## Security Implementation

### JWT Token Structure

Both access and refresh tokens use HMAC-SHA256 with the following claims:
- `sub`: User ID (as string)
- `iat`: Issued at timestamp
- `exp`: Expiration timestamp

**Example JWT Claims:**
```json
{
  "sub": "1",
  "iat": 1717916400,
  "exp": 1717917000
}
```

### JwtAuthFilter Implementation

The security filter validates tokens in the following order:

1. Extract "Authorization: Bearer {token}" header
2. Extract username from JWT payload
3. Validate JWT signature and expiration
4. **Query Database**: Check if user has valid (non-revoked, non-expired) tokens
5. If valid tokens exist, set authentication in SecurityContext
6. Forward request to protected endpoint

**Key Implementation Detail**: When a user logs out, ALL UserToken records are marked as revoked. When the filter checks for `hasValidTokens`, it looks for at least one token that is NOT revoked AND NOT expired AND has expiryDate in the future. This ensures that after logout, even if the JWT itself is still valid, the user cannot access protected endpoints.

### Token Revocation Mechanism

**Database-Backed Revocation**:
- UserToken table serves as a revocation list for refresh tokens
- On logout: Set `is_revoked = true` for all user tokens
- On subsequent requests: Filter checks for valid (non-revoked) tokens
- Access tokens are implicitly revoked through the session revocation

**Benefits**:
- Logout is immediate (doesn't require waiting for JWT expiration)
- Server-side control over token validity
- Support for multiple device sessions
- Audit trail via database records

## Configuration

### application.yml Settings

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/inventory_db
    username: root
    password: your_password
    driver-class-name: com.mysql.cj.jdbc.Driver
  jpa:
    hibernate:
      ddl-auto: create            # Auto-create schema on startup
    show-sql: false
    properties:
      hibernate:
        dialect: org.hibernate.dialect.MySQLDialect
        format_sql: true
  sql:
    init:
      mode: never                 # Controlled via DatabaseInitializer

jwt:
  secret: mySuperSecretKeyForJWTTokenGenerationThatIsLongEnoughForHS256Algorithm
  access-token-expiration: 600000  # 10 minutes (600,000 ms)
  refresh-token-expiration: 259200000  # 3 days (259,200,000 ms)

server:
  port: 8080
```

**Note**: The JWT secret should be at least 32 bytes for HS256. In production, use environment variables or secure vaults.

## Data Initialization

The system uses a `DatabaseInitializer` class that:
1. Waits for Spring to fully initialize the application context
2. Creates database schema via Hibernate DDL
3. Loads sample data from `resources/data.sql` using CommandLineRunner

**Sample Data Includes**:
- 3 pre-created users (testuser, john_doe, jane_smith)
- 7 products (Laptop, Mouse, Keyboard, Monitor, Headphones, USB Cable, Webcam)
- Sample purchase orders with different statuses (COMPLETED, PENDING, CANCELED)
- OrderItems linking orders to products

**Expected Results for testuser (user_id=1)**:
- Total Spent: $1,775.00 (only COMPLETED orders)
  - Order 1: Laptop (1×$1200) + Mouse (2×$25) = $1,250
  - Order 2: Keyboard (1×$75) + Monitor (1×$300) + Headphones (1×$150) = $525
- Purchased Items: Laptop, Mouse, Keyboard, Monitor, Headphones (5 unique items)

## Testing

### Using JetBrains HTTP Client

The `test-api.http` file contains a complete test workflow:

1. **Login**: Get tokens
2. **Get Summary**: Verify Stream API processing
3. **Refresh Token**: Get new access token
4. **Get Summary Again**: Verify new token works
5. **Logout**: Revoke all tokens
6. **Try Protected Endpoint**: Should return 401/403
7. **Try Token Refresh**: Should fail (refresh token revoked)

**To Run Tests**:
1. Open `test-api.http` in JetBrains IDE
2. Click the green play button next to each request
3. Observe responses and token extraction in the script console

### Using curl

```bash
# 1. Login
curl -X POST http://localhost:8080/api/inventory/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"testuser","password":"password123"}'

# 2. Get Summary (replace XXXXX with access token)
curl -H "Authorization: Bearer XXXXX" \
  http://localhost:8080/api/inventory/orders/my-summary

# 3. Logout
curl -X POST -H "Authorization: Bearer XXXXX" \
  http://localhost:8080/api/inventory/auth/logout

# 4. Try again (should fail)
curl -H "Authorization: Bearer XXXXX" \
  http://localhost:8080/api/inventory/orders/my-summary
```

## Project Structure

```
src/main/java/com/example/session20_ex3/
├── Session20Ex3Application.java          # Spring Boot entry point
├── config/
│   ├── SecurityConfig.java              # Spring Security configuration
│   └── DatabaseInitializer.java         # Database initialization bean
├── controller/
│   ├── AuthController.java              # Authentication endpoints
│   └── OrderController.java             # Order statistics endpoint
├── dto/
│   ├── LoginRequest.java                # Login request DTO
│   ├── LoginResponse.java               # Token response DTO
│   ├── RegisterRequest.java             # Registration request DTO
│   ├── RefreshTokenRequest.java         # Token refresh request DTO
│   └── OrderSummaryDTO.java             # Statistics response DTO
├── entity/
│   ├── AppUser.java                     # User entity
│   │── UserToken.java                   # Token revocation entity
│   ├── PurchaseOrder.java               # Order entity
│   ├── OrderItem.java                   # Order line item entity
│   ├── Product.java                     # Product entity
│   └── OrderStatus.java                 # Order status enum
├── repository/
│   ├── AppUserRepository.java           # User data access
│   ├── UserTokenRepository.java         # Token revocation data access
│   ├── PurchaseOrderRepository.java     # Order data access
│   ├── OrderItemRepository.java         # Order item data access
│   └── ProductRepository.java           # Product data access
├── security/
│   ├── JwtUtil.java                     # JWT generation & validation
│   ├── JwtAuthFilter.java               # JWT authentication filter
│   └── CustomUserDetailsService.java    # User details provider
└── service/
    ├── AuthService.java                 # Authentication business logic
    └── OrderService.java                # Order statistics business logic

src/main/resources/
├── application.yml                      # Application configuration
└── data.sql                             # Sample data initialization

test-api.http                           # API test suite
```

## Key Implementation Highlights

### 1. Stream API Usage (NO Traditional Loops)

The entire statistics calculation uses Stream API:

```java
// Filter only COMPLETED orders
orders.stream()
    .filter(order -> order.getStatus() == OrderStatus.COMPLETED)
    
    // Flatten nested OrderItem collection
    .flatMap(order -> order.getOrderItems().stream())
    
    // Calculate price for each item
    .mapToDouble(item -> item.getQuantity() * item.getUnitPrice())
    
    // Sum all prices
    .sum()
```

This demonstrates:
- ✅ Functional programming paradigm
- ✅ Lazy evaluation
- ✅ No manual loops or arrays
- ✅ Method chaining
- ✅ Declarative code

### 2. Database-Backed Token Revocation

Instead of JWT blacklisting or complex revocation schemes, this implementation:
- Stores refresh tokens in the database
- Marks them as revoked on logout
- Queries DB on every request to verify active session
- Simple and effective for medium-scale systems

### 3. Security Filter Chain

The Spring Security filter chain:
1. All requests → JwtAuthFilter
2. Extract and validate JWT
3. Query DB for token revocation status
4. Allow authenticated requests to protected endpoints
5. Deny revoked sessions

## Deployment Considerations

1. **Database**: Ensure MySQL/MariaDB is running and accessible
2. **JWT Secret**: Change to a secure, random value in production
3. **HTTPS**: Always use HTTPS in production
4. **Token Expiration**: Adjust based on security/UX requirements
5. **Password Strength**: Implement validation for strong passwords
6. **Rate Limiting**: Add to prevent brute force attacks
7. **Logging**: Implement audit logging for security events
8. **Error Handling**: Don't expose sensitive information in error responses

## Future Enhancements

1. Add refresh token rotation
2. Implement token claimed expiration checks
3. Add password reset functionality
4. Implement role-based access control (RBAC)
5. Add API rate limiting
6. Implement refresh token families for device tracking
7. Add OAuth2/OpenID Connect support
8. Migrate to H2 or PostgreSQL for better support
9. Add comprehensive logging and monitoring
10. Implement distributed session management for scalability

## Troubleshooting

### 401 Unauthorized on Protected Endpoints

**Cause**: Token missing, invalid, or revoked
**Solution**: 
1. Verify token is included in Authorization header
2. Check token hasn't expired
3. Verify user hasn't logged out
4. Get new token via login or refresh endpoints

### 403 Forbidden on Login

**Cause**: Authentication failed (wrong credentials)
**Solution**:
1. Verify username correct
2. Verify password correct
3. Check user exists in database
4. Verify no typos in credentials

### Database Connection Failed

**Cause**: MySQL not running or wrong credentials
**Solution**:
1. Start MySQL service
2. Verify connection string in application.yml
3. Check username/password
4. Verify database exists (creates automatically if not)

### Stream API Compilation Errors

**Cause**: Using Java version < 16 (toList() method added in Java 16)
**Solution**: Update Java to version 16+ or use `.collect(Collectors.toList())` instead

## References

- [Spring Security Documentation](https://spring.io/projects/spring-security)
- [JWT.io - JWT Introduction](https://jwt.io/introduction)
- [Java Stream API Guide](https://docs.oracle.com/javase/8/docs/api/java/util/stream/package-summary.html)
- [Spring Data JPA Documentation](https://spring.io/projects/spring-data-jpa)
- [Spring Boot Documentation](https://spring.io/projects/spring-boot)

## License

MIT License

## Author

Developed as part of Academic Assignment - Session 20, Exercise 3

