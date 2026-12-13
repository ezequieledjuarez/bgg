# Feature Specification: Product Catalog Persistence

**Feature Branch**: `001-product-persistence`  
**Created**: 2026-12-11  
**Status**: Draft  
**Input**: User description: "Catalog persistence and service baseline: Product model and repository for the products service."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Persist a complete product record (Priority: P1)

A catalog administrator records a product with its identity, commercial attributes
and classification (categories and tags). The product is stored durably so that
every later catalog feature reads the same, single source of truth.

**Why this priority**: Nothing else in the catalog can be built or trusted until
product data is stored and retrievable without loss.

**Independent Test**: Store a product that has every attribute populated and
several categories and tags, reload it, and confirm that all scalar values and
classifications are unchanged. This alone delivers a usable catalog data store.

**Acceptance Scenarios**:

1. **Given** a product with all attributes and several categories and tags,
   **When** it is saved and reloaded, **Then** every scalar field, category and
   tag is preserved exactly.
2. **Given** a product with only the required attributes,
   **When** it is saved and reloaded, **Then** it remains valid and optional
   values stay absent rather than becoming invented values.
3. **Given** a product marked inactive,
   **When** it is saved and reloaded by its internal identifier, **Then** it is
   still present and retrievable.
4. **Given** a stored SKU or slug, **When** existence is checked, **Then** it
   reports that the value exists; an unknown value reports that it does not.

---

### User Story 2 - Reject invalid catalog data (Priority: P2)

A catalog administrator attempts to store data that breaks catalog rules
(duplicate identity, out-of-range values). The service rejects the attempt and
leaves previously stored data untouched.

**Why this priority**: Uniqueness and value constraints protect the catalog from
corruption that later features would have to repair.

**Independent Test**: Attempt a duplicate SKU, a duplicate slug, and each invalid
numeric value; confirm every attempt is rejected and the catalog is unchanged.

**Acceptance Scenarios**:

1. **Given** an existing SKU, **When** another product is saved with the same
   SKU, **Then** the save is rejected and the existing product is unchanged.
2. **Given** an existing slug, **When** another product is saved with the same
   slug, **Then** the save is rejected and the existing product is unchanged.
3. **Given** a negative price, negative stock, non-positive weight,
   non-positive player count, non-positive playing time, or a minimum player
   count greater than the maximum, **When** the product is saved, **Then** the
   save is rejected.
4. **Given** a rejected save, **When** the catalog is inspected, **Then** no
   partial product, category or tag record remains.

---

### User Story 3 - Confirm the service is ready (Priority: P3)

An operator checks that the products service and its data store are healthy,
emits metrics, and exposes a service description, so incidents are detected
before users are affected.

**Why this priority**: Operability is required by the platform baseline but does
not change catalog behavior.

**Independent Test**: Request the service health status, metrics and service
description; each responds successfully.

**Acceptance Scenarios**:

1. **Given** a running service with a reachable data store, **When** the health
   status is requested, **Then** it reports the service as ready.
2. **Given** a running service, **When** metrics are requested, **Then** the
   metrics are returned successfully.
3. **Given** a running service, **When** the service description is requested,
   **Then** it is returned successfully.
4. **Given** an empty data store, **When** the service starts, **Then** the
   expected catalog structure is present and health reports ready.
5. **Given** the development environment, **When** the service starts, **Then**
   sample catalog data is available; in test or production, no sample catalog
   data is present.

### Edge Cases

- Optional numeric attributes (publication year, player counts, playing time)
  are absent: the product remains valid.
- A category or tag is repeated for the same product: it is stored once.
- A category or tag has leading or trailing whitespace: it is trimmed before it
  is stored.
- A text value exceeds its allowed length: the save is rejected.
- Two saves race with the same SKU or slug: at most one succeeds and the other
  is rejected.
- A lookup for an unknown or inactive product returns no product.
- The data store is unavailable at startup: health reports the service as not
  ready rather than silently serving stale data.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The service MUST persist products in its own data store, which is
  the single source of truth for catalog data.
- **FR-002**: Each product MUST have a unique SKU and a unique public slug, both
  provided by the administrator.
- **FR-003**: Each product MUST store a required name and MUST support optional
  description, publisher, publication year, minimum and maximum player counts,
  playing time in minutes, and language.
- **FR-004**: Each product MUST store a non-negative price expressed in ARS and a
  non-negative stock quantity that defaults to zero.
- **FR-005**: Each product MUST store a required physical weight in grams that is
  greater than zero.
- **FR-006**: Each product MUST store an active flag that defaults to true;
  inactive products MUST remain persisted.
- **FR-007**: Each product MUST record when it was created and when it was last
  updated, without the administrator supplying those values.
- **FR-008**: A product MUST be able to hold zero or more categories and zero or
  more tags, stored as free text and preserved case-sensitively after trimming.
- **FR-009**: The service MUST reject a save when the SKU or slug duplicates an
  existing product.
- **FR-010**: The service MUST reject a save when price or stock is negative,
  weight is not positive, a player count or playing time is not positive, or the
  minimum player count exceeds the maximum.
- **FR-011**: A rejected save MUST leave no partial product, category or tag
  record.
- **FR-012**: The service MUST retrieve a product by its internal identifier and
  MUST retrieve an active product by its slug.
- **FR-013**: The service MUST report whether a given SKU or slug already exists.
- **FR-014**: Sample catalog data MUST be available only in the development
  environment and MUST NOT appear in test or production environments.
- **FR-015**: The service MUST expose a health status that includes the data
  store, a metrics feed, and a service description for operators.
- **FR-016**: The data store structure MUST be applied automatically at startup
  and MUST remain consistent with the expected structure.

### Key Entities *(include if feature involves data)*

- **Product**: A sellable board game. Key attributes: internal identifier, SKU,
  slug, name, description, price in ARS, stock, publisher, publication year,
  minimum and maximum players, playing time, physical weight in grams, language,
  active flag, creation time and last-update time.
- **Category assignment**: A label attached to a product. A product can have
  many; a label can appear on many products.
- **Tag assignment**: A free-text label attached to a product. A product can
  have many; a label can appear on many products.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100% of stored products and their categories and tags reload with
  no loss or change of value in automated round-trip checks.
- **SC-002**: 100% of duplicate SKU, duplicate slug and invalid numeric saves are
  rejected, and 0 partial records remain after each rejection.
- **SC-003**: A catalog administrator can retrieve a stored product by internal
  identifier or active slug on the first attempt in automated checks.
- **SC-004**: The health status, metrics feed and service description each
  respond successfully within 2 seconds in a running service.
- **SC-005**: Sample catalog data appears in the development environment and
  appears in 0 records in test or production environments.
- **SC-006**: Catalog data is stored in exactly one place; 0 product records are
  held outside the service's own data store.

## Assumptions

- The service's data store structure, automatic structure updates, observability
  capabilities and a development-only sample data set already exist from the
  service baseline; this feature adds the product domain model and data-access
  behavior on top of them.
- Prices are expressed in ARS and the product model has no currency attribute.
- Language is free text with a maximum length of 40 characters, not a closed
  list.
- Categories and tags are free text, case-sensitive as stored, and are trimmed
  before storage.
- SKU and slug uniqueness is exact-match and case-sensitive; the administrator
  supplies both values.
- Physical weight is the box weight in grams, not the publisher's complexity
  rating.
- Product images, reviews, orders, payments, hard deletion, search, filtering,
  sorting, pagination, HTTP endpoints and authentication are out of scope for
  this feature.
