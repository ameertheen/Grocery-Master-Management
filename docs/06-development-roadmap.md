# 6. Development roadmap

Implementation of Phase 1 uses the approved toolchain in the non-functional requirements: Spring Boot 4.2.0, Angular 22.3.x, and Node.js 26 LTS (OD-17, OD-20). Testcontainers stays out (OD-18).

The acceptance story shared by phases 4 through 8 is the worked example in functional requirements section 1.15.

## Phase 0 — Product and technical documentation review

**Scope.** Replace the household meal-planner design with the single-user monthly grocery planner. No runtime code.

**Backend tasks.** None.

**Frontend tasks.** None.

**Database changes.** None.

**API changes.** None. The REST document is the contract to review.

**Required tests.** None.

**Definition of done.** All seven documents describe the same product. Open decisions are visible, including OD-7 and OD-20. You approve the documents or mark changes. Phase 1 does not start until OD-20 explicitly approves the pinned toolchain or a written replacement. This phase does not change versions.

## Phase 1 — Backend and Angular project skeleton

**Scope.** Empty projects that compile and enforce module boundaries. No grocery behavior. Starts only after OD-20.

**Backend tasks.** Maven project, Java 21, Spring Boot 4.2.0. Package folders under `com.grocery`. Actuator health, local and production profiles, and Flyway with an infrastructure baseline only.

**Frontend tasks.** Angular 22.3 application, Bootstrap 5.3.9, feature routes, and a dashboard placeholder. Unit tests use the Angular CLI Vitest runner.

**Database changes.** None. No tables and no Docker Compose in this phase.

**API changes.** `GET /actuator/health` only. No `/api/v1` product routes.

**Required tests.** ArchUnit boundary test. Frontend smoke spec. `mvn test` and the Angular unit test script pass without a database.

**Definition of done.** Both projects build on the toolchain approved in OD-20. The boundary test fails if domain or application code is made to import Spring or JPA. The shell shows the feature titles. No use case, form, or table exists. Spring Boot, Angular, and Node versions match that approval and were not changed ad hoc.

## Phase 2 — Category and grocery master management

**Scope.** FR-C1–FR-C3, FR-G1–FR-G5, OD-8, OD-9.

**Backend tasks.** Category and grocery domain models, repository ports, use cases, JPA adapters, and controllers.

**Frontend tasks.** Category screens and grocery master screens: list, search, create, edit, deactivate, and activate.

**Database changes.** Flyway version creating `grocery_categories` and `grocery_items` as specified in the database design.

**API changes.** Category routes and grocery-item routes in REST sections 5.3 and 5.4.

**Required tests.** JUnit tests for name normalization and for rejecting a non-positive default quantity. Mockito tests for duplicate name and for OD-9. Jasmine tests for the master form validation messages. MockMvc test that an inactive category cannot be assigned to a new item.

**Definition of done.** The user can maintain categories and items from the Angular screens. Deactivated rows remain in the database and disappear from the default lists. No monthly plan exists yet.

## Phase 3 — Price history management

**Scope.** FR-R1, FR-R3, FR-R4's lookup rule (OD-15), FR-H5, FR-H6. Plan overrides and purchase-written prices are later phases.

**Backend tasks.** Pricing domain resolver, append-only repository port, record and list use cases, price-change query.

**Frontend tasks.** Price history screen from a grocery item: list, add manual estimate, show applicable price, show increase and decrease.

**Database changes.** Flyway version creating `item_price_history` without `purchase_transaction_item_id`. That column arrives in phase 7.

**API changes.** REST section 5.5, including the absence of update and delete.

**Required tests.** Resolver tests for a later effective date, a same-date higher id, a different unit ignored, and an empty history. A repository-port test, with a fake or Mockito verification, that the use case calls insert and has no update method on the port. Jasmine test that the history form posts a manual estimate.

**Definition of done.** A new price adds a row and the previous row is still returned unchanged. Applicable price matches OD-15.

## Phase 4 — Monthly grocery planning

**Scope.** FR-P1–FR-P10 except finalize and complete, which land in phases 5 and 7. Includes candidate selection, manual lines, quantity override, and essential synchronization (OD-1, OD-2, OD-3, OD-14).

**Backend tasks.** Planning use cases for create, list, get, candidates, add line, remove line, override quantity, and essential synchronization. Snapshot fields copied at insert. Synchronization does not update existing lines.

**Frontend tasks.** Plan list, create-by-month, plan detail, candidate picker, manual line form, quantity override, remove on non-essential lines, and a draft action that calls essential synchronization and shows `insertedCount`.

**Database changes.** Flyway version creating `monthly_grocery_lists` and `monthly_grocery_list_items`, with `monthly_grocery_list_items.category_id` NOT NULL.

**API changes.** REST section 5.6, including `POST /api/v1/monthly-plans/{planId}/essential-sync`.

**Required tests.** Creating April copies only active essentials and leaves the optional item off the plan. Inactive essentials are omitted. A second April plan returns `MONTH_ALREADY_PLANNED`. Deleting an essential line returns `ESSENTIAL_LINE_REQUIRED`. Selecting the optional item creates one `TO_BUY` line. Selecting an essential item returns 422. A master rename does not change `item_name` on the existing line. After Rice is already on the draft, activating a new essential and calling essential-sync inserts one `MASTER_ESSENTIAL` / `NEEDS_REVIEW` line and leaves Rice's quantity, review, and snapshot unchanged. A second sync returns `insertedCount` 0. Sync on a finalized plan returns `PLAN_NOT_EDITABLE` and inserts nothing. A manual line without a category is rejected. Jasmine coverage for the create-plan, add-manual, and sync actions.

**Definition of done.** The April setup in the worked example exists as a draft through the UI, before review decisions other than the `TO_BUY` status created by selecting Biscuits. The user can still set Rice and Milk reviews only after phase 5; until then those lines remain `NEEDS_REVIEW`.

## Phase 5 — Essential Grocery Guardian

**Scope.** FR-E1–FR-E10, OD-4. Finalize's review gate is included so an unreviewed essential cannot be frozen. Price freeze is included because finalize must store estimates (FR-P8, FR-R4, FR-B7). Budget display is phase 6, but finalize already refuses unpriced `TO_BUY` lines.

**Backend tasks.** Guardian policy and review use case. Essential-review query returns the six counts and `finalizationBlocked`. Finalize use case in planning that requires `confirmed: true`, calls the policy and the pricing resolver, then freezes `TO_BUY` prices.

**Frontend tasks.** Essential review screen showing total essentials, reviewed, `NEEDS_REVIEW`, `TO_BUY`, `IN_STOCK`, and `NOT_REQUIRED`. Text "Review required" on `NEEDS_REVIEW` lines. Reason field for `NOT_REQUIRED`. Finalize stays disabled while `finalizationBlocked` is true. When it is enabled, a confirmation dialog precedes the request. The API error still lists item ids if finalize is rejected.

**Database changes.** None. Review and freeze use columns from phase 4.

**API changes.** REST section 5.7, including the review summary counts and `POST .../finalize` with `confirmed`.

**Required tests.** The policy rejects finalize when Milk is `NEEDS_REVIEW` and allows it after Milk is `IN_STOCK` and Rice is `TO_BUY` and `confirmed` is true. Finalize without `confirmed: true` returns `CONFIRMATION_REQUIRED` and leaves the plan a draft. A `NOT_REQUIRED` reason is stored and then cleared when the status becomes `TO_BUY`. After finalize, a review call returns `PLAN_NOT_EDITABLE`. A master price inserted after finalize does not change the frozen unit price on the line. The review summary counts match the lines. Jasmine test that the finalize control is disabled while the `NEEDS_REVIEW` count is greater than zero, and that unreviewed rows show the review-required text.

**Definition of done.** An essential left in `NEEDS_REVIEW` blocks finalize. After every essential on the plan has a review decision and every `TO_BUY` line resolves a history price, finalize sets `FINALIZED` and stores those prices on the lines. A later master price does not change the stored prices. Review calls then return `PLAN_NOT_EDITABLE`. The plan-line price override used for Biscuits in the worked example is phase 6; this phase freezes a history price instead.

## Phase 6 — Budget estimation

**Scope.** FR-B1–FR-B7, FR-R5, FR-R6, OD-6's `estimateRemaining`, OD-12, OD-16, OD-19.

**Backend tasks.** Estimation use cases: get estimate, set budget, put override, clear override. Domain rounding per NFR-M3.

**Frontend tasks.** Budget screen: subtotals, category totals, budget limit, remaining, overrun, unpriced count, and per-line override.

**Database changes.** None.

**API changes.** REST section 5.8.

**Required tests.** The worked example's draft estimate is 190.00, essential 160.00, optional/conditional 30.00, with Milk excluded. An unpriced `TO_BUY` line increments `unpricedToBuyCount` and is absent from the total. Override does not insert a price-history row. Clearing the override returns the line to `LATEST`. Category totals equal the monthly total. Jasmine test renders the three money figures from a fixture payload without recomputing them.

**Definition of done.** The budget screen matches the estimate endpoint for the worked example, including the biscuit plan override. Finalized plans do not accept a further override.

## Phase 7 — Shopping mode and purchase recording

**Scope.** FR-S1–FR-S11, OD-5, OD-10, and the actual-price half of FR-R2 and FR-R7.

**Backend tasks.** Checklist query, record-purchase use case, complete use case. Purchase-status derivation. Append `ACTUAL_PURCHASE` for master-backed lines inside the purchase transaction. Complete compares `acknowledgePendingCount` and does not change purchase status. No update, delete, or void use case.

**Frontend tasks.** Shopping checklist at 375 px and 1280 px. Record-purchase form that shows a confirmation of lines, quantities, and actual unit prices before submit, and no edit or delete after save. Complete-plan action that shows the pending count and sends it only after confirmation. Purchased, planned, and remaining quantities visible together.

**Database changes.** Flyway version creating `purchase_transactions` and `purchase_transaction_items`, then adding `item_price_history.purchase_transaction_item_id` as a nullable unique foreign key. No void table.

**API changes.** REST sections 5.9 and 5.10, plus `POST .../complete` with `acknowledgePendingCount`.

**Required tests.** Buying 1 kg of a 2 kg Rice line sets `PARTIALLY_PURCHASED`, leaves planned quantity 2, and leaves estimated unit price 80.00. A second 1 kg purchase sets `PURCHASED`. History contains both the original manual estimate and two actual rows. A draft plan rejects purchase recording. A completed plan rejects another purchase and still returns the checklist and the transactions. A manual line purchase does not insert price history. Complete with a mismatched `acknowledgePendingCount` returns `PENDING_CONFIRMATION_REQUIRED` and leaves status `FINALIZED` and purchase statuses unchanged. Complete with the matching count sets `COMPLETED` and leaves a still-pending line's purchase status unchanged. A later monthly summary still shows that pending status. Jasmine tests for the purchase confirmation step, the checklist remaining-quantity display, and the completion dialog's pending count.

**Definition of done.** The worked example's two rice purchases produce actual spend 173.00 and estimated spend 160.00 on the stored plan. The shopping screen is usable at 375 px width.

## Phase 8 — Dashboard and reports

**Scope.** FR-H1–FR-H6, FR-D1–FR-D6, OD-6's `actualRemaining`.

**Backend tasks.** Dashboard query port and adapter. Monthly summary and category expenditure queries. They read snapshots and stored totals. They do not reprice from current master prices.

**Frontend tasks.** Dashboard for a chosen month. Purchase history. Monthly trend. Category report. Empty state when the month has no plan.

**Database changes.** None.

**API changes.** REST section 5.11. Price-change listing already exists from phase 3; this phase adds the report screens that consume it.

**Required tests.** Dashboard for a draft April shows Milk under `unreviewedEssentials` and does not show a purchase. Dashboard for the worked example after finalize shows estimated 190.00, an empty `unreviewedEssentials` array, and, after both purchases, actual 173.00, with pending count consistent with Milk `IN_STOCK` and Biscuits not yet purchased, and at most five recent purchases. A month with no plan returns null totals. Category actuals use the snapshot category after the master category is renamed. Jasmine tests for the dashboard empty state and for rendering estimated versus actual from the payload.

**Definition of done.** Dashboard, monthly summary, and category report agree with the frozen estimate and the stored purchase totals for the worked example.

## Phase 9 — Testing, Docker, documentation, and deployment

**Scope.** NFR-O1, NFR-O2, NFR-O5, NFR-UX1, NFR-UX5, and a pass over the requirement ids already implemented. No new product behavior.

**Backend tasks.** Correlation id on unhandled errors. Confirm request logging omits bodies. Document `mysqldump` backup and restore in the README.

**Frontend tasks.** Pass the primary path at 1280 px and the shopping path at 375 px. Fix only defects found in that pass.

**Database changes.** None beyond migrations already shipped. Add `docker-compose.yml` for MySQL 8 with a local database and user. Do not put a production password in the file.

**API changes.** None.

**Required tests.** Full backend unit test run and Jasmine/Karma run. One manual or scripted pass of the worked example against MySQL started from Compose: master data, April plan, review, biscuit override, finalize, two partial rice purchases, complete, dashboard figures. Record the result in the README run section.

**Definition of done.** A new developer can start MySQL from Compose, start the API and Angular app, and complete the worked example. Backup and restore steps are written. The README still names the approved stack and the single-user assumption.

## Open decisions that can change a later phase

| ID | If you reject the working assumption |
| --- | --- |
| OD-1 | Phase 4 gains a stored skip status and a skip endpoint. |
| OD-2 | A later phase defines different `CONDITIONAL` behavior before any code treats it differently. |
| OD-3 | Phase 4 and the estimate filter change together if selection is not `TO_BUY`. |
| OD-4 | A new command, separate from review and from purchase, is specified before it is built. |
| OD-5 | Phase 7 would stop requiring the pending-count confirmation, or would start rejecting completion while items are pending. The current rule allows completion after that confirmation and keeps the statuses. |
| OD-6 | Dashboard and budget labels change together. |
| OD-7 | You approve INR or another single currency. Until then, no currency column, code, or symbol is added. |
| OD-8 | The unit check constraint and validation change before phase 2 is built. |
| OD-9 | Phase 2 deactivate rule changes. |
| OD-10 | A purchase void design is written and approved. No phase in this roadmap adds an update, delete, or void of purchases or prices. |
| OD-12, OD-19 | Phase 6 budget nullability and edit window change. |
| OD-13 | A reopen use case is specified before it is built. It is not in phases 1–9. |
| OD-14 | Manual lines move between subtotals only after the estimate formula is updated. |
| OD-15 | Phase 3 resolver tests change with the rule. |
| OD-16 | Phase 6 must not start writing history from an override until the price contract is revised. |
| OD-17, OD-18, OD-20 | No version or test-library change inside these phases unless OD-20 approves a toolchain before Phase 1. |
