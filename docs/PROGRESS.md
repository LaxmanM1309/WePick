# WePick — Development Progress

## Current Checkpoint

- Completed step: M01 — Project Initialization
- Status: Completed
- Next module: M02.01 — Functional requirements and use cases
- Completion date: December 28, 2026

## Completed Modules

- [x] M01.01 — Development environment setup
- [x] M01.02 — Initial repository structure
- [x] M01.03 — Spring Initializr and User Service setup
- [x] M01.04 — PostgreSQL database configuration
- [x] M01.05 — First REST endpoint and Actuator health check
- [x] M01.06 — Git initialization and first commit

## Environment

- Target Java version: 21 LTS
- IDE: IntelliJ IDEA
- Build tool: Maven
- Database: PostgreSQL
- Architecture: Microservices
- Repository strategy: Monorepo

Actual Java SDK and Spring Boot versions should be confirmed from the local configuration and pom.xml.

## User Service

- Group: com.wepick
- Artifact: user-service
- Package: com.wepick.user
- Port: 8081
- Database: wepick_users
- Database user: wepick_user
- Database password: DB_PASSWORD environment variable

## Implemented Files

- UserServiceApplication.java
- controller/HealthController.java
- resources/application.properties
- pom.xml

## Verified Endpoints

- GET /api/users/health — Working
- GET /actuator/health — UP
- GET /actuator/health/db — UP

PostgreSQL database connectivity has been successfully verified through Spring Boot Actuator.

## Architecture Decisions

- Microservices from the beginning
- Separate database ownership for each service
- Single GitHub repository
- New React frontend
- Simulated GPS tracking initially
- REST communication before Kafka
- Advanced infrastructure introduced after MVP

## Known Technical Debt

- Hibernate ddl-auto=update is used during development.
- Actuator health details are exposed for local testing.
- Database migrations using Flyway will be introduced later.
- Authentication and authorization are not yet implemented.
- Automated tests have not yet been verified.

## Current Tasks

- Create root .gitignore
- Create README.md
- Confirm all project documentation files exist
- Initialize Git repository
- Review staged files for credentials
- Create initial commit
- Push to GitHub

## Next Module

M02.01 — Functional requirements and use cases.

## Continuation Instructions

Read MASTER_PROMPT.md, MODULES.md and this file before continuing.

Do not regenerate the User Service or repeat PostgreSQL configuration.

Complete M01.06 before starting M02.

## GitHub Repository

- URL: https://github.com/LaxmanM1309/WePick
- Branch: main
- Initial commit: bdbc1c0
- Remote: origin
- Push status: Successful

## Current Checkpoint

- Completed: M01 — Project Initialization
- Completed: M02 — Database Design and API Planning
- Next: M03.01 — User Entity and Repository
- Development deadline: January 15, 2027
- Daily commitment: 2 hours
- Project scope: Resume-worthy MVP

## M02 Progress

- [x] M02.01 — Functional requirements
- [x] M02.02 — Microservice responsibilities
- [x] M02.03 — Entities and relationships
- [x] M02.04 — Database schema design
- [x] M02.05 — REST API contracts
- [x] M02.06 — Booking lifecycle

## Design Reference

docs/SYSTEM_DESIGN.md

## Deferred Technologies

Kafka, Redis, Grafana, Prometheus, Kubernetes,
AI integration and production infrastructure.
