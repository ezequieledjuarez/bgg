# Feature Specification: Admin Product Management

**Feature Branch**: `005-admin-product-management`  
**Created**: 2026-12-14  
**Status**: Draft  
**Input**: User description: "Admin product management with Keycloak catalog-admin role."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Create and maintain products (Priority: P1)

A catalog administrator creates a product and later edits its commercial,
physical and classification data so the public catalog stays accurate.

**Why this priority**: Without writes, every catalog change needs direct database
access; this is the core administrative value.

**Independent Test**: Authenticate as a catalog administrator, create a product,
read it back, update it and confirm the public read path reflects the change.

**Acceptance Scenarios**:

1. **Given** an authenticated caller with `catalog-admin`, **When** the caller
   posts a valid product, **Then** the response is `201` with the admin
   representation, including its identifier and active state.
2. **Given** an existing product, **When** the administrator replaces it with a
   valid payload, **Then** the response is `200` with the final state and the
   public detail returns the updated values.
3. **Given** a request with an invalid field or an impossible player range,
   **When** the administrator submits it, **Then** the response is `400` problem
   details with field errors and nothing is written.
4. **Given** an existing SKU or slug, **When** the administrator creates another
   product with it, **Then** the response is `409` problem details.

---

### User Story 2 - Archive and reactivate products (Priority: P2)

A catalog administrator hides a product without deleting its history and brings
it back when it becomes available again.

**Why this priority**: Archiving keeps public links from exposing unavailable
products while preserving the stored record.

**Independent Test**: Archive an active product, confirm public reads hide it and
the admin list still shows it, then update it with `active=true` and confirm it
returns to the public catalog.

**Acceptance Scenarios**:

1. **Given** an active product, **When** the administrator sends `DELETE`, **Then**
   the response is `204`, the row remains stored with `active=false`, and public
   reads no longer return it.
2. **Given** an archived product, **When** the administrator archives it again,
   **Then** the response is `204` and no other product changes.
3. **Given** an archived product, **When** the administrator updates it with
   `active=true`, **Then** it becomes visible on public read paths again.

---

### User Story 3 - Inspect the complete admin catalog (Priority: P2)

A catalog administrator lists and opens products, including archived ones, to
find what needs maintenance.

**Why this priority**: Administrators cannot maintain what they cannot see, and
the public list intentionally hides archived products.

**Independent Test**: Store active and inactive products, list the admin page and
open both a known and an unknown identifier.

**Acceptance Scenarios**:

1. **Given** active and inactive products, **When** the administrator lists
   products, **Then** the response includes both states with pagination and a
   supported sort.
2. **Given** a known identifier, **When** the administrator requests its detail,
   **Then** the response is `200` with the admin representation.
3. **Given** an unknown identifier, **When** the administrator requests its
   detail, **Then** the response is `404` problem details.

---

### Edge Cases

- No token or an invalid token: every admin endpoint returns `401`.
- A valid token without `catalog-admin`: every admin endpoint returns `403`.
- A request contains blank collection values: validation returns `400`.
- An update reuses the product's own SKU or slug: it is allowed.
- Publishing year is below `1000` or above the next calendar year: `400`.
- The same archive request is repeated: it remains `204` and idempotent.
- Categories and tags are optional; absent collections become empty sets.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: All `/api/v1/admin/products` endpoints MUST require a valid bearer
  token with the Keycloak realm role `catalog-admin`.
- **FR-002**: Missing or invalid credentials MUST return `401`; an authenticated
  caller without the role MUST return `403`.
- **FR-003**: An administrator MUST be able to create, read, list, update and
  archive products.
- **FR-004**: SKU and slug MUST be unique across active and inactive products.
- **FR-005**: Archive MUST be a soft delete (`active=false`) with no hard delete.
- **FR-006**: Updating with `active=true` MUST reactivate an archived product.
- **FR-007**: The admin list MUST include active and inactive products and MUST
  support page, size and the sorts `name`, `price_asc`, `price_desc` and `newest`.
- **FR-008**: Requests MUST validate required fields, length limits, numeric
  ranges, decimal precision, slug/SKU patterns and `minPlayers <= maxPlayers`.
- **FR-009**: Validation, authorization, not-found and conflict failures MUST use
  `application/problem+json`; validation errors MUST identify fields.
- **FR-010**: The service MUST NOT store local users, admin flags or roles; it
  MUST authorize from the verified token.
- **FR-011**: The service MUST expose the `bearerAuth` OpenAPI security scheme
  and reference it from admin operations.
- **FR-012**: No database schema change is required; the existing unique indexes
  remain the final uniqueness backstop.

### Key Entities

- **Product**: The stored catalog record with SKU, slug, descriptive,
  commercial, physical, classification and active fields.
- **Product admin request**: The create or update payload with field constraints
  and the requested final active state.
- **Product admin representation**: The full stored representation including
  SKU, active flag and lifecycle timestamps.
- **Problem detail**: The shared RFC 7807 error representation.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100% of valid admin writes return the expected success status and
  are visible through the matching read path.
- **SC-002**: 100% of duplicate SKU or slug requests return `409` and create no
  second product.
- **SC-003**: 100% of invalid payloads return `400` with at least one field error
  and write nothing.
- **SC-004**: 100% of requests without a valid `catalog-admin` token are rejected
  before business logic runs.
- **SC-005**: 100% of archived products remain stored and disappear from public
  reads until reactivated.

## Assumptions

- `catalog-admin` is a Keycloak realm role, not a client role.
- A single admin role covers all product administration.
- `PUT` replaces the full product representation.
- Concurrent edits are last-write-wins; no optimistic locking is added.
- The local Keycloak realm and credentials are development-only.
