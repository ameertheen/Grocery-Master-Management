# 2. Non-functional requirements

These constraints apply to the single-user monthly grocery planner defined in the functional requirements. Identifiers cited from that document keep the same meaning here.

## 2.1 Stack pin

| Item | Pin |
| --- | --- |
| JDK | 21 |
| Spring Boot | 4.2.0 |
| Build | Maven Wrapper 3.9.11 |
| Persistence | Spring Data JPA, used only in infrastructure adapters |
| Validation | Jakarta Validation on HTTP request bodies |
| Migrations | Flyway, managed by Spring Boot 4.2.0 |
| Database | MySQL 8.0, InnoDB, `utf8mb4` / `utf8mb4_unicode_ci` |
| Frontend | Angular 22.3.x, Bootstrap 5.3.9 |
| Frontend tests | Vitest, the Angular CLI 22 default |
| Backend tests | JUnit 5 and Mockito |
| Node.js | 26 LTS for the Angular 22 toolchain. Angular 22 also accepts `^22.22.3` and `^24.15.0` |
| Currency | INR. No currency column. `app.currency` is `INR` |

The pins above are the Phase 1 toolchain. Spring Boot 4.2.0, Angular 22.3.x, and Node.js 26 LTS replace the earlier 3.3 / 16 / 18 pin.

OD-17: Closed for Phase 1. The maintained-line recommendation was accepted as Spring Boot 4.2.0 and Angular 22.

OD-20: Approved. Phase 1 uses the versions in the table above. Patch levels are Spring Boot 4.2.0, Angular CLI 22.3.1, TypeScript ~6.0.2, RxJS ~7.8.0, and Bootstrap 5.3.9.

OD-18: Testcontainers is not in the approved stack. Backend tests use JUnit 5 and Mockito. Web-layer tests use Spring MockMvc with collaborators mocked. The MySQL integration test runs only when `SPRING_DATASOURCE_PASSWORD` is set. Testcontainers is not added.

## 2.2 Single-user deployment

| ID | Requirement |
| --- | --- |
| NFR-U1 | Version 1 does not implement registration, login, sessions, or authorization. |
| NFR-U2 | The API trusts every caller who can reach it. The intended deployment is one person on a machine they control. |
| NFR-U3 | The local profile binds the API and the Angular dev server to localhost. Putting this API on a shared network without an approved authentication design is outside version 1. |
| NFR-U4 | Secrets for MySQL still come from the environment. They are not committed. There is no JWT signing key in version 1. |

## 2.3 Money and quantity

| ID | Requirement |
| --- | --- |
| NFR-M1 | Java calculations that produce or compare money or quantity use `BigDecimal`. `float` and `double` are not used for those values in domain code, JSON mapping of money, or JDBC bindings. |
| NFR-M2 | Quantities are `DECIMAL(10,3)`. Unit prices are `DECIMAL(12,4)`. Money totals and the budget limit are `DECIMAL(12,2)`. |
| NFR-M3 | A line total is quantity × unit price, then `setScale(2, RoundingMode.HALF_UP)`. A monthly or transaction total is the sum of line totals that are already scaled to 2 decimal places. |
| NFR-M4 | A unit price of zero is allowed. A planned quantity or a purchase quantity must be greater than zero. |
| NFR-M5 | JSON numbers for these fields are parsed into `BigDecimal`. They are not parsed through a binary floating type. |
| NFR-M6 | The workspace currency is INR. The schema and the API do not store a currency code. `app.currency` is `INR`. |

## 2.4 Integrity of history

| ID | Requirement |
| --- | --- |
| NFR-H1 | Price history inserts are the only writes to `item_price_history`. The application exposes no update or delete for that table. |
| NFR-H2 | Finalizing a plan copies resolved `TO_BUY` unit prices onto the plan lines in the same transaction as the status change. Later reads of that plan's estimate use the copies. |
| NFR-H3 | Recording a purchase inserts the transaction, its lines, the derived purchase-status update, and any `ACTUAL_PURCHASE` history rows in one transaction. The estimated unit price column is not assigned in that transaction. |
| NFR-H4 | The worked example in functional requirements section 1.15 is an automated test once the corresponding phase exists. |

## 2.5 Validation responsibilities

| Layer | Responsibility |
| --- | --- |
| HTTP request | Jakarta Validation for presence, length, numeric range, and enum shape. |
| Use case | Cross-row rules: one plan per month, essential review complete, plan status allows the action, item belongs to the plan, category is active when chosen for a new master row. |
| Domain | Price resolution, estimate arithmetic, purchase-status derivation, and the essential-review policy. |
| Database | Primary keys, foreign keys, unique month, check constraints for enums and non-negative money. |

A request that fails bean validation returns 400. A business rule failure returns 409 or 422 as catalogued in the REST design. The database constraint is a backstop, not the message the user sees.

## 2.6 Performance

Design load for this single workspace: 50 categories, 1,000 master items, 2,000 price rows, 36 monthly plans, and 200 lines on the largest plan.

| ID | Requirement |
| --- | --- |
| NFR-P1 | Master search, plan detail, estimate, checklist, and dashboard return in under 300 ms at the 95th percentile on a local MySQL 8 instance at that load, excluding browser network time. |
| NFR-P2 | Item and price history lists are paginated. Default page size is 20. Maximum is 100. |
| NFR-P3 | Lines for one plan are returned in one response. The server rejects a plan that would exceed 500 lines. |

No cache is introduced in version 1.

## 2.7 Usability

| ID | Requirement |
| --- | --- |
| NFR-UX1 | Shopping mode is usable at 375 px width and at 1280 px. Checklist actions are large enough to tap. |
| NFR-UX2 | Unreviewed essential lines are indicated by text, not by color alone. |
| NFR-UX3 | Partial purchase shows planned, purchased, and remaining quantities together. |
| NFR-UX4 | Field errors from the API appear next to the control. Other errors appear once at page level. |
| NFR-UX5 | Supported browsers: current Chrome, Firefox, and Edge. Shopping mode is also checked in current mobile Chrome and Safari. |
| NFR-UX6 | Visible strings live in Angular locale files. Only English is shipped. |

WCAG 2.1 AA remains the target for the screens in section 1.14 of the functional requirements: contrast, keyboard access to forms, and names for icon-only buttons.

## 2.8 Maintainability

| ID | Requirement |
| --- | --- |
| NFR-A1 | Domain and application code do not import Spring, Spring Data, JPA, or web types. |
| NFR-A2 | Use cases depend on repository interfaces. Infrastructure adapters implement those interfaces with Spring Data JPA. |
| NFR-A3 | Controllers map HTTP to a use case and map the result to a response. They do not calculate estimates or purchase status. |
| NFR-A4 | Angular feature folders do not import another feature's internal files. Shared UI and the API client layer sit outside features. |
| NFR-A5 | An ArchUnit test fails the build if a domain or application package depends on infrastructure or web. |
| NFR-A6 | Package root is `com.grocery`. The Angular workspace project is `frontend` inside the `frontend` directory. |

## 2.9 Operability

| ID | Requirement |
| --- | --- |
| NFR-O1 | Schema changes are Flyway versions. Startup applies them. |
| NFR-O2 | `GET /actuator/health` includes database status for the operator. It is not a product screen. |
| NFR-O3 | Unexpected errors return `INTERNAL_ERROR` and a correlation id that is also logged. The response does not include exception text. |
| NFR-O4 | Request logs include method, path template, status, and duration. They omit request bodies, which can contain notes. |
| NFR-O5 | Operational backup is a manual `mysqldump` of the application schema. Restore steps are written in phase 9. Point-in-time recovery is out of scope. |

## 2.10 Client and API compatibility

- The API is JSON, camelCase, under `/api/v1`.
- Dates are `YYYY-MM-DD`. Timestamps are ISO-8601 UTC.
- Unknown JSON properties on requests are rejected.
- The browser calls only this API for product data. Estimate arithmetic shown on screen comes from the estimate endpoint.
