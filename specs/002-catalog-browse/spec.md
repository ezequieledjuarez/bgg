# Feature Specification: Public Catalog Browse

**Feature Branch**: `002-catalog-browse`  
**Created**: 2026-12-13  
**Status**: Draft  
**Input**: User description: "Public catalog browse: paginated list of active products with sorting and problem-details errors."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Browse the active catalog (Priority: P1)

A visitor opens the public catalog and sees a list of board games that are
currently offered, without signing in. Each entry shows the summary a shopper
needs to decide whether to look closer.

**Why this priority**: This is the first public read path; without it the stored
catalog cannot be discovered by anyone.

**Independent Test**: With active and inactive products stored, request the
catalog and confirm that every active product appears once, no inactive product
appears, and each entry contains all summary fields.

**Acceptance Scenarios**:

1. **Given** active and inactive products, **When** a visitor requests the
   catalog, **Then** the response lists only active products, ordered
   alphabetically by name by default.
2. **Given** an active product, **When** it appears in the catalog, **Then** its
   entry contains its identifier, slug, name, price, stock, publisher,
   publication year, minimum and maximum players, playing time, weight,
   language, categories and tags.
3. **Given** a visitor without a token, **When** the visitor requests the
   catalog, **Then** the request succeeds without authentication.

---

### User Story 2 - Page through the catalog (Priority: P2)

A visitor moves through the catalog one page at a time, so large catalogs load
quickly and results do not repeat or disappear between pages.

**Why this priority**: The catalog is expected to grow beyond a single page and
must remain usable without loading everything at once.

**Independent Test**: Store more products than one page holds, request page 0 and
page 1 with the same size, and confirm the slices do not overlap, cover the
expected range, and report consistent totals.

**Acceptance Scenarios**:

1. **Given** more active products than the requested page size, **When** the
   visitor requests page 0 and then page 1, **Then** each response contains the
   correct slice and the same total count and total pages.
2. **Given** no page size is requested, **When** the visitor requests the
   catalog, **Then** at most 20 products are returned and the response states
   the page, size and totals.
3. **Given** a page size between 1 and 100, **When** the visitor requests the
   catalog, **Then** the response returns that many products at most.
4. **Given** more results than the last page holds, **When** the visitor requests
   the last page, **Then** only the remaining products are returned.
5. **Given** a page beyond the last page, **When** the visitor requests it,
   **Then** the response succeeds with an empty list and the catalog-wide
   totals are still reported.

---

### User Story 3 - Choose how results are ordered (Priority: P2)

A visitor orders the catalog by name, price or recency so that browsing matches
what the visitor is looking for.

**Why this priority**: Ordering is what makes a list usable for price-conscious
or novelty-seeking visitors; it builds directly on the browse path.

**Independent Test**: Store products with distinct names, prices and creation
times, request each supported ordering, and confirm the resulting order and that
an unsupported ordering is rejected.

**Acceptance Scenarios**:

1. **Given** products with different names, **When** the visitor orders by name,
   **Then** entries appear in case-insensitive alphabetical order.
2. **Given** products with different prices, **When** the visitor orders by price
   ascending or descending, **Then** entries follow that price order.
3. **Given** products created at different times, **When** the visitor orders by
   newest, **Then** the most recently created entries appear first.
4. **Given** products that share the same name, price or creation time, **When**
   the visitor pages through the results, **Then** their relative order stays
   stable and no entry repeats or disappears between pages.

---

### User Story 4 - Reject invalid browse requests (Priority: P2)

A client sends an invalid page, size or ordering value and receives a clear,
consistent error instead of a misleading or partial catalog.

**Why this priority**: Public input must not produce confusing results or
unbounded queries; the same error shape is reused by later catalog endpoints.

**Independent Test**: Send a negative page, a page size above the limit, a
zero page size, and an unsupported ordering value; confirm each is rejected with
the shared error shape and no product data.

**Acceptance Scenarios**:

1. **Given** a page below zero, **When** the visitor requests the catalog,
   **Then** the response is a client error in the shared problem format and
   contains no product data.
2. **Given** a page size below 1 or above 100, **When** the visitor requests the
   catalog, **Then** the response is a client error in the shared problem format
   and contains no product data.
3. **Given** a non-numeric page or page size, **When** the visitor requests the
   catalog, **Then** the response is a client error in the shared problem format.
4. **Given** an unsupported ordering value, **When** the visitor requests the
   catalog, **Then** the response is a client error in the shared problem format.

---

### Edge Cases

- The catalog has no active products: the response succeeds with an empty list
  and zero totals.
- Every product is inactive: the public catalog is empty, and inactive products
  never leak into results.
- A requested page is far beyond the last page: the response succeeds with an
  empty list and the catalog-wide totals.
- The page size is exactly 1, exactly 100, or the default: all are accepted.
- Page and size are numeric but negative or zero: rejected as invalid.
- Optional product attributes are absent: the entry keeps the field with an
  empty value rather than inventing data.
- A product has no categories or tags: the entry reports empty collections.
- Ordering values differ only by case or have extra whitespace: unsupported
  values are rejected rather than silently normalized.
- Two products tie on the requested ordering attribute: their order stays
  consistent across pages.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The service MUST expose a public catalog listing that requires no
  authentication.
- **FR-002**: The listing MUST contain only products marked active and MUST never
  expose inactive products.
- **FR-003**: The listing MUST return, for each product, the identifier, slug,
  name, price, stock, publisher, publication year, minimum and maximum players,
  playing time in minutes, weight in grams, language, categories and tags.
- **FR-004**: The listing MUST order results alphabetically by name,
  case-insensitively, by default.
- **FR-005**: The listing MUST support pagination controlled by a zero-based page
  number and a page size that defaults to 20 and is limited to 1 through 100.
- **FR-006**: Each response MUST report the current page, the page size, the
  total number of matching products and the total number of pages, together with
  the page content.
- **FR-007**: The listing MUST support the orderings `name`, `price_asc`,
  `price_desc` and `newest`, with `name` as the default.
- **FR-008**: Ordering MUST be deterministic so that paging never repeats or
  drops an entry when products share the ordering value.
- **FR-009**: The service MUST reject a page below zero, a page size below 1 or
  above 100, a non-numeric page or page size, and an unsupported ordering value
  with a client error in the shared problem format.
- **FR-010**: A rejected request MUST NOT return product data.
- **FR-011**: A request that matches no products, or a page beyond the last
  page, MUST succeed with an empty content list and consistent totals.
- **FR-012**: Error responses MUST use the shared problem-details shape
  (`type`, `title`, `status`, `detail`, `instance`) and MAY include field-level
  messages for invalid parameters.
- **FR-013**: The catalog listing MUST be documented in the service's public API
  description so clients can discover it.

### Key Entities *(include if data involved)*

- **Product summary**: The public view of a product, with the commercial and
  classification attributes needed to browse the catalog; it never includes
  internal-only data.
- **Catalog page**: A slice of catalog results plus the page number, page size,
  total matching products and total pages.
- **Problem detail**: The shared error representation for rejected requests,
  reusable by later public and admin catalog operations.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100% of active products appear exactly once in the catalog and 0
  inactive products appear, in automated checks.
- **SC-002**: The default listing returns products in case-insensitive
  alphabetical order in 100% of automated checks.
- **SC-003**: Consecutive pages return non-overlapping, correctly sized slices
  with identical totals in 100% of automated checks.
- **SC-004**: Each supported ordering returns the expected order in 100% of
  automated checks.
- **SC-005**: 100% of invalid page, size and ordering requests are rejected with
  the shared problem format and 0 product records.
- **SC-006**: An empty catalog and a page beyond the last page each return an
  empty list with zero or catalog-wide totals as appropriate in 100% of checks.
- **SC-007**: Every product entry exposes all required summary fields in 100% of
  automated checks.
- **SC-008**: A visitor without a token can complete a valid catalog request in
  100% of automated checks.

## Assumptions

- Product data and the database schema already exist from the persistence
  feature; this feature adds no new stored data.
- The catalog listing is public and requires no token; authentication applies to
  later admin operations.
- Page numbers are zero-based and page size defaults to 20 with a maximum of 100.
- The default ordering is case-insensitive alphabetical by name.
- Prices are amounts in ARS presented as decimal numbers; no currency attribute
  is added.
- Absent optional attributes and empty category or tag collections are valid and
  are reported as empty values.
- Search, filters, product detail, admin listing and writes are out of scope and
  are delivered by later features.
- No caching, conditional requests or custom metrics are added until measured
  need appears.

## Out of Scope

- Search, filters and ranges (later discovery feature).
- Product detail by slug.
- Admin listing, creation, update or archive.
- Authentication and authorization for public reads.
- Caching, ETag or conditional requests.
- Full-text ranking or fuzzy matching.
