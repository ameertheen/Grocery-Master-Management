# 4. Database design

MySQL 8.0, InnoDB, `utf8mb4`, collation `utf8mb4_unicode_ci`. Primary keys are `BIGINT UNSIGNED` identity columns. Timestamps are `DATETIME(6)` written by the application in UTC. Calendar dates are `DATE`.

Quantities are `DECIMAL(10,3)`. Unit prices are `DECIMAL(12,4)`. Money totals and the budget limit are `DECIMAL(12,2)`. These columns are never floating-point types.

Version 1 has no user, household, recipe, meal, or pantry table.

## 4.1 Tables

```mermaid
erDiagram
  grocery_categories ||--o{ grocery_items : classifies
  grocery_items ||--o{ item_price_history : prices
  grocery_items ||--o{ monthly_grocery_list_items : snapshotted
  grocery_categories ||--o{ monthly_grocery_list_items : snapshotted
  monthly_grocery_lists ||--o{ monthly_grocery_list_items : contains
  monthly_grocery_lists ||--o{ purchase_transactions : records
  purchase_transactions ||--o{ purchase_transaction_items : contains
  monthly_grocery_list_items ||--o{ purchase_transaction_items : purchased_by
  purchase_transaction_items ||--o| item_price_history : records_actual
```

No extra table is required. The budget limit is a column on the monthly list. Snapshots are columns on the list item. The link from an actual price row back to the purchase line is a nullable column on `item_price_history`.

## 4.2 Enumerations

Stored as strings with check constraints. Spellings match the API.

| Column | Values |
| --- | --- |
| `grocery_items.classification` | `ESSENTIAL`, `OPTIONAL`, `CONDITIONAL` |
| `monthly_grocery_list_items.classification` | same three values |
| `monthly_grocery_list_items.origin` | `MASTER_ESSENTIAL`, `SELECTED`, `MANUAL` |
| `monthly_grocery_list_items.review_status` | `NEEDS_REVIEW`, `TO_BUY`, `IN_STOCK`, `NOT_REQUIRED` |
| `monthly_grocery_list_items.purchase_status` | `NOT_PURCHASED`, `PARTIALLY_PURCHASED`, `PURCHASED` |
| `monthly_grocery_list_items.estimate_price_source` | `LATEST`, `PLAN_OVERRIDE`, `FROZEN` |
| `monthly_grocery_lists.status` | `DRAFT`, `FINALIZED`, `COMPLETED` |
| `item_price_history.source` | `ACTUAL_PURCHASE`, `MANUAL_ESTIMATE` |
| units on items, lines, prices, and purchase lines | `pcs`, `kg`, `g`, `l`, `ml`, `pack` (OD-8) |

`MANUAL` lines store classification `OPTIONAL` (OD-14). Origin distinguishes them from selected master items.

## 4.3 grocery_categories

| Column | Type | Notes |
| --- | --- | --- |
| id | BIGINT UNSIGNED PK | |
| name | VARCHAR(80) NOT NULL | Display text |
| name_key | VARCHAR(80) NOT NULL | Trimmed, case-folded, unique |
| active | TINYINT(1) NOT NULL | Default 1 |
| created_at | DATETIME(6) NOT NULL | |
| updated_at | DATETIME(6) NOT NULL | |

`name_key` is produced by the domain normalizer: trim, collapse internal whitespace, `toLowerCase(Locale.ROOT)`.

## 4.4 grocery_items

| Column | Type | Notes |
| --- | --- | --- |
| id | BIGINT UNSIGNED PK | |
| category_id | FK grocery_categories NOT NULL | ON DELETE RESTRICT |
| name | VARCHAR(120) NOT NULL | |
| name_key | VARCHAR(120) NOT NULL | Same normalizer as categories |
| classification | VARCHAR(16) NOT NULL | |
| default_quantity | DECIMAL(10,3) NOT NULL | Check `> 0` |
| unit | VARCHAR(8) NOT NULL | |
| active | TINYINT(1) NOT NULL | Default 1 |
| created_at | DATETIME(6) NOT NULL | |
| updated_at | DATETIME(6) NOT NULL | |

Unique `(category_id, name_key)`. The same display name may exist in two categories.

Indexes: `(active, classification)`, `(name_key)`, `(category_id)`.

Deactivation is an update of `active`. Rows are not deleted, because plan lines and prices reference them.

## 4.5 item_price_history

Append-only. The table has `created_at` and no `updated_at`.

| Column | Type | Notes |
| --- | --- | --- |
| id | BIGINT UNSIGNED PK | Tie-break for OD-15 |
| grocery_item_id | FK grocery_items NOT NULL | ON DELETE RESTRICT |
| unit | VARCHAR(8) NOT NULL | |
| unit_price | DECIMAL(12,4) NOT NULL | Check `>= 0` |
| effective_date | DATE NOT NULL | |
| source | VARCHAR(32) NOT NULL | |
| notes | VARCHAR(255) NULL | |
| purchase_transaction_item_id | FK purchase_transaction_items NULL | Unique. Null for manual estimates. ON DELETE RESTRICT |
| created_at | DATETIME(6) NOT NULL | |

Index `(grocery_item_id, unit, effective_date, id)` supports the applicable-price lookup.

`purchase_transaction_item_id` is part of the end-state schema. The incremental migrations in the roadmap create price history in the pricing phase without this column, then add the nullable unique foreign key in the purchase phase, after `purchase_transaction_items` exists.

There is no unique constraint on `(grocery_item_id, unit, effective_date)`. Two purchases on the same day are two rows. OD-15 orders by `effective_date`, then `id`.

## 4.6 monthly_grocery_lists

| Column | Type | Notes |
| --- | --- | --- |
| id | BIGINT UNSIGNED PK | |
| plan_year | SMALLINT NOT NULL | Check `plan_year >= 2000` |
| plan_month | TINYINT NOT NULL | Check `1` through `12` |
| status | VARCHAR(16) NOT NULL | |
| budget_limit | DECIMAL(12,2) NULL | Check `>= 0` when present. Null means no budget (OD-12). |
| finalized_at | DATETIME(6) NULL | Set on finalize |
| completed_at | DATETIME(6) NULL | Set on complete |
| created_at | DATETIME(6) NOT NULL | |
| updated_at | DATETIME(6) NOT NULL | |

Unique `(plan_year, plan_month)` enforces one plan per calendar month for this workspace.

## 4.7 monthly_grocery_list_items

This row is the snapshot. Reports read these columns for names, categories, planned quantities, and estimated prices.

| Column | Type | Notes |
| --- | --- | --- |
| id | BIGINT UNSIGNED PK | |
| monthly_grocery_list_id | FK monthly_grocery_lists NOT NULL | ON DELETE RESTRICT |
| grocery_item_id | FK grocery_items NULL | Null when origin is `MANUAL`. ON DELETE RESTRICT |
| origin | VARCHAR(20) NOT NULL | |
| item_name | VARCHAR(120) NOT NULL | Snapshot |
| category_id | FK grocery_categories NOT NULL | ON DELETE RESTRICT. Set for both master-backed and manual lines. `category_name` remains the historical snapshot |
| category_name | VARCHAR(80) NOT NULL | Snapshot |
| classification | VARCHAR(16) NOT NULL | Snapshot |
| unit | VARCHAR(8) NOT NULL | Snapshot |
| planned_quantity | DECIMAL(10,3) NOT NULL | Check `> 0` |
| review_status | VARCHAR(16) NOT NULL | |
| not_required_reason | VARCHAR(255) NULL | Meaningful when review is `NOT_REQUIRED` |
| estimate_price_source | VARCHAR(16) NOT NULL | `LATEST`, `PLAN_OVERRIDE`, or `FROZEN` |
| estimated_unit_price | DECIMAL(12,4) NULL | Required when source is `PLAN_OVERRIDE` or `FROZEN` |
| purchase_status | VARCHAR(24) NOT NULL | Default `NOT_PURCHASED` |
| created_at | DATETIME(6) NOT NULL | |
| updated_at | DATETIME(6) NOT NULL | |

Unique `(monthly_grocery_list_id, grocery_item_id)`. MySQL allows multiple null `grocery_item_id` values, so several manual lines can exist on one plan.

Index `(monthly_grocery_list_id, review_status)` for the guardian query and the checklist.

Rules enforced by the use case, with the status column as the durable split between review and purchase:

- Origin `MASTER_ESSENTIAL` lines are inserted at plan creation, and again by essential synchronization for active essentials not already on that draft. Each new line has `review_status = NEEDS_REVIEW`, `estimate_price_source = LATEST`, and `estimated_unit_price` null. Synchronization does not update rows already stored.
- Every line, including `MANUAL`, stores a non-null `category_id` taken from the chosen category at insert time, plus `category_name` copied at the same time. Later category renames do not change `category_name`.
- Origin `SELECTED` lines are inserted with `review_status = TO_BUY` (OD-3).
- Origin `MANUAL` lines are inserted with classification `OPTIONAL` and `review_status = TO_BUY`.
- While the plan is `DRAFT` and source is `LATEST`, `estimated_unit_price` stays null. The estimate reads price history. Finalize writes the resolved price and sets source to `FROZEN` for each `TO_BUY` line.
- `PLAN_OVERRIDE` stores the user's price in `estimated_unit_price` and does not insert into `item_price_history` (OD-16).
- After `FINALIZED`, application updates to a line are limited to `purchase_status`. Estimated price, planned quantity, review status, name, and category snapshot are not updated.
- After `COMPLETED`, `purchase_status` is not updated either.

`not_required_reason` is set only for `NOT_REQUIRED` and is otherwise null. The reason is optional (FR-E7).

## 4.8 purchase_transactions

Append-only in version 1 (OD-10). `created_at` is stored. `updated_at` is omitted because the application does not edit the row.

| Column | Type | Notes |
| --- | --- | --- |
| id | BIGINT UNSIGNED PK | |
| monthly_grocery_list_id | FK monthly_grocery_lists NOT NULL | ON DELETE RESTRICT |
| purchased_on | DATE NOT NULL | |
| notes | VARCHAR(255) NULL | |
| total_amount | DECIMAL(12,2) NOT NULL | Sum of child line totals at insert. Check `>= 0` |
| created_at | DATETIME(6) NOT NULL | |

Index `(monthly_grocery_list_id, purchased_on, id)`.

## 4.9 purchase_transaction_items

| Column | Type | Notes |
| --- | --- | --- |
| id | BIGINT UNSIGNED PK | |
| purchase_transaction_id | FK purchase_transactions NOT NULL | ON DELETE RESTRICT |
| monthly_grocery_list_item_id | FK monthly_grocery_list_items NOT NULL | ON DELETE RESTRICT |
| quantity | DECIMAL(10,3) NOT NULL | Check `> 0`. This is the quantity bought in this transaction, not the planned quantity |
| unit | VARCHAR(8) NOT NULL | Must equal the plan line unit. No conversion |
| unit_price | DECIMAL(12,4) NOT NULL | Actual price. Check `>= 0` |
| line_total | DECIMAL(12,2) NOT NULL | Rounded at insert. Check `>= 0` |
| created_at | DATETIME(6) NOT NULL | |

Unique `(purchase_transaction_id, monthly_grocery_list_item_id)`. A second trip to the store is a new transaction, so partial purchases are many rows across transactions, not an overwrite of one row.

## 4.10 How partial purchase is represented

Purchased quantity is `SUM(purchase_transaction_items.quantity)` for the plan line. It is not a second editable quantity column.

The use case sets `purchase_status` in the same transaction as the insert:

| Sum compared with `planned_quantity` | `purchase_status` |
| --- | --- |
| 0 | `NOT_PURCHASED` |
| greater than 0 and less than planned | `PARTIALLY_PURCHASED` |
| greater than or equal to planned | `PURCHASED` |

A sum of 1 against a planned quantity of 2 does not set `PURCHASED`. `planned_quantity` and `estimated_unit_price` are unchanged. Remaining quantity for the checklist is `MAX(planned_quantity - sum, 0)`.

## 4.11 How a plan is finalized and completed

Finalize, in one transaction:

1. Lock the `monthly_grocery_lists` row.
2. Reject unless status is `DRAFT`.
3. Reject if any line with origin `MASTER_ESSENTIAL` has `review_status = NEEDS_REVIEW`.
4. Resolve a unit price for every `TO_BUY` line. Reject if any `TO_BUY` line has none.
5. Set those lines to `estimate_price_source = FROZEN` and write `estimated_unit_price`.
6. Set status `FINALIZED` and `finalized_at`.

Complete, in one transaction:

1. Lock the plan row.
2. Reject unless status is `FINALIZED`.
3. Set status `COMPLETED` and `completed_at`. Do not update any `monthly_grocery_list_items.purchase_status`.

The application completes the plan only when the request's `acknowledgePendingCount` equals the number of `TO_BUY` lines whose `purchase_status` is not `PURCHASED` (OD-5, FR-S10). A mismatch changes nothing. Completion does not require every such line to be `PURCHASED`. It does not delete or reprice lines. The row remains for reporting (FR-S10, FR-H2), and reports continue to read the unchanged purchase statuses.

## 4.12 How purchases preserve estimates

The purchase transaction inserts child rows and may insert `item_price_history` with `source = ACTUAL_PURCHASE`, `effective_date = purchased_on`, and `purchase_transaction_item_id` set. It updates `purchase_status` only. It does not update `estimated_unit_price`, `planned_quantity`, `review_status`, or master default prices.

A later estimate for a finalized plan multiplies `planned_quantity` by the frozen `estimated_unit_price`. Actual spend is `SUM(line_total)` on the purchase items. Those expressions use different columns.

## 4.13 Snapshot and master drift

Plan creation inserts one line per grocery item where `active = 1` and `classification = ESSENTIAL`. Items deactivated later stay on the plan. Items activated or reclassified as essential later are not inserted until essential synchronization runs on a `DRAFT` (FR-P10). That statement inserts a `MASTER_ESSENTIAL` line only when `grocery_item_id` is not already present. It does not change existing review status, planned quantity, estimate fields, purchase status, names, or category snapshots. It updates no rows when the plan is `FINALIZED` or `COMPLETED`. Repeating it after the missing essentials are present inserts zero rows.

`item_name` and `category_name` are copied at insert. Renaming the master does not update them.

## 4.14 Referential actions

Operational tables use `ON DELETE RESTRICT`. Version 1 does not delete categories, items, plans, lines, prices, or purchases. Restrict is the backstop if a statement is issued outside the application.

Deactivate is an `active` flag update and does not require cascade.

## 4.15 Seed data

No categories, items, or demo plans are seeded. The user creates the master.
