# 5. REST API design

Base path: `/api/v1`. JSON, camelCase. Dates are `YYYY-MM-DD`. Timestamps are ISO-8601 UTC. Quantities and money are JSON numbers and are parsed as `BigDecimal`.

Version 1 has no authentication header and no user path segment. There are no recipe, meal-plan, household, invitation, or account endpoints.

A single resource is `{ "data": { } }`. A page is `{ "data": [], "meta": { "page": 0, "size": 20, "totalElements": 0, "totalPages": 0 } }`. Plan lines, checklists, estimates, and dashboard payloads are a single `data` object and are not paginated, subject to the 500-line guard.

Unknown request properties are rejected.

## 5.1 Errors

```json
{
  "error": {
    "code": "VALIDATION_FAILED",
    "message": "Request validation failed.",
    "correlationId": "8f1c0b5e-2d4a-4e0a-9c1a-6b7d8e9f0a1b",
    "fields": [
      { "field": "defaultQuantity", "message": "must be greater than 0" }
    ]
  }
}
```

`fields` is present only for `VALIDATION_FAILED`.

| HTTP | Code | When |
| --- | --- | --- |
| 400 | `VALIDATION_FAILED` | Bean validation or malformed JSON |
| 404 | `NOT_FOUND` | Id does not exist |
| 409 | `MONTH_ALREADY_PLANNED` | A plan for that year and month exists |
| 409 | `PLAN_NOT_EDITABLE` | The plan status does not allow this command |
| 409 | `CATEGORY_IN_USE` | Deactivate rejected because active items remain (OD-9) |
| 409 | `DUPLICATE_NAME` | Category `name_key`, or item `name_key` in that category, already exists |
| 409 | `ITEM_ALREADY_ON_PLAN` | The master item is already a line on the plan |
| 422 | `RULE_VIOLATION` | Domain rule that is not one of the more specific codes |
| 422 | `ESSENTIALS_NOT_REVIEWED` | Finalize while any `MASTER_ESSENTIAL` line is `NEEDS_REVIEW`. `error.itemIds` lists them |
| 422 | `UNPRICED_TO_BUY_ITEMS` | Finalize while a `TO_BUY` line has no resolvable price. `error.itemIds` lists them |
| 422 | `ESSENTIAL_LINE_REQUIRED` | Delete or omit requested for a `MASTER_ESSENTIAL` line |
| 422 | `PLAN_LINE_LIMIT` | The plan would exceed 500 lines |
| 422 | `CONFIRMATION_REQUIRED` | Finalize was called without `confirmed: true` |
| 422 | `PENDING_CONFIRMATION_REQUIRED` | Complete was called without `acknowledgePendingCount` equal to the current pending count. `error.pendingCount` is that count |
| 500 | `INTERNAL_ERROR` | Unhandled failure. `correlationId` matches the log |

Every command below can also return 400, 404 when a path id is unknown, and 500. Those three are not repeated on each endpoint. 409 and 422 are repeated where they are specific to the action.

## 5.2 Shared shapes

Grocery item:

```json
{
  "id": 1,
  "categoryId": 3,
  "categoryName": "Grains",
  "name": "Rice",
  "classification": "ESSENTIAL",
  "defaultQuantity": 2,
  "unit": "kg",
  "active": true,
  "createdAt": "2026-04-01T09:00:00Z",
  "updatedAt": "2026-04-01T09:00:00Z"
}
```

Plan line:

```json
{
  "id": 11,
  "groceryItemId": 1,
  "origin": "MASTER_ESSENTIAL",
  "itemName": "Rice",
  "categoryId": 3,
  "categoryName": "Grains",
  "classification": "ESSENTIAL",
  "unit": "kg",
  "plannedQuantity": 2,
  "reviewStatus": "NEEDS_REVIEW",
  "reviewRequired": true,
  "notRequiredReason": null,
  "estimatePriceSource": "LATEST",
  "estimatedUnitPrice": null,
  "resolvedUnitPrice": 80.0,
  "purchaseStatus": "NOT_PURCHASED",
  "purchasedQuantity": 0,
  "remainingQuantity": 2
}
```

`reviewRequired` is true only when origin is `MASTER_ESSENTIAL` and review status is `NEEDS_REVIEW`.

`resolvedUnitPrice` is the frozen or overridden price when present, otherwise the applicable history price. It is null when none exists. `estimatedUnitPrice` is the stored column and stays null while a draft line still tracks `LATEST`.

`purchasedQuantity` is the sum of purchase lines. `remainingQuantity` is the planned quantity minus that sum, with a floor of zero.

Units in every body must be one of `pcs`, `kg`, `g`, `l`, `ml`, `pack` (OD-8).

## 5.3 Categories

### `GET /api/v1/categories`

Lists categories. Query: `q` (name contains), `active` (`true` default, `false`, or `all`), `page`, `size`, `sort` `name|updatedAt`, `direction` `asc|desc`.

200 returns a page of `{ "id", "name", "active", "createdAt", "updatedAt" }`.

### `POST /api/v1/categories`

Creates a category.

```json
{ "name": "Grains" }
```

Validation: `name` required, trimmed length 1–80. 201 returns the category. 409 `DUPLICATE_NAME`.

### `POST /api/v1/categories/bulk`

Creates many categories in one transaction. Blank lines are ignored. The same name repeated in the request, or a name that already exists, is skipped and does not fail the batch. An invalid name fails the whole request and inserts nothing.

```json
{
  "names": [
    "Grains & Rice",
    "Pulses & Dals"
  ]
}
```

Validation: `names` is required and contains 1–100 entries. Each non-blank entry uses the single-category name rules. 201 when at least one category is created. 200 when every name was skipped. The body is `{ "created": [ category ], "skipped": [ { "name": "Grains & Rice", "reason": "DUPLICATE_NAME" } ] }` inside `data`. 400 `VALIDATION_FAILED` when a name is blank-only after filtering or longer than 80 characters. `fields[].field` is `names[index]`.

### `GET /api/v1/categories/{categoryId}`

200 returns the category.

### `PATCH /api/v1/categories/{categoryId}`

```json
{ "name": "Rice and grains" }
```

Validation: `name` required, length 1–80. 200 returns the category. 409 `DUPLICATE_NAME`. Snapshots on existing plans are not updated.

### `POST /api/v1/categories/{categoryId}/deactivate`

No body. 200 returns the category with `active: false`. 409 `CATEGORY_IN_USE` when any active grocery item still references it.

### `POST /api/v1/categories/{categoryId}/activate`

No body. 200 returns the category with `active: true`.

## 5.4 Grocery master

### `GET /api/v1/grocery-items`

Query: `q`, `categoryId`, `classification`, `active` (default `true`), `page`, `size`, `sort` `name|updatedAt`, `direction`.

200 returns a page of grocery items.

### `POST /api/v1/grocery-items`

```json
{
  "categoryId": 3,
  "name": "Rice",
  "classification": "ESSENTIAL",
  "defaultQuantity": 2,
  "unit": "kg"
}
```

Validation: category id required; name length 1–120; classification one of the three values; `defaultQuantity` required and greater than 0; unit required. The category must exist and be active. 201 returns the item. 409 `DUPLICATE_NAME`. 422 `RULE_VIOLATION` when the category is inactive.

### `GET /api/v1/grocery-items/{itemId}`

200 returns the item.

### `PATCH /api/v1/grocery-items/{itemId}`

Partial update. At least one field. Same validation as create for fields that are present.

```json
{
  "categoryId": 3,
  "name": "Basmati rice",
  "classification": "ESSENTIAL",
  "defaultQuantity": 1.5,
  "unit": "kg"
}
```

200 returns the item. Existing plan lines keep their snapshots. 409 `DUPLICATE_NAME`. 422 when the new category is missing or inactive.

### `POST /api/v1/grocery-items/{itemId}/deactivate`

No body. 200 returns the item with `active: false`.

### `POST /api/v1/grocery-items/{itemId}/activate`

No body. 200 returns the item with `active: true`. 422 when its category is inactive.

## 5.5 Price history

These routes only append and read history. They do not set a plan-line override and they do not record a shopping purchase.

### `GET /api/v1/grocery-items/{itemId}/prices`

Query: `page`, `size`. Ordered by `effectiveDate` descending, then `id` descending.

```json
{
  "data": [
    {
      "id": 9,
      "groceryItemId": 1,
      "unit": "kg",
      "unitPrice": 80.0,
      "effectiveDate": "2026-04-01",
      "source": "MANUAL_ESTIMATE",
      "notes": null,
      "purchaseTransactionItemId": null,
      "createdAt": "2026-04-01T09:10:00Z"
    }
  ]
}
```

### `POST /api/v1/grocery-items/{itemId}/prices`

Records a `MANUAL_ESTIMATE`. This cannot record `ACTUAL_PURCHASE`; that source is written only by purchase recording.

```json
{
  "unit": "kg",
  "unitPrice": 80.0,
  "effectiveDate": "2026-04-01",
  "notes": "Shop board"
}
```

Validation: unit required; `unitPrice` required and `>= 0`; `effectiveDate` required; notes at most 255 characters. 201 returns the new history row. The body does not accept `source`.

### `GET /api/v1/grocery-items/{itemId}/prices/applicable`

Query: `unit` required, `asOf` required (`YYYY-MM-DD`).

200:

```json
{
  "data": {
    "groceryItemId": 1,
    "unit": "kg",
    "asOf": "2026-04-02",
    "price": {
      "id": 9,
      "unitPrice": 80.0,
      "effectiveDate": "2026-04-01",
      "source": "MANUAL_ESTIMATE"
    }
  }
}
```

When no row applies, `price` is null and the status is still 200.

### `GET /api/v1/grocery-items/{itemId}/price-changes`

Query: `unit` optional. 200 returns one entry per history row that has a previous row for the same item and unit.

```json
{
  "data": [
    {
      "priceId": 15,
      "unit": "kg",
      "previousUnitPrice": 80.0,
      "unitPrice": 85.0,
      "absoluteChange": 5.0,
      "direction": "INCREASE",
      "effectiveDate": "2026-04-04",
      "source": "ACTUAL_PURCHASE"
    }
  ]
}
```

`direction` is `INCREASE`, `DECREASE`, or `UNCHANGED`. The first row for an item and unit has no entry.

There is no `PUT`, `PATCH`, or `DELETE` for a price row.

## 5.6 Monthly plans

### `POST /api/v1/monthly-plans`

```json
{ "year": 2026, "month": 4 }
```

Validation: `year` >= 2000; `month` 1–12. 201 returns the plan and its essential lines. Active essentials are copied as `MASTER_ESSENTIAL` / `NEEDS_REVIEW`. 409 `MONTH_ALREADY_PLANNED`.

```json
{
  "data": {
    "id": 4,
    "year": 2026,
    "month": 4,
    "status": "DRAFT",
    "budgetLimit": null,
    "finalizedAt": null,
    "completedAt": null,
    "unreviewedEssentialCount": 2,
    "items": []
  }
}
```

`items` on this response is the created essential lines, using the plan-line shape.

### `GET /api/v1/monthly-plans`

Query: `page`, `size`, optional `year`. Summaries only:

```json
{
  "id": 4,
  "year": 2026,
  "month": 4,
  "status": "DRAFT",
  "budgetLimit": null,
  "unreviewedEssentialCount": 2
}
```

### `GET /api/v1/monthly-plans/{planId}`

200 returns the plan summary plus every line.

### `GET /api/v1/monthly-plans/{planId}/candidates`

Active `OPTIONAL` and `CONDITIONAL` master items that are not already lines on this plan. Query: `q`, `page`, `size`. 200 returns a page of grocery items. Allowed for any plan status; selection is a different call and is rejected after the plan leaves `DRAFT`.

### `POST /api/v1/monthly-plans/{planId}/items`

Selects a master candidate or adds a manual line. Draft only. 409 `PLAN_NOT_EDITABLE` otherwise.

Select:

```json
{ "groceryItemId": 8 }
```

The item must be active and `OPTIONAL` or `CONDITIONAL`. 201 returns the new line with origin `SELECTED` and review status `TO_BUY`. 409 `ITEM_ALREADY_ON_PLAN`. 422 `RULE_VIOLATION` when the item is essential or inactive. Essential items are added by plan creation or by essential synchronization, not by this call.

Manual:

```json
{
  "itemName": "Paper towels",
  "categoryId": 9,
  "unit": "pcs",
  "plannedQuantity": 1,
  "estimatedUnitPrice": 45.0
}
```

Validation: name length 1–120; category required, existing, and active; unit required; quantity `> 0`; `estimatedUnitPrice` required and `>= 0`. 201 returns origin `MANUAL`, classification `OPTIONAL`, review status `TO_BUY`, estimate source `PLAN_OVERRIDE`. The stored line's `categoryId` is the requested category. Exactly one of `groceryItemId` or the manual field group is accepted.

### `PATCH /api/v1/monthly-plans/{planId}/items/{itemId}`

Quantity override. Draft only.

```json
{ "plannedQuantity": 2.5 }
```

Validation: quantity required and `> 0`. 200 returns the line. 409 `PLAN_NOT_EDITABLE`.

### `DELETE /api/v1/monthly-plans/{planId}/items/{itemId}`

Removes a `SELECTED` or `MANUAL` line. Draft only. 204. 422 `ESSENTIAL_LINE_REQUIRED` for origin `MASTER_ESSENTIAL`. 409 `PLAN_NOT_EDITABLE`.

### `POST /api/v1/monthly-plans/{planId}/essential-sync`

Inserts missing active essential items onto a draft (FR-P10). No body.

The use case locks the plan, selects active grocery items with classification `ESSENTIAL` whose id is not already `groceryItemId` on any line of this plan, and inserts one line each. Each inserted line uses origin `MASTER_ESSENTIAL`, review status `NEEDS_REVIEW`, purchase status `NOT_PURCHASED`, the master's current name, category id, category name, unit, and default quantity, and estimate source `LATEST` with a null stored estimated price. Lines already on the plan are not updated, including a line that was selected before the master item became essential.

200:

```json
{
  "data": {
    "planId": 4,
    "insertedCount": 1,
    "items": []
  }
}
```

`items` contains only the lines inserted by this call, in the plan-line shape. `insertedCount` is `items.length`. A repeated call on the same draft returns 200 with `insertedCount` 0 and an empty `items` array.

409 `PLAN_NOT_EDITABLE` when the plan is `FINALIZED` or `COMPLETED`. No rows change. 422 `PLAN_LINE_LIMIT` when the insert would exceed 500 lines; the transaction inserts none.

## 5.7 Essential review

Review is not a purchase and not a price write.

### `GET /api/v1/monthly-plans/{planId}/essential-review`

200:

```json
{
  "data": {
    "planId": 4,
    "status": "DRAFT",
    "totalEssentialCount": 2,
    "reviewedCount": 1,
    "needsReviewCount": 1,
    "toBuyCount": 1,
    "inStockCount": 0,
    "notRequiredCount": 0,
    "finalizationBlocked": true,
    "items": [
      {
        "id": 11,
        "origin": "MASTER_ESSENTIAL",
        "itemName": "Rice",
        "reviewStatus": "TO_BUY",
        "reviewRequired": false
      },
      {
        "id": 12,
        "origin": "MASTER_ESSENTIAL",
        "itemName": "Milk",
        "reviewStatus": "NEEDS_REVIEW",
        "reviewRequired": true
      }
    ]
  }
}
```

Counts include only origin `MASTER_ESSENTIAL`. `reviewedCount` + `needsReviewCount` = `totalEssentialCount`. `toBuyCount` + `inStockCount` + `notRequiredCount` = `reviewedCount`. `finalizationBlocked` is true when `needsReviewCount` is greater than zero. Each element of `items` is the plan-line shape from section 5.2; the example shows the review fields. Rice counts as reviewed and `TO_BUY`. Milk keeps `reviewRequired`.

The screen disables finalize while `finalizationBlocked` is true.

### `POST /api/v1/monthly-plans/{planId}/items/{itemId}/review`

Draft only.

```json
{
  "reviewStatus": "NOT_REQUIRED",
  "notRequiredReason": "Away this month"
}
```

Validation: `reviewStatus` is `TO_BUY`, `IN_STOCK`, or `NOT_REQUIRED`. `NEEDS_REVIEW` is not accepted on this command. Reason length 0–255, and it is stored only when status is `NOT_REQUIRED`; otherwise it must be omitted or null. 200 returns the line. 409 `PLAN_NOT_EDITABLE`.

The call may target a selected or manual line as well as an essential line. Only essential lines affect `ESSENTIALS_NOT_REVIEWED`.

### `POST /api/v1/monthly-plans/{planId}/finalize`

```json
{ "confirmed": true }
```

Validation: `confirmed` must be true. The screen asks the user to confirm before sending this body, and it does not enable the action while `finalizationBlocked` is true.

200 returns the plan with status `FINALIZED`, frozen `TO_BUY` prices, and `finalizedAt`. A finalized plan has no `NEEDS_REVIEW` essential lines.

409 `PLAN_NOT_EDITABLE` when the plan is not `DRAFT`. 422 `CONFIRMATION_REQUIRED` when `confirmed` is not true. 422 `ESSENTIALS_NOT_REVIEWED` or `UNPRICED_TO_BUY_ITEMS`. The review and price checks still apply when `confirmed` is true.

### `POST /api/v1/monthly-plans/{planId}/complete`

```json
{ "acknowledgePendingCount": 1 }
```

`acknowledgePendingCount` is required and is the number of `TO_BUY` lines on this plan whose purchase status is not `PURCHASED`. The screen shows that count and sends it only after the user confirms. Pending means `NOT_PURCHASED` or `PARTIALLY_PURCHASED`.

200 returns status `COMPLETED` and `completedAt`. Purchase statuses are unchanged. 409 `PLAN_NOT_EDITABLE` unless the current status is `FINALIZED`. 422 `PENDING_CONFIRMATION_REQUIRED` when the number does not match, with `error.pendingCount` set to the current count. That failure writes nothing (OD-5).

## 5.8 Budget estimation

### `GET /api/v1/monthly-plans/{planId}/estimate`

200. Draft plans resolve `LATEST` prices as of the UTC date of the request (OD-15). Finalized and completed plans use frozen line prices only.

```json
{
  "data": {
    "planId": 4,
    "status": "DRAFT",
    "budgetLimit": 5000.0,
    "estimatedTotal": 190.0,
    "essentialSubtotal": 160.0,
    "optionalConditionalSubtotal": 30.0,
    "estimateRemaining": 4810.0,
    "overrun": 0.0,
    "unpricedToBuyCount": 0,
    "categoryTotals": [
      { "categoryName": "Grains", "estimatedTotal": 160.0 },
      { "categoryName": "Snacks", "estimatedTotal": 30.0 }
    ]
  }
}
```

`estimateRemaining` and `overrun` are null when `budgetLimit` is null. `optionalConditionalSubtotal` includes selected optional items, selected conditional items, and manual lines. It is not added on top of a separate manual total. `estimatedTotal` equals `essentialSubtotal` plus `optionalConditionalSubtotal`.

Included lines are those with review status `TO_BUY` and a resolved price. `IN_STOCK` and `NOT_REQUIRED` contribute zero.

### `PUT /api/v1/monthly-plans/{planId}/budget`

```json
{ "budgetLimit": 5000.0 }
```

`budgetLimit` may be null to clear it, or a number `>= 0`. Allowed while `DRAFT` or `FINALIZED` (OD-19). 200 returns the estimate. 409 `PLAN_NOT_EDITABLE` when `COMPLETED`.

### `PUT /api/v1/monthly-plans/{planId}/items/{itemId}/estimated-price`

Plan-line override. Draft only. Does not write price history (OD-16).

```json
{ "estimatedUnitPrice": 30.0 }
```

Validation: price required and `>= 0`. 200 returns the line with `estimatePriceSource` `PLAN_OVERRIDE`. 409 `PLAN_NOT_EDITABLE`.

### `DELETE /api/v1/monthly-plans/{planId}/items/{itemId}/estimated-price`

Clears an override and sets the source back to `LATEST`. Draft only. 200 returns the line. A line that is already `LATEST` stays `LATEST` and returns 200. 409 `PLAN_NOT_EDITABLE` when the plan is not `DRAFT`. 409 `PLAN_NOT_EDITABLE` when the stored source is `FROZEN`.

## 5.9 Shopping checklist

### `GET /api/v1/monthly-plans/{planId}/shopping-list`

200 when the plan is `FINALIZED` or `COMPLETED`. 409 `PLAN_NOT_EDITABLE` when it is `DRAFT`, because the purchase list is not open yet. The code is the same status conflict used elsewhere; `message` says the plan is not finalized.

```json
{
  "data": {
    "planId": 4,
    "status": "FINALIZED",
    "items": [
      {
        "itemId": 11,
        "itemName": "Rice",
        "categoryName": "Grains",
        "unit": "kg",
        "plannedQuantity": 2,
        "purchasedQuantity": 1,
        "remainingQuantity": 1,
        "estimatedUnitPrice": 80.0,
        "reviewStatus": "TO_BUY",
        "purchaseStatus": "PARTIALLY_PURCHASED"
      }
    ]
  }
}
```

The list contains only `TO_BUY` lines. Completed plans still return it for reference. Recording a purchase is a different endpoint and is rejected once the plan is completed.

## 5.10 Purchase recording

### `POST /api/v1/monthly-plans/{planId}/purchases`

Finalized plans only.

```json
{
  "purchasedOn": "2026-04-04",
  "notes": null,
  "lines": [
    { "planItemId": 11, "quantity": 1, "unitPrice": 85.0 }
  ]
}
```

Validation: `purchasedOn` required; notes at most 255; `lines` at least one; each `planItemId` distinct and belonging to this plan; quantity `> 0`; `unitPrice` `>= 0`. The plan line must have review status `TO_BUY`. The server stores the line's snapshot unit. The client does not send a unit.

The shopping screen shows those lines, quantities, and actual unit prices and calls this endpoint only after the user confirms (FR-S11). The API does not update or delete a transaction afterward, and it has no void route. A mistaken purchase stays as recorded. Purchase correction is a deferred enhancement.

201 returns the transaction. 409 `PLAN_NOT_EDITABLE` when the plan is not `FINALIZED`. 422 `RULE_VIOLATION` when a line is not `TO_BUY`.

Response:

```json
{
  "data": {
    "id": 20,
    "planId": 4,
    "purchasedOn": "2026-04-04",
    "notes": null,
    "totalAmount": 85.0,
    "createdAt": "2026-04-04T18:00:00Z",
    "lines": [
      {
        "id": 21,
        "planItemId": 11,
        "itemName": "Rice",
        "quantity": 1,
        "unit": "kg",
        "unitPrice": 85.0,
        "lineTotal": 85.0,
        "purchaseStatus": "PARTIALLY_PURCHASED"
      }
    ]
  }
}
```

`purchaseStatus` on each response line is the plan line's status after this transaction. `unitPrice` here is the actual price. The plan line's `estimatedUnitPrice` is unchanged. For a master-backed item, this call also appends an `ACTUAL_PURCHASE` history row.

There is no endpoint that marks a line purchased without a quantity and an actual unit price.

### `GET /api/v1/monthly-plans/{planId}/purchases`

Query: `page`, `size`. Ordered by `purchasedOn` descending, then `id` descending. 200 returns a page of transactions, each including its lines.

### `GET /api/v1/purchases/{purchaseId}`

200 returns one transaction and its lines.

No update or delete. Historical reports read these stored rows and the plan line purchase statuses as they were left, including `NOT_PURCHASED` and `PARTIALLY_PURCHASED` on a completed plan.

## 5.11 Reports and dashboard

### `GET /api/v1/reports/monthly-summary`

Query: `fromYear`, `fromMonth`, `toYear`, `toMonth`, all required. The span may not exceed 36 months.

```json
{
  "data": [
    {
      "year": 2026,
      "month": 4,
      "planId": 4,
      "status": "FINALIZED",
      "estimatedTotal": 190.0,
      "actualTotal": 85.0
    }
  ]
}
```

Months inside the span with no plan are omitted. `estimatedTotal` follows the estimate endpoint's rules. `actualTotal` is the sum of stored transaction totals, or `0.00` when the plan has no purchases.

### `GET /api/v1/reports/category-expenditure`

Query: `year`, `month` required.

```json
{
  "data": {
    "year": 2026,
    "month": 4,
    "planId": 4,
    "categories": [
      {
        "categoryName": "Grains",
        "estimatedTotal": 160.0,
        "actualTotal": 85.0
      }
    ]
  }
}
```

404 when that month has no plan. Estimated figures use snapshot categories and the estimate rules. Actual figures sum purchase line totals by the plan line's snapshot category name.

### `GET /api/v1/dashboard`

Query: `year` and `month` required.

```json
{
  "data": {
    "year": 2026,
    "month": 4,
    "planId": 4,
    "status": "DRAFT",
    "estimatedExpenditure": 160.0,
    "actualExpenditure": 0.0,
    "budgetLimit": 5000.0,
    "actualRemaining": 5000.0,
    "unreviewedEssentials": [
      { "itemId": 12, "itemName": "Milk" }
    ],
    "pendingPurchaseCount": 1,
    "recentPurchases": []
  }
}
```

This example is a draft: Milk is still `NEEDS_REVIEW`, Rice is `TO_BUY` and not yet purchased, and no purchase exists. Purchases are allowed only on a `FINALIZED` plan, so a draft's `actualExpenditure` is `0.00` and `recentPurchases` is empty. A `FINALIZED` or `COMPLETED` plan has completed essential review, so `unreviewedEssentials` is empty. Amounts are unlabelled; the currency code is OD-7 and is not part of this payload.

`pendingPurchaseCount` counts `TO_BUY` lines whose purchase status is not `PURCHASED`. `recentPurchases` contains at most five transactions for that plan. `actualRemaining` is null when `budgetLimit` is null (OD-6). `unreviewedEssentials` is empty once review is complete.

When no plan exists, 200 with `planId` null and the numeric totals null, counts zero, and both arrays empty. The client uses that payload as the empty state.

## 5.12 Health

`GET /actuator/health` is outside `/api/v1`. It is an operator endpoint, not a product resource.

## 5.13 Command separation

| Intent | Endpoint |
| --- | --- |
| Change master data | Category and grocery-item routes |
| Append a manual price | `POST .../prices` |
| Decide review status | `POST .../review` |
| Synchronize missing essentials onto a draft | `POST .../essential-sync` |
| Freeze the plan and its estimates | `POST .../finalize` with `confirmed: true` |
| Override one plan's estimated price | `PUT .../estimated-price` |
| Read the estimate | `GET .../estimate` |
| See what to buy | `GET .../shopping-list` |
| Record money actually spent | `POST .../purchases` |
| Close the month | `POST .../complete` with `acknowledgePendingCount` |
