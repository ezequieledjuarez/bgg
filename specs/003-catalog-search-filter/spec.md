# Feature Specification: Public Catalog Search and Filters

**Feature Branch**: `003-catalog-search-filter`  
**Created**: 2026-12-13  
**Status**: Draft  
**Input**: User description: "Public catalog search and filters by query, category, tag, language, price range, player count and year."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Find a game by name or publisher (Priority: P1)

A visitor types what they remember about a game, such as part of its name or its
publisher, and sees only the active games that contain that text.

**Why this priority**: Search is the fastest path from a vague memory to a
relevant product and is the core of catalog discovery.

**Independent Test**: Store active and inactive products with different names and
publishers, search by a name fragment and by a publisher fragment in mixed case,
and confirm only matching active products are returned.

**Acceptance Scenarios**:

1. **Given** active products named "Catan" and "Azul", **When** the visitor
   searches `catan`, **Then** only products whose name contains "catan"
   case-insensitively are returned.
2. **Given** a product published by "Kosmos", **When** the visitor searches
   `kosmos`, **Then** that product is returned.
3. **Given** an inactive product matching the search, **When** the visitor
   searches, **Then** the inactive product never appears.

---

### User Story 2 - Narrow by category, tag or language (Priority: P2)

A visitor who knows the kind of game they want filters the catalog by one
category, one tag or a language.

**Why this priority**: Classification filters turn a long list into a relevant
shortlist and build directly on browse.

**Independent Test**: Store products with different categories, tags and
languages, request one filter at a time, and confirm only products carrying that
classification are returned.

**Acceptance Scenarios**:

1. **Given** products with different categories, **When** the visitor filters by
   `category=estrategia`, **Then** only products containing that category are
   returned.
2. **Given** products with different tags, **When** the visitor filters by
   `tag=clasico`, **Then** only products containing that tag are returned.
3. **Given** products in different languages, **When** the visitor filters by
   `language=es`, **Then** only products in that language are returned.

---

### User Story 3 - Filter by price, player count and year (Priority: P2)

A visitor sets a price range, a player count or a publication year and sees only
the active games that fit.

**Why this priority**: These are the practical constraints shoppers use to pick
a game for a group and a budget.

**Independent Test**: Store products with different prices, player ranges and
years, request each filter, and confirm the inclusive boundaries and range
matching behave as described.

**Acceptance Scenarios**:

1. **Given** products with different prices, **When** the visitor requests
   `minPrice=20&maxPrice=40`, **Then** products priced exactly 20 and 40 are
   included.
2. **Given** products with different player ranges, **When** the visitor
   requests `players=4`, **Then** only products whose minimum is at most 4 and
   whose maximum is at least 4 are returned.
3. **Given** products from different years, **When** the visitor filters by
   `year=1995`, **Then** only products published in 1995 are returned.

---

### User Story 4 - Reject invalid filter values (Priority: P2)

A client sends a non-numeric price, an impossible player count, an inverted
range or an out-of-range year and receives a clear error instead of misleading
results.

**Why this priority**: Public input must not produce confusing results or
unbounded queries, and the shared error shape is reused by later features.

**Independent Test**: Send each invalid filter value and confirm a client error
in the shared problem format with the offending field and no product data.

**Acceptance Scenarios**:

1. **Given** a non-numeric price, **When** the visitor submits it, **Then** the
   response is a client error in the shared problem format.
2. **Given** `minPrice` greater than `maxPrice`, **When** the visitor submits it,
   **Then** the response is a client error in the shared problem format.
3. **Given** a player count below 1 or a year outside the plausible range,
   **When** the visitor submits it, **Then** the response is a client error in
   the shared problem format.

---

### Edge Cases

- All filters are absent or blank: the request behaves exactly like a plain
  browse request.
- A filter matches no active product: the response succeeds with an empty
  content list and zero matching totals.
- A filter matches only inactive products: the public result is empty.
- A search term includes `%` or `_`: those characters are matched literally, not
  as wildcards.
- A search term, category, tag or language exceeds its maximum length: rejected
  as invalid.
- The price range has only a minimum or only a maximum: the open side is
  unbounded.
- The minimum price equals the maximum price: products at that price are
  included.
- A product has no minimum or maximum players: it never matches a player-count
  filter.
- Several filters are combined: all must match and pagination totals reflect the
  filtered set.
- Filter values are trimmed and blank values are ignored.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The filtered catalog MUST remain public and require no
  authentication.
- **FR-002**: Search and filters MUST apply only to active products and MUST
  never expose inactive products.
- **FR-003**: A search term MUST match products whose name or publisher contains
  the term, case-insensitively; it MUST be trimmed, blank terms MUST be ignored,
  and it MUST be limited to 200 characters.
- **FR-004**: The catalog MUST support one exact category (up to 80 characters)
  and one exact tag (up to 60 characters) per request.
- **FR-005**: The catalog MUST support one exact language (up to 40 characters)
  per request.
- **FR-006**: The catalog MUST support optional inclusive minimum and maximum
  prices, each zero or greater, with the minimum not above the maximum.
- **FR-007**: The catalog MUST support an optional player count greater than zero
  and match products whose minimum is at most that count and whose maximum is at
  least that count.
- **FR-008**: The catalog MUST support an optional exact publication year between
  1000 and the next calendar year.
- **FR-009**: All provided filters MUST combine with AND semantics.
- **FR-010**: Pagination, ordering and response fields MUST follow the rules
  already established for catalog browse.
- **FR-011**: Invalid numeric values, inverted price ranges, out-of-range player
  counts or years, and over-long text values MUST be rejected with a client
  error in the shared problem format that names the offending field.
- **FR-012**: A rejected request MUST NOT return product data.
- **FR-013**: A request matching no products MUST succeed with an empty content
  list and consistent totals.
- **FR-014**: The additional query parameters MUST be documented in the service's
  public API description.

### Key Entities *(include if data involved)*

- **Catalog filter**: The set of optional search and narrowing criteria supplied
  by a visitor on one request.
- **Filtered catalog page**: The active products matching every supplied
  criterion, sliced by the existing pagination rules with matching totals.
- **Problem detail**: The shared error representation used for rejected filter
  values.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100% of products matching a name or publisher search term are
  returned and 0 non-matching or inactive products are returned, in automated
  checks.
- **SC-002**: 100% of category, tag and language filters return only products
  carrying that exact classification in automated checks.
- **SC-003**: Inclusive price boundaries, player-count range matching and exact
  year matching are correct in 100% of automated checks.
- **SC-004**: 100% of invalid filter requests are rejected with the shared
  problem format and 0 product records.
- **SC-005**: Combined filters return only products satisfying every criterion
  and report totals for the filtered set in 100% of automated checks.
- **SC-006**: A filter matching nothing returns an empty list with zero totals in
  100% of automated checks.

## Assumptions

- Search is a simple contains match, not tokenized full-text search, ranking or
  fuzzy matching.
- Exactly one category and one tag are accepted per request in this feature.
- Categories, tags and languages are compared as stored, after trimming the
  request value.
- A player count means one number that must fall inside the product's player
  range.
- The publication-year upper bound follows the same plausible range used by
  product administration.
- The product schema and browse endpoint already exist; this feature adds no
  stored data and no new endpoint.

## Out of Scope

- Multiple categories or tags in one request.
- Duration, weight or stock range filters.
- Fuzzy matching, relevance ranking or typo tolerance.
- Full-text or trigram indexes.
- Saved searches or search history.
- Product detail, admin listing and writes.
