# Smart Grocery Planner

Personal monthly grocery planning and budget management for one user and one grocery workspace. Amounts are in INR (₹). There is no registration or multi-user access.

Phase 1 is the project skeleton. Grocery categories, plans, prices, budgets, and purchases are not implemented yet.

## Versions

| Component | Version |
| --- | --- |
| Java | 21 |
| Spring Boot | 4.2.0 |
| Maven Wrapper | 3.9.11 |
| MySQL | 8 |
| Flyway | managed by Spring Boot 4.2.0 (12.11.0) |
| Angular | 22.3.x (`@angular/core` ^22.3.0, CLI 22.3.1) |
| TypeScript | ~6.0.2 |
| RxJS | ~7.8.0 |
| Bootstrap | 5.3.9 |
| Node.js | 26 LTS (verified with 26.15.0). Angular 22 also accepts Node ^22.22.3 or ^24.15.0 |
| Test runners | JUnit 5 (Jupiter 6.1.3 via Spring Boot), Mockito, Angular Vitest |

This toolchain replaces the earlier Spring Boot 3.3 / Angular 16 pin. OD-20 is decided for Phase 1.

## Documents

1. [Functional requirements](docs/01-functional-requirements.md)
2. [Non-functional requirements](docs/02-non-functional-requirements.md)
3. [System architecture](docs/03-system-architecture.md)
4. [Database design](docs/04-database-design.md)
5. [REST API design](docs/05-rest-api-design.md)
6. [Development roadmap](docs/06-development-roadmap.md)

## Database

MySQL 8 must be running locally. Create a database and user, then put the password in `.env` (copied from `.env.example`). Do not commit `.env`.

```sql
CREATE DATABASE smart_grocery CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'grocery'@'localhost' IDENTIFIED BY 'choose-a-password';
GRANT ALL PRIVILEGES ON smart_grocery.* TO 'grocery'@'localhost';
FLUSH PRIVILEGES;
```

The backend reads `.env` from the repository root (or from `backend/`) on startup. Restart the API after changing it.

Flyway runs `backend/src/main/resources/db/migration/V1__infrastructure_baseline.sql` on startup. That migration does not create business tables.

## Backend

From `backend`:

```powershell
.\mvnw.cmd -B clean verify
.\mvnw.cmd spring-boot:run
```

- API health: `GET http://localhost:8080/api/v1/system/health`
- Actuator health: `GET http://localhost:8080/actuator/health`

`DatabaseConnectivityIntegrationTest` runs only when `SPRING_DATASOURCE_PASSWORD` is set. `clean verify` still passes without it and skips those two tests.

## Frontend

Use a Node.js version accepted by Angular 22. This workspace was built with Node.js 26.15.0.

From `frontend`:

```powershell
npm install
npm test
npm run build
npm start
```

The dev server is `http://localhost:4200`.

## Layout

```text
backend/     Spring Boot 4.2, package com.grocery
frontend/    Angular 22 standalone application
docs/        Approved product design
```
