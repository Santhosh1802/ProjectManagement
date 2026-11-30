# DevFlow Backend (`ProjectManagement`)

Spring Boot REST & WebSocket backend for the DevFlow Project Management SaaS platform.

## Tech Stack
* **Runtime & Framework**: Java 21, Spring Boot, Spring Security (Session/Cookie + OAuth2/OIDC + Method Security `@PreAuthorize`)
* **Persistence & Migrations**: Spring Data JPA, PostgreSQL, Flyway (`src/main/resources/db/migration/V1`–`V13`)
* **Caching & Messaging**: Redis, Apache Kafka (with automatic `AFTER_COMMIT` in-process fallback when `KAFKA_ENABLED=false`), STOMP WebSockets

## Package Guide (Unified Modular Monolith)
See [../docs/ARCHITECTURE.md](../docs/ARCHITECTURE.md) for the complete bounded-context package map:
* **Platform Infrastructure (`platform/`)**: `config`, `security`, `kafka`, `realtime`, `event`, `exception`, `dto` (`ApiResponse`, `PageResponse`), `controller` (`HealthController`)
* **Identity & Multi-Tenancy**: `auth`, `users`, `workspace`, `superadmin`
* **Project & Task Delivery**: `projects` (including `projects/phase`), `tasks` (tasks, subtasks & dependencies), `workflow` (automation rules & `workflow/column`), `savedview`, `search`
* **Collaboration & Intelligence**: `comment`, `attachment`, `chat`, `whiteboard`, `analytics`, `audit`, `notification`

## Configuration & Secret Hygiene
Never hardcode live API keys or credentials in `src/main/resources/application.properties`. Supply secrets via environment variables (`SENDGRID_API_KEY`, `SPRING_DATASOURCE_PASSWORD`, `SUPER_ADMIN_PASSWORD`, etc.).
