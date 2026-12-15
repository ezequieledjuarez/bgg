# Requirements Checklist: Admin Product Management

- [x] User stories are prioritized and independently testable.
- [x] Every acceptance criterion from STORY-005 is represented.
- [x] Authorization requires the Keycloak realm role `catalog-admin`.
- [x] `401` and `403` behavior is specified.
- [x] Validation rules cover required fields, ranges, patterns and cross-field checks.
- [x] Duplicate SKU and slug return `409`.
- [x] Archive is soft and idempotent; reactivation uses `PUT` with `active=true`.
- [x] The admin list includes inactive products with pagination and supported sorts.
- [x] No local user or admin table is introduced.
- [x] No schema change is required.
- [x] OpenAPI declares and references `bearerAuth`.
- [x] Out-of-scope items remain out: audit, hard delete, optimistic locking, bulk import.
