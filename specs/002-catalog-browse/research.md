# Research: Public Catalog Browse

## Decision: Parse pagination parameters as strings in the service

**Rationale**: The contract requires every invalid `page` or `size` — including
non-numeric input — to return `400 application/problem+json`. JAX-RS parameter
conversion failures default to a `404` response in Quarkus REST, which would
violate the contract. Accepting strings and parsing them in the service keeps
all validation in one place and produces consistent field-level errors.

**Alternatives considered**:
- Typed `int` parameters with `@Min`/`@Max`: simple, but non-numeric input is
  handled by the framework as a 404, with a different error body.
- A `@BeanParam` validation object: more classes and setters for three values;
  rejected as speculative for this size.

## Decision: Validate a fixed sort whitelist, then map to fixed JPQL

**Rationale**: `sort` is caller-controlled text. A whitelist in the service
rejects unknown values before the repository is called, and the repository
maps the validated value through a `switch` to a constant `order by` clause.
No caller text reaches the query string.

**Alternatives considered**:
- Pass `sort` into a dynamic query builder: unnecessary for four values.
- Accept case-insensitive or trimmed sort names: the contract enumerates exact
  values; silent normalization hides client bugs.

## Decision: Two-step page fetch (IDs, then join-fetched products)

**Rationale**: The summary includes two `@ElementCollection` sets. Lazily
loading them while mapping a page would issue one query per product per
collection (N+1) and can fail once the persistence context is closed. Fetching
the page of IDs first keeps `count()` and pagination exact; the second query
join-fetches categories and tags for only those IDs. Results are de-duplicated
and reordered by the ID list, so page order stays deterministic.

**Alternatives considered**:
- Lazy loading during mapping: simplest code, but N+1 and session-dependent.
- Join fetch with pagination in one query: Hibernate applies pagination in
  memory for collection fetches and can return duplicate rows.
- `@BatchSize` on the model: three queries and a Hibernate-specific annotation
  on the STORY-001 model; the two-step fetch keeps the model unchanged.

## Decision: RFC 7807 through a custom `ApiException` and mapper

**Rationale**: All validation failures share one body shape, and later catalog
endpoints can reuse it. The mapper sets `application/problem+json`, `status`
and a stable body with `type`, `title`, `status`, `detail`, `instance` and an
optional `errors` array.

**Alternatives considered**:
- Framework default validation responses: shape differs by failure type and
  would not match the contract.
- Returning `Response` with an error entity from the controller: mixes HTTP
  concerns into the controller and repeats the shape.

## Decision: Generic `PageResponse<T>`

**Rationale**: The page envelope is independent of the product summary and will
be reused by product detail lists and admin reads. A generic record keeps the
shape stable without new types per endpoint.

**Alternatives considered**:
- A product-specific page DTO: simpler today, but duplicates fields immediately
  in the next stories.

## Decision: No new dependency and no schema change

**Rationale**: Query parameter validation is explicit parsing, so
`quarkus-hibernate-validator` is not needed. The existing Flyway schema and
indexes cover the browse query. STORY-001 already created
`idx_product_lower_name`, `idx_product_price` and `idx_product_active`.

**Alternatives considered**:
- Adding the validator for annotations: unused dependency and still leaves the
  non-numeric conversion problem.
- Adding a `created_at` index for `newest`: no measurement yet; deferred with a
  ponytail marker.

## Decision: Seed controller tests through a committed transaction

**Rationale**: `@QuarkusTest` HTTP calls are handled on server threads, so a
`@TestTransaction` on the test method does not reliably expose uncommitted
products to the request. Tests seed and clean with
`QuarkusTransaction.requiringNew()` and assert through RestAssured, which
exercises the real serialization and error mapping.

**Alternatives considered**:
- Calling the service directly: skips the HTTP contract being delivered.
- Using the dev seed: the test profile intentionally has no sample data.

## Decision: Sort categories and tags before serialization

**Rationale**: Element collections have no stored order; sorting them makes the
response deterministic for clients and tests. Stored values remain
case-sensitive and trimmed.

**Alternatives considered**:
- Preserving database order: not stable across queries and indexes.

## Open questions

None.
