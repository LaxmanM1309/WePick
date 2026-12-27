# WePick

A microservices-based vehicle relocation platform connecting vehicle owners with drivers for convenient intercity vehicle transportation.

## Project Overview

WePick aims to provide a secure and scalable platform for vehicle relocation, driver assignment, fare estimation, booking management and real-time vehicle tracking.

## Planned Architecture

WePick follows a microservices architecture with independently deployable services and database-per-service ownership.

| Service          | Port | Status      |
| ---------------- | ---- | ----------- |
| API Gateway      | 8080 | Planned     |
| User Service     | 8081 | Initialized |
| Booking Service  | 8082 | Planned     |
| Driver Service   | 8083 | Planned     |
| Tracking Service | 8084 | Planned     |

## Technology Stack

### Backend

- Java 21 (target version)
- Spring Boot
- Spring Data JPA
- Hibernate
- PostgreSQL
- Maven

### Planned Technologies

- Spring Security and JWT
- Spring Cloud Gateway
- React and TypeScript
- WebSocket
- Redis
- Apache Kafka
- Docker
- Prometheus and Grafana

## Current Implementation

- Spring Boot User Service initialization
- PostgreSQL database connectivity
- Custom REST health endpoint
- Spring Boot Actuator health monitoring

## Available Endpoints

| Method | Endpoint            | Description                  |
| ------ | ------------------- | ---------------------------- |
| GET    | /api/users/health   | User Service health response |
| GET    | /actuator/health    | Application health           |
| GET    | /actuator/health/db | Database health              |

## Running Locally

1. Install Java 21 and PostgreSQL.
2. Create the wepick_users database and wepick_user database account.
3. Configure the DB_PASSWORD environment variable.
4. Navigate to backend/user-service.
5. Run the application using the Maven Wrapper.

Windows:

    .\mvnw.cmd spring-boot:run

The User Service runs at http://localhost:8081.

## Development Roadmap

- [x] Project initialization and repository setup
- [x] Database design and API planning
- [ ] User Service
- [ ] Booking Service
- [ ] Driver Service
- [ ] API Gateway
- [ ] Tracking Service
- [ ] Frontend integration
- [ ] Scalability and event-driven architecture
- [ ] Testing, monitoring and deployment

## Project Documentation

Refer to the docs directory for architecture decisions, development modules and progress checkpoints.

## Author

Laxman M

Built as a hands-on software engineering project focused on backend development, microservices and distributed systems.

## Project Status

Under active development.
