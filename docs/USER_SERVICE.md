# WePick — User Microservice

## Overview
Manages user registration, authentication, JWT generation
and user profile retrieval.

## Technology Stack
- Java 21
- Spring Boot
- Spring Security
- Spring Data JPA
- PostgreSQL
- JWT and BCrypt
- JUnit and Mockito

## Configuration
- Port: 8081
- Database: wepick_users
- JWT expiration: 3600 seconds
- Roles: CUSTOMER, DRIVER

## API Endpoints

| Method | Endpoint | Authentication |
|---|---|---|
| POST | /api/users/register | Public |
| POST | /api/users/login | Public |
| GET | /api/users/me | JWT |
| GET | /api/users/health | Public |
| GET | /actuator/health | Public |

## Implemented Features
- User registration and login
- Input validation
- Duplicate email prevention
- BCrypt password hashing
- Stateless JWT authentication
- Role-based authorization testing
- Global exception handling
- Environment-based secret management

## Testing
- 6 UserService unit tests
- 7 JwtService unit tests
- Manual Postman API testing

## Status
M03 - Completed
Next: M04 - Booking Microservice