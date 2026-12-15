# Feature Specification: Product Detail by Public Slug

**Feature Branch**: `004-product-detail`  
**Created**: 2026-12-14  
**Status**: Draft  
**Input**: User description: "Public product detail by slug for active catalog products."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Inspect an active product (Priority: P1)

A visitor who found a game in the catalog opens it by its public slug and sees
its full description, price, availability and game attributes.

**Why this priority**: A catalog without a detail view cannot support a purchase
decision; this is the smallest useful read path after browsing.

**Independent Test**: Store an active product with a known slug, request its
detail, and confirm every public field is present with the stored values.

**Acceptance Scenarios**:

1. **Given** an active product with slug `catan`, **When** the visitor requests
   that slug, **Then** the response succeeds with its name, description, price,
   stock, publisher, publication year, player range, playing time, weight,
   language, categories and tags.
2. **Given** an active product with no optional attributes, **When** the visitor
   requests its detail, **Then** the optional fields are present as empty values
   rather than an error.
3. **Given** an active product with several categories and tags, **When** the
   visitor requests its detail, **Then** all stored categories and tags are
   returned.

---

### User Story 2 - Do not disclose unavailable products (Priority: P2)

A visitor requests a slug that is unknown or belongs to an archived product and
receives the same not-found response either way.

**Why this priority**: Inactive products must not leak through a stable public
link, and indistinguishable errors avoid disclosing catalog state.

**Independent Test**: Request an unknown slug and an inactive product's slug and
confirm both return the same not-found outcome with no product data.

**Acceptance Scenarios**:

1. **Given** no product with the requested slug, **When** the visitor requests
   its detail, **Then** the response is a not-found problem with no product data.
2. **Given** a product with `active=false`, **When** the visitor requests its
   detail, **Then** the response is the same not-found problem and no inactive
   product data is disclosed.

---

### Edge Cases

- A slug differs only by letter case from a stored slug: it is treated as a
  different, unknown slug.
- A slug contains URL-encoded characters: the decoded value is matched exactly
  as stored.
- A product has an empty description, publisher, language or player range: the
  detail still succeeds and represents the absence consistently.
- A product has no categories or tags: the detail returns empty collections.
- A slug belongs to an inactive product: the response is not-found, not a
  successful response with hidden fields.
- The detail must never expose internal inventory or lifecycle fields that are
  not part of the public detail.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The product detail MUST be public and MUST NOT require
  authentication.
- **FR-002**: A visitor MUST be able to request one product by its public slug.
- **FR-003**: The lookup MUST match the stored slug exactly and MUST consider only
  active products.
- **FR-004**: An unknown slug and an inactive product MUST return the same
  not-found outcome.
- **FR-005**: A successful detail MUST contain the product identifier, slug,
  name, description, price, stock, publisher, publication year, minimum and
  maximum players, playing time, weight, language, categories and tags.
- **FR-006**: A successful detail MUST NOT contain the internal SKU, active
  flag, creation timestamp or update timestamp.
- **FR-007**: Categories and tags MUST be returned as collections, including an
  empty collection when none are stored.
- **FR-008**: A not-found response MUST use the shared problem format and MUST
  NOT contain any product data.
- **FR-009**: The detail MUST be consistent with the public product fields
  already used by catalog browse.

### Key Entities *(include if data involved)*

- **Product detail**: The public representation of one active catalog product,
  including its descriptive, commercial, physical and classification attributes.
- **Problem detail**: The shared error representation used when no active
  product matches the requested slug.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100% of active products with a known slug return every required
  detail field with the stored values.
- **SC-002**: 100% of unknown and inactive slug requests return not-found with
  zero product records.
- **SC-003**: 0 successful detail responses expose internal SKU, active flag or
  lifecycle timestamps.
- **SC-004**: 100% of products without optional attributes or classifications
  return a successful detail with empty values or collections.

## Assumptions

- The slug is stable enough for public links in the MVP; if it changes, old
  links return not-found until redirects are added.
- Stock is informational and does not reserve inventory.
- Categories and tags are returned as stored, without adding category or tag
  administration.
- The product schema and public browse behavior already exist; this feature adds
  no stored data.

## Out of Scope

- Reviews, ratings or moderation.
- Related products or recommendations.
- Admin detail by numeric identifier.
- Slug history or redirects.
- Caching, conditional requests or ETag support.
- Product images.
