# 3. System architecture

## 3.1 Style

The backend is one Spring Boot process organized by feature module. Inside each feature, dependencies point inward:

```text
web  →  application  →  domain
              ↑
       infrastructure
```

`domain` and `application` do not depend on Spring, JPA, or HTTP. `infrastructure` implements application repository ports with Spring Data JPA. `web` is the REST adapter. `config` wires Spring, Jackson, Flyway, and the local datasource.

The Angular application is a separate deployable. It calls `/api/v1` and does not read MySQL.

```mermaid
flowchart LR
  subgraph client [Browser]
    Angular[Angular 22]
  end
  subgraph api [Spring Boot process]
    Web[web adapters]
    App[application use cases]
    Domain[domain rules]
    Infra[JPA adapters]
  end
  MySQL[(MySQL 8)]
  Angular -->|JSON /api/v1| Web
  Web --> App
  App --> Domain
  App --> Infra
  Infra --> MySQL
```

There is no authentication component, message broker, or cache. Version 1 does not run a scheduler. Review state, estimates, and purchase status change only when a use case runs.

## 3.2 Backend modules

Root package: `com.grocery`.

| Module | Responsibility |
| --- | --- |
| `common` | Money and quantity types, unit catalog, domain errors. No Spring. |
| `category` | Category lifecycle. |
| `grocery` | Grocery master lifecycle. |
| `pricing` | Append-only price history and applicable-price resolution. |
| `planning` | Monthly plan creation, essential synchronization, candidate selection, manual lines, quantity overrides, finalize, and complete. |
| `guardian` | Essential-review policy and the review use case. |
| `estimation` | Budget limit, plan-line price override, and estimate calculation. |
| `purchase` | Shopping checklist query and purchase recording. |
| `dashboard` | Read model for one month. |
| `config` | Spring configuration, Flyway, Jackson `BigDecimal` handling, local and production profiles. |

Each feature module uses the same internal packages where it has behavior:

```text
category/
  domain/
  application/
  infrastructure/
  web/
```

`dashboard` has application, infrastructure, and web. It has no command model. `config` has no domain.

A use case is one application class with one public method. It is the transaction boundary. The Spring `@Transactional` annotation is applied on the application class through a configuration that does not require domain types to import Spring. If that annotation coupling is awkward at skeleton time, infrastructure defines a transactional wrapper around the use case. Either way, domain types stay free of Spring, and one use case still commits or rolls back as a unit.

## 3.3 Where rules live

| Rule | Home |
| --- | --- |
| Latest applicable price (OD-15) | `pricing` domain |
| Estimate formula, rounding, subtotals | `estimation` domain |
| Essential lines block finalization while `NEEDS_REVIEW` | `guardian` domain policy, called by `planning`'s finalize use case |
| Purchase status from the sum of purchase quantities | `purchase` domain |
| Snapshot copy at plan creation and at essential synchronization | `planning` domain |
| Freeze estimated prices at finalization | `planning` use case, using the pricing resolver and then writing line snapshots |
| Append `ACTUAL_PURCHASE` without editing the estimate | `purchase` use case |

Controllers do not contain these branches.

`planning` may depend on the `guardian` policy type and the `pricing` resolver interface. `purchase` may depend on the pricing port that appends a history row. `estimation` may depend on the pricing resolver. Feature modules do not depend on another feature's JPA entities or controllers.

`dashboard` defines its own query port. Its infrastructure adapter reads the tables it needs. The dashboard application service does not call command use cases.

## 3.4 Repository ports

Application code sees interfaces such as `GroceryItemRepository`, `PriceHistoryRepository`, and `MonthlyPlanRepository`. Methods express the use case (`findActiveEssentials`, `insertPrice`, `findPlanForMonth`). They do not return JPA entities.

Infrastructure maps rows to domain objects inside the adapter. Lazy loading does not cross into a controller.

Price history's adapter exposes `insert` and queries. It does not expose `save` of a mutable aggregate that could overwrite a row.

## 3.5 Transaction boundaries

| Use case | Transaction writes |
| --- | --- |
| Create, update, deactivate, or activate a category or item | That master row only. |
| Record a manual price | One insert into `item_price_history`. |
| Create a monthly plan | One list row and one line per active essential item. |
| Synchronize essentials | Lock the draft plan. Insert lines only for active `ESSENTIAL` items whose id is not already on the plan. Do not update existing lines. Reject unless status is `DRAFT`. A second call inserts zero rows. |
| Select a candidate or add a manual line | One plan line. Rejected unless the plan is `DRAFT`. Essential master items are rejected on select. |
| Remove a non-essential line, override quantity, or set a review status | That line, and only while `DRAFT`. |
| Override a line's estimated price | That line's override fields. No price-history insert. `DRAFT` only. |
| Set the budget limit | The plan's budget column. Allowed in `DRAFT` and `FINALIZED` (OD-19). |
| Finalize | Lock the plan row. Require the confirmation flag. Re-check essential review and unpriced `TO_BUY` lines. Set `FINALIZED`, `finalized_at`, and frozen prices for `TO_BUY` lines. |
| Record a purchase | Lock the plan row. The client has already confirmed the lines. Insert the transaction and lines. Recompute purchase status for each touched plan line. Insert `ACTUAL_PURCHASE` history for master-backed items. Do not update estimated prices. Plan must be `FINALIZED`. No update or delete follows. |
| Complete | Lock a `FINALIZED` plan. Require `acknowledgePendingCount` to equal the current count of `TO_BUY` lines that are not `PURCHASED`. Set `COMPLETED` and `completed_at`. Do not change `purchase_status`. |

A failure rolls the transaction back. Finalize either freezes every required price or leaves the plan a draft. Purchase recording either stores the transaction and the matching history rows or stores none of them.

The unique key on year and month, and the absence of an update path for price history, back up these rules in the database.

## 3.6 Validation

HTTP records in `web` carry Jakarta Validation annotations. The controller does not call a use case when validation fails.

Use cases check identity, plan status, and ownership of a line by its plan. Domain types reject a non-positive quantity, an unknown unit, and a money scale that does not match section 2.3 of the non-functional requirements.

Database check constraints repeat the enum lists and the non-negative constraints so a defective adapter cannot persist a status the domain does not define.

## 3.7 Request path

```mermaid
sequenceDiagram
  participant UI as Angular
  participant Web as Finalize controller
  participant Plan as FinalizeMonthlyPlan
  participant Guard as EssentialReviewPolicy
  participant Price as ApplicablePrice
  participant DB as MySQL
  UI->>Web: POST /api/v1/monthly-plans/4/finalize with confirmed true
  Web->>Plan: plan id
  Plan->>DB: lock plan and load lines
  Plan->>Guard: essential lines
  Guard-->>Plan: unreviewed ids, or allowed
  Plan->>Price: resolve each non-overridden TO_BUY line
  Plan->>DB: freeze prices and set FINALIZED
  Plan-->>Web: plan
  Web-->>UI: 200
```

If the policy returns unreviewed essentials, the use case throws before any price is written. The controller maps that exception to `422 ESSENTIALS_NOT_REVIEWED`.

## 3.8 Frontend

```text
src/app
  core
    api       HTTP clients and error mapping, no feature UI
  shared
    ui        Bootstrap 5 form field, page header, empty state, money and quantity display
  features
    dashboard
    categories
    grocery-master
    monthly-planning
    essential-guardian
    price-management
    budget-estimation
    shopping-mode
    purchase-history
```

| Route | Feature |
| --- | --- |
| `/dashboard` | dashboard |
| `/categories` | categories |
| `/grocery` | grocery-master |
| `/grocery/:itemId/prices` | price-management |
| `/plans` | monthly-planning |
| `/plans/:planId` | monthly-planning |
| `/plans/:planId/review` | essential-guardian |
| `/plans/:planId/budget` | budget-estimation |
| `/plans/:planId/shop` | shopping-mode |
| `/plans/:planId/purchases` | purchase-history |
| `/reports` | purchase-history |

The essential-review screen reads `GET /api/v1/monthly-plans/{planId}/essential-review` and shows that payload's counts: total essentials, reviewed, `NEEDS_REVIEW`, `TO_BUY`, `IN_STOCK`, and `NOT_REQUIRED`. Lines with `reviewRequired` show the words "Review required". The finalize control is disabled while `finalizationBlocked` is true. When it is enabled, a confirmation dialog precedes `POST .../finalize`.

The purchase screen lists the quantities and actual unit prices and posts only after the user confirms. It offers no edit or delete of a saved transaction. Purchase void remains a deferred enhancement.

The complete action shows the pending `TO_BUY` count from the server and sends that count back as `acknowledgePendingCount`. It does not change purchase statuses in the client.

Feature components call `core/api`. They do not reimplement estimate rounding or purchase-status rules. Shared components do not import features.

Bootstrap 5 is the UI toolkit. Shopping mode uses a single column of lines at 375 px.

## 3.9 Configuration

| Profile | Use |
| --- | --- |
| `local` | Developer machine, MySQL reachable from localhost, Angular origin `http://localhost:4200`, API bound to localhost. |
| `prod` | Environment-supplied JDBC URL. Still a single-user deployment (NFR-U2). |

`application.properties` contains no database password. The local profile may document the disposable Compose password once Compose exists in phase 9. That password is not reused for a shared database.

## 3.10 Phase 1 shape

After this design is approved, phase 1 creates only the empty structure:

```text
backend/     Maven project, package folders, ArchUnit test, health and datasource
frontend/    Angular 22 workspace, Bootstrap 5.3, shell and placeholder routes
```

Phase 1 does not create Flyway business tables, use cases, or forms. Docker Compose is phase 9, as listed in the roadmap. This revision creates neither tree.

## 3.11 Deliberate exclusions

- JPA entities as the domain model, or as the JSON response.
- A shared service that both reviews items and records purchases.
- Estimate math in Angular that can disagree with the server.
- User, household, recipe, and meal-plan modules.
- Microservices. One database transaction must freeze a plan or record a purchase atomically (section 3.5).
