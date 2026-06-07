# Inventory Management System - Security & Statistics Module

This is a Spring Boot application for managing inventory with JWT authentication and order statistics using Java Stream API.

## Features

### Security Module
- **JWT Authentication**: Access Token (10 minutes) and Refresh Token (3 days)
- **Token Management**: Refresh tokens stored in database for revocation support
- **Protected Endpoints**: All order endpoints require authentication
- **Logout Support**: Revokes all active tokens for a user

### Statistics Module (Stream API)
- **Order Summary API**: Calculates total spent and purchased products
- **Stream API Only**: No traditional loops or arrays in Service layer
- **Filtering**: Only includes COMPLETED orders
- **Aggregation**: Calculates total spent using flatMap, mapToDouble, and sum
- **Distinct Products**: Extracts unique product names using distinct()

## Technology Stack
- Spring Boot 4.0.6
- Spring Security
- Spring Data JPA
- MySQL Database
- JWT (jjwt 0.12.3)
- Java 21

## Database Schema

### Entities
- **AppUser**: id, username, password, email
- **UserToken**: id, refresh_token, is_revoked, is_expired, expiry_date, user_id
- **Product**: id, name, price
- **PurchaseOrder**: id, order_date, status (PENDING, COMPLETED, CANCELED), user_id
- **OrderItem**: id, order_id, product_id, quantity, unit_price

## Configuration

### Database Configuration (application.yml)
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/inventory_db?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC
    username: root
    password: root
```

Update the username and password according to your MySQL setup.

## Running the Application

1. Ensure MySQL is running and accessible
2. Update database credentials in `src/main/resources/application.yml`
3. Run the application:
   ```bash
   ./gradlew bootRun
   ```
   Or on Windows:
   ```bash
   gradlew.bat bootRun
   ```

The application will:
- Create the database if it doesn't exist
- Create all tables automatically (ddl-auto: update)
- Load sample data from `data.sql`

## API Endpoints

### Authentication Endpoints

#### Register User
```
POST /api/inventory/auth/register
Content-Type: application/json

{
  "username": "testuser",
  "password": "password123",
  "email": "test@example.com"
}
```

#### Login
```
POST /api/inventory/auth/login
Content-Type: application/json

{
  "username": "testuser",
  "password": "password123"
}

Response:
{
  "accessToken": "...",
  "refreshToken": "..."
}
```

#### Refresh Token
```
POST /api/inventory/auth/refresh
Content-Type: application/json

{
  "refreshToken": "..."
}

Response: "newAccessToken"
```

#### Logout
```
POST /api/inventory/auth/logout
Authorization: Bearer {accessToken}

Response: "Logged out successfully"
```

### Order Endpoints (Protected)

#### Get Order Summary
```
GET /api/inventory/orders/my-summary
Authorization: Bearer {accessToken}

Response:
{
  "totalSpent": 1775.0,
  "purchasedItems": ["Laptop", "Mouse", "Keyboard", "Monitor", "Headphones"]
}
```

## Testing

Use the provided `test-api.http` file to test the complete flow:

1. Register a new user (optional - sample users already exist)
2. Login to get tokens
3. Get order summary (shows Stream API statistics)
4. Refresh access token
5. Logout (revokes all tokens)
6. Try to access with revoked token (should return 401)

### Sample Data

The application includes sample data in `src/main/resources/data.sql`:
- 3 users: testuser, john_doe, jane_smith (password: password123)
- 7 products
- Multiple orders with different statuses (COMPLETED, PENDING, CANCELED)

### Expected Results for testuser
- **Total Spent**: $1775.00 (from COMPLETED orders only)
- **Purchased Items**: Laptop, Mouse, Keyboard, Monitor, Headphones (5 unique products)

## Stream API Implementation

The `OrderService.getMyOrderSummary()` method demonstrates Stream API usage:

```java
// Filter COMPLETED orders and calculate total spent
Double totalSpent = orders.stream()
    .filter(order -> order.getStatus() == OrderStatus.COMPLETED)
    .flatMap(order -> order.getOrderItems().stream())
    .mapToDouble(item -> item.getQuantity() * item.getUnitPrice())
    .sum();

// Extract unique product names from completed orders
List<String> purchasedItems = orders.stream()
    .filter(order -> order.getStatus() == OrderStatus.COMPLETED)
    .flatMap(order -> order.getOrderItems().stream())
    .map(item -> item.getProduct().getName())
    .distinct()
    .toList();
```

No traditional loops or arrays are used in the Service layer - all data processing uses Stream API operations.

## Security Notes

- Access tokens expire after 10 minutes
- Refresh tokens expire after 3 days
- Refresh tokens are stored in the database for revocation support
- The JWT filter checks the database on every request to ensure tokens haven't been revoked
- Logout marks all active tokens as revoked
