# 1. Functional requirements

## 1.1 Product

Smart Grocery Planner is a personal monthly grocery planning and budget application. One person maintains a grocery master, prepares one purchase plan per calendar month, checks which essentials still need to be bought, estimates the cost, and records what they actually paid.

Version 1 is one user and one workspace. There is no account, household, or role.

## 1.2 What version 1 does

| Module | Outcome |
| --- | --- |
| Category and grocery master | Reusable categories and items, with a default quantity, a unit, and a classification. |
| Monthly grocery planning | One plan per calendar month, with essential items included automatically and other items added by choice. |
| Essential Grocery Guardian | Every essential line on that plan receives an explicit review before the plan can be finalized. |
| Price management | Append-only price history per item. |
| Budget estimation | Quantity times estimated unit price, compared with an optional monthly budget. |
| Shopping and purchases | A checklist of items to buy, then purchase transactions that keep actual prices apart from estimates. |
| History and reports | Past plans, estimated versus actual spend, category totals, and price changes. |
| Dashboard | The current month at a glance. |

## 1.3 Removed and deferred scope

The previous design was a shared household meal planner. That product is not version 1.

The following are deferred. They have no tables, endpoints, screens, or business rules in this release:

- Recipe management, recipe ingredients, and recipe steps.
- Weekly meal planning and meal slots.
- Recipe hints and recipe-based shopping lists.
- Dietary tags.
- Pantry inventory and expiry tracking.
- Households, invitations, membership, and admin or member roles.
- Multi-user registration, authentication, and authorization.

A later release may add meal planning. That work starts by revising these documents first.

Also out of scope for version 1, with no schema reserved for them:

- Barcode scanning, receipt import, and retailer catalogs.
- Unit conversion and ingredient synonyms.
- Multiple currencies and foreign exchange.
- Notifications.
- Native mobile applications. Shopping mode is a responsive Angular screen.

## 1.4 Actors and assumptions

| Actor | Description |
| --- | --- |
| User | The only person who uses the workspace. The API does not identify a caller. |

Assumptions:

- The interface is English.
- The user chooses the calendar month. Month identity is a year plus a month number, not a timestamp converted across time zones.
- Money uses one workspace currency, INR. Amounts are not converted. No currency column is stored. Display uses ₹.
- Quantities and money use decimal arithmetic. The scale and rounding rules are in the non-functional requirements.
- A working unit catalog is OD-8: `pcs`, `kg`, `g`, `l`, `ml`, `pack`. The application does not convert between units.
- Deactivate means the master row stays and is excluded from new plans. Version 1 has no hard delete of categories, items, plans, prices, or purchases.
- "Latest applicable price" is defined in section 1.9 and OD-15.

## 1.5 Module 1 — Category and grocery master

| ID | Requirement |
| --- | --- |
| FR-C1 | The user can create, update, view, and search categories by name. |
| FR-C2 | The user can deactivate a category and activate it again. |
| FR-C3 | A deactivated category is hidden from pickers. Existing plan snapshots keep the category name they stored. |
| FR-G1 | The user can create, update, view, and search grocery items. |
| FR-G2 | Each item belongs to one category and stores a default purchase quantity, a unit, and a classification of `ESSENTIAL`, `OPTIONAL`, or `CONDITIONAL`. |
| FR-G3 | The user can deactivate an item and activate it again. |
| FR-G4 | Inactive items are excluded from new monthly plans and from candidate lists. Lines already copied onto a plan stay on that plan. |
| FR-G5 | Search can filter items by text, category, classification, and active state. Active items are the default. |

OD-2: `OPTIONAL` and `CONDITIONAL` are both candidate classifications. Version 1 gives them the same planning behavior. The label is stored and shown. A later rule may treat `CONDITIONAL` differently.

OD-9: Deactivating a category that still has active items is rejected. The user deactivates or moves those items first. Inactive items do not block category deactivation.

Changing an item's default quantity, unit, classification, name, or category does not rewrite existing monthly plan lines.

## 1.6 Module 2 — Monthly grocery planning

| ID | Requirement |
| --- | --- |
| FR-P1 | The user can create one grocery plan for a calendar month. A second plan for the same year and month is rejected. |
| FR-P2 | Creation copies every active `ESSENTIAL` item onto the plan. Each copied line stores a snapshot of the item name, category name, classification, unit, and default quantity as the planned quantity. |
| FR-P3 | Copied essential lines start at review status `NEEDS_REVIEW` and purchase status `NOT_PURCHASED`. |
| FR-P4 | Active `OPTIONAL` and `CONDITIONAL` items are candidates. They are not copied until the user selects one. |
| FR-P5 | The user can select a candidate, remove a selected candidate, and add a manual line for something that is not in the master. |
| FR-P6 | The user can override the planned quantity on a line while the plan is `DRAFT`. |
| FR-P7 | An essential line copied from the master cannot be removed. |
| FR-P8 | A plan keeps its snapshot values. Later edits to the master, and later prices, do not change a finalized or completed plan. |
| FR-P9 | Plan status is `DRAFT`, then `FINALIZED`, then `COMPLETED`. Review and the finalize gate are in section 1.7. Frozen prices are in section 1.9. Completion is in section 1.11. |
| FR-P10 | On a draft, the user can synchronize essential items. The operation inserts active `ESSENTIAL` master items that are not already lines on that plan. New lines have origin `MASTER_ESSENTIAL`, review status `NEEDS_REVIEW`, and purchase status `NOT_PURCHASED`. Existing lines keep their review decisions, quantities, prices, and snapshots. `FINALIZED` and `COMPLETED` plans are rejected. Running it again inserts nothing. |

A manual line stores the name, category, unit, and quantity the user enters. It is not written into the grocery master. Its origin is `MANUAL`. Its classification snapshot is `OPTIONAL` so it stays outside the essential-review set (OD-14).

OD-1: Skipping a candidate does not create a row. The item simply stays off the plan. A persisted skip status is not part of version 1.

OD-3: Selecting a candidate creates a line with review status `TO_BUY`. That is the recorded "selected for purchase" decision. There is no second selected flag.

A newly essential master item is not copied by itself and cannot be added through candidate selection. The user runs the draft synchronize action (FR-P10). After that insert, finalization treats the new line like any other `MASTER_ESSENTIAL` line. An active essential that is not yet synchronized is not on the plan, so it does not block finalization until the user synchronizes it.

OD-13: A finalized plan cannot return to `DRAFT` in version 1.

An empty essential set still creates a plan. The user may add only candidates or manual lines.

## 1.7 Module 3 — Essential Grocery Guardian

Review status is one of `NEEDS_REVIEW`, `TO_BUY`, `IN_STOCK`, `NOT_REQUIRED`.

Purchase status is one of `NOT_PURCHASED`, `PARTIALLY_PURCHASED`, `PURCHASED`.

The two fields are stored and updated independently. A review action never writes a purchase. A purchase action never writes a review status.

| ID | Requirement |
| --- | --- |
| FR-E1 | Every line with origin `MASTER_ESSENTIAL` must be given a review status other than `NEEDS_REVIEW` before finalization. |
| FR-E2 | Unreviewed essential lines are returned with a review-required flag and shown highlighted on the plan and the dashboard. |
| FR-E3 | Finalization is rejected while any essential line is `NEEDS_REVIEW`. |
| FR-E4 | Only lines with review status `TO_BUY` contribute to the purchase estimate and appear on the shopping checklist. |
| FR-E5 | `IN_STOCK` and `NOT_REQUIRED` contribute nothing to the estimate and do not appear on the shopping checklist. |
| FR-E6 | A `TO_BUY` line stays pending until its purchase status is `PURCHASED`. Pending means `NOT_PURCHASED` or `PARTIALLY_PURCHASED`. |
| FR-E7 | The user may store an optional reason when setting `NOT_REQUIRED`. The reason is cleared when the status changes away from `NOT_REQUIRED`. |
| FR-E8 | The essential review screen shows the total essential count, the reviewed count, and separate counts for `NEEDS_REVIEW`, `TO_BUY`, `IN_STOCK`, and `NOT_REQUIRED`. Reviewed count plus `NEEDS_REVIEW` count equals the total. The three decision counts sum to the reviewed count. |
| FR-E9 | Each `NEEDS_REVIEW` line shows a review-required indication in text, as required by NFR-UX2. |
| FR-E10 | The finalize action stays disabled while the `NEEDS_REVIEW` count is greater than zero. The server still rejects finalize in that case. When finalize is allowed, the screen asks the user to confirm before it submits. |

The review action is allowed only while the plan is `DRAFT`.

OD-4: The phrase "explicitly accounted for" is not a separate action in version 1. There is no way to close a `TO_BUY` line without a purchase that covers the planned quantity, other than changing the review status while the plan is still `DRAFT`.

## 1.8 Module 4 — Price management

A price record is the grocery item, a unit, a unit price, an effective date, a source, and optional notes.

Sources are `ACTUAL_PURCHASE` and `MANUAL_ESTIMATE`.

| ID | Requirement |
| --- | --- |
| FR-R1 | The user can record a manual estimate for an item. Each record is a new history row. |
| FR-R2 | Recording a purchase also appends an `ACTUAL_PURCHASE` history row. That write is specified in module 6. |
| FR-R3 | History rows are never updated or deleted. A new price does not overwrite an old one. |
| FR-R4 | The default estimate for a draft line uses the latest applicable price for that item and the line's unit (section 1.9). |
| FR-R5 | The user can override the estimated unit price on a draft line. The override is stored on that line only. |
| FR-R6 | A plan-level override does not insert a history row (OD-16). |
| FR-R7 | Actual unit prices live on purchase lines and on `ACTUAL_PURCHASE` history. They do not replace the plan line's estimated unit price. |

## 1.9 Applicable price and frozen estimates

For a draft line whose price source is `LATEST`:

- Consider history rows for that grocery item whose unit equals the line unit and whose effective date is on or before the as-of date.
- The applicable row is the one with the greatest effective date. If two share that date, the greater id wins.
- The as-of date for a draft estimate is the UTC calendar date of the estimate request (OD-15).
- If no row applies, the line is unpriced.

A `PLAN_OVERRIDE` on a draft line uses the price stored on the line and ignores later history.

When the plan is finalized, every `TO_BUY` line copies its resolved unit price onto the line and the price source becomes `FROZEN`. Completed and finalized plans compute estimates from those frozen line values. They do not read current master prices.

Manual lines have no master item, so they have no history lookup. The user must enter a plan price before that line can be finalized as `TO_BUY`.

## 1.10 Module 5 — Budget estimation

Item estimated total = planned quantity × estimated unit price.

The product is rounded half-up to 2 decimal places. The monthly estimated total is the sum of those rounded line totals. Category totals use the same rounded lines, so they add up to the monthly total.

| ID | Requirement |
| --- | --- |
| FR-B1 | The estimate includes only `TO_BUY` lines with a resolved unit price. |
| FR-B2 | The essential subtotal is the sum of those lines whose classification snapshot is `ESSENTIAL`. |
| FR-B3 | The optional/conditional subtotal is the sum of the remaining included lines (`OPTIONAL`, `CONDITIONAL`, and manual lines). |
| FR-B4 | Estimated total = essential subtotal + optional/conditional subtotal. |
| FR-B5 | The response includes category totals from the snapshot category name. |
| FR-B6 | The plan may store a monthly budget limit (OD-12). When it is absent, remaining budget and overrun are absent. When it is present, estimate remaining = budget limit − estimated total, and overrun = the positive excess of the estimated total over the budget, or zero. |
| FR-B7 | Unpriced `TO_BUY` lines are counted and excluded from the sums. Finalization is rejected while that count is greater than zero. |

OD-6: The estimation screen's remaining budget is estimate remaining (budget minus estimated total). The dashboard's remaining budget is actual remaining (budget minus actual spend). The API returns both fields with those names. It does not collapse them into one unlabeled figure.

OD-12: The budget limit is optional.

OD-19: The budget limit can be changed while the plan is `DRAFT` or `FINALIZED`. It is frozen when the plan is `COMPLETED`.

## 1.11 Module 6 — Shopping mode and purchases

| ID | Requirement |
| --- | --- |
| FR-S1 | The shopping checklist lists `TO_BUY` lines for a `FINALIZED` plan and is laid out for a phone-width screen. |
| FR-S2 | The user records a purchase transaction against a finalized plan: a purchase date, optional notes, and one or more lines. |
| FR-S3 | Each purchase line states the plan line, the quantity bought now, and the actual unit price. The unit is the plan line's unit. |
| FR-S4 | The line actual total is quantity × actual unit price, rounded half-up to 2 decimal places. The transaction total is the sum of its line totals and is stored on the transaction. |
| FR-S5 | Several transactions may buy the same plan line. Purchased quantity is the sum of those purchase lines. |
| FR-S6 | Purchase status is `NOT_PURCHASED` when the sum is 0, `PARTIALLY_PURCHASED` when the sum is greater than 0 and less than the planned quantity, and `PURCHASED` when the sum is greater than or equal to the planned quantity. |
| FR-S7 | A partial purchase does not set `PURCHASED` and does not change the planned quantity. The checklist shows the remaining quantity (planned minus purchased, or zero when the sum already meets the plan). |
| FR-S8 | The planned quantity and the estimated unit price on the plan line stay as they were at finalization. |
| FR-S9 | Each purchase line appends an `ACTUAL_PURCHASE` price history row for master-backed items, effective on the purchase date. Manual lines have no master item, so they do not append history. |
| FR-S10 | The user can complete a finalized plan. The screen shows how many `TO_BUY` lines are still `NOT_PURCHASED` or `PARTIALLY_PURCHASED` and submits only after the user confirms that count. Completion does not change those purchase statuses. A completed plan remains readable, including those pending statuses. Further purchases are rejected. |
| FR-S11 | Before a purchase is submitted, the screen shows the lines, quantities, and actual unit prices and waits for the user to confirm. Version 1 has no edit, delete, or void of a recorded transaction, and it does not correct a mistaken purchase. Purchase correction is a deferred enhancement and has no endpoint. |

Shopping and new purchases are rejected unless the plan is `FINALIZED`.

OD-5: Completing a plan is allowed while some `TO_BUY` lines are still `NOT_PURCHASED` or `PARTIALLY_PURCHASED`, after the user confirms that pending count (FR-S10). Reports keep those statuses. Completion never sets a line to `PURCHASED`.

OD-10: Recorded purchases and price-history rows stay append-only in version 1. Purchase void or correction is deferred and is not a version 1 endpoint.

Buying more than the planned quantity is allowed. The status becomes `PURCHASED`. The actual total uses the bought quantity. The estimate continues to use the planned quantity.

## 1.12 Module 7 — Purchase history and reports

| ID | Requirement |
| --- | --- |
| FR-H1 | The user can list purchase transactions for a month, including line quantities and actual unit prices. |
| FR-H2 | A monthly summary shows the estimated total and the actual total. The estimated total comes from frozen line prices when the plan is finalized or completed. |
| FR-H3 | A trend lists estimated and actual totals for each month that has a plan. |
| FR-H4 | A category report shows estimated and actual totals grouped by the snapshot category name. |
| FR-H5 | The user can list price history for an item. |
| FR-H6 | Price changes compare each history row with the previous row for the same item and unit and label the difference `INCREASE`, `DECREASE`, or `UNCHANGED`. |

Actual category totals sum stored purchase line totals. They do not reprice history.

## 1.13 Module 8 — Dashboard

The dashboard is requested for a calendar month. The default month in the client is the current local calendar month.

| ID | Requirement |
| --- | --- |
| FR-D1 | Show the month's estimated expenditure. |
| FR-D2 | Show actual expenditure from purchase transactions for that plan. |
| FR-D3 | Show actual remaining budget when a budget limit exists (OD-6). |
| FR-D4 | Show the count and the names of essential lines still in `NEEDS_REVIEW`. |
| FR-D5 | Show the count of `TO_BUY` lines that are not `PURCHASED`. |
| FR-D6 | Show the most recent purchase transactions for that month, up to five. |

When the month has no plan, the dashboard states that no plan exists and the totals are absent.

## 1.14 Screens

| Screen | Requirements |
| --- | --- |
| Dashboard | FR-D* |
| Categories | FR-C* |
| Grocery master | FR-G* |
| Monthly plan | FR-P* |
| Essential review | FR-E* |
| Price history, opened from a grocery item | FR-R1, FR-R3, FR-H5, FR-H6 |
| Budget | FR-B*, FR-R5 |
| Shopping checklist | FR-S1, FR-S6, FR-S7 |
| Record purchase | FR-S2–FR-S9, FR-S11 |
| Purchase history and reports | FR-H*, FR-S10 |

## 1.15 Worked example

Master data:

| Item | Class | Default | Unit | Active | Latest price |
| --- | --- | --- | --- | --- | --- |
| Rice | ESSENTIAL | 2 | kg | yes | 80.00 per kg, manual estimate |
| Milk | ESSENTIAL | 1 | l | yes | 60.00 per l |
| Biscuits | OPTIONAL | 1 | pack | yes | none |
| Soap | ESSENTIAL | 1 | pcs | no | 40.00 |

Creating April 2026 copies Rice and Milk only. Both are `NEEDS_REVIEW`. Soap is inactive. Biscuits is a candidate.

The user sets Rice to `TO_BUY` and Milk to `IN_STOCK`, selects Biscuits (line created as `TO_BUY`), and overrides the biscuit price to 30.00 on the plan line.

Draft estimate:

| Line | Review | Calculation | Included |
| --- | --- | --- | --- |
| Rice | TO_BUY | 2 × 80.00 = 160.00 | yes, essential |
| Milk | IN_STOCK | — | no |
| Biscuits | TO_BUY | 1 × 30.00 = 30.00 | yes, optional |

Estimated total 190.00. Essential subtotal 160.00. Optional/conditional subtotal 30.00. Finalization is rejected if Milk is still `NEEDS_REVIEW`. After both essentials are reviewed and every `TO_BUY` line has a price, finalization freezes 80.00 and 30.00.

A later master price of 90.00 per kg for Rice does not change April's frozen 160.00.

The user buys 1 kg of rice at 85.00. Rice becomes `PARTIALLY_PURCHASED`. Planned quantity stays 2. Estimated unit price stays 80.00. Actual spend is 85.00. History gains an `ACTUAL_PURCHASE` row and the old 80.00 row remains. A second purchase of 1 kg at 88.00 sets Rice to `PURCHASED`. Actual spend is 173.00. The estimate remains 160.00.

Completing April, after the user confirms the count of `TO_BUY` lines that are still not `PURCHASED`, leaves the plan, the frozen estimate, the unchanged purchase statuses, and both transactions available to history and reports.

This example is the acceptance scenario for phases 4 through 8.

## 1.16 Open decisions

Working assumptions above are how the documents stay consistent until you choose otherwise. They are not extra product features.

| ID | Topic | Working assumption |
| --- | --- | --- |
| OD-1 | Skipping a candidate | No row is stored. |
| OD-2 | `CONDITIONAL` versus `OPTIONAL` | Same candidate behavior. The label is displayed. |
| OD-3 | Selecting a candidate | Creates a `TO_BUY` line. No second selected flag. |
| OD-4 | "Explicitly accounted for" without a purchase | No such action in version 1. |
| OD-5 | Complete a plan with items still pending | Allowed after the user confirms the pending count. Statuses stay on the plan and in reports. |
| OD-6 | Remaining budget | `estimateRemaining` on the budget screen. `actualRemaining` on the dashboard. |
| OD-7 | Workspace currency | Approved: INR. No currency column and no conversion. |
| OD-8 | Units | `pcs`, `kg`, `g`, `l`, `ml`, `pack`. No conversion. |
| OD-9 | Deactivate a category with active items | Rejected. |
| OD-10 | Purchase correction | Deferred. Version 1 does not edit, delete, or void a purchase. |
| OD-12 | Budget limit | Optional. |
| OD-13 | Reopen a finalized plan | Not in version 1. |
| OD-14 | Manual line classification | Snapshot classification `OPTIONAL`, origin `MANUAL`. Included in the optional/conditional subtotal. |
| OD-15 | Applicable price | Greatest `effective_date` on or before the as-of date, then greatest id, same item and unit. Draft as-of date is the UTC date of the request. |
| OD-16 | Plan price override | Updates the plan line only. Does not write price history. |
| OD-19 | When the budget limit can change | `DRAFT` and `FINALIZED`. Frozen at `COMPLETED`. |

FR-P10 replaces the earlier open point about newly essential items. Those items are added only by synchronize, not by candidate selection.

OD-17 and OD-20 are decided: Phase 1 uses Spring Boot 4.2.0, Angular 22.3.x, and Node.js 26 LTS. OD-18 remains: Testcontainers is not used.
