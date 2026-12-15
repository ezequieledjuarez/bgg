# Research: Public Catalog Search and Filters

## Decision: Receive filter values as strings and parse them in the service

**Rationale**: The contract requires every invalid numeric filter to return
`400 application/problem+json` with the offending field. JAX-RS conversion
failures default to a `404` response in Quarkus REST, which would violate the
contract. Strings keep parsing and validation in one place and reuse the
`ApiException`/`ApiExceptionMapper` shape from browse.

**Alternatives considered**:
- Typed `BigDecimal`/`Integer` parameters with Bean Validation: non-numeric
  input is handled by the framework with a different body.
- A `@BeanParam` request object: more classes for eight optional values; the
  existing string parameters are the smallest change.

## Decision: Compose one parameterized predicate from non-null filter fields

**Rationale**: Every filter is optional and combines with AND. The service
normalizes blank text to `null`, and the repository appends a fixed JPQL
fragment plus a named parameter for each non-null field. Caller text never
reaches the query string, and one code path serves browse and filtered browse.

**Alternatives considered**:
- Eight repository methods: duplicates paging, counting and fetch logic.
- A criteria API builder: more code for a fixed set of filters.

## Decision: Collection filters use `member of`, not joins

**Rationale**: `:category member of p.categories` and `:tag member of p.tags`
express the predicate as a membership subquery. There is no row multiplication,
so `count` and pagination stay exact without `distinct`, and the repository keeps
the two-step fetch for response collections.

**Alternatives considered**:
- `join p.categories c where c = :category`: requires `distinct` and can disturb
  pagination or counts when both collections are joined.
- `exists` subqueries with collection paths: equivalent, but more verbose HQL.

## Decision: Escape LIKE wildcards and use an explicit escape character

**Rationale**: `%` and `_` are valid characters in product names and search
terms. The repository escapes `\`, `%` and `_`, wraps the term in `%...%` and
adds `escape '\'`, so the term is a literal contains match. Search is
case-insensitive through `lower(name)` and `lower(publisher)`.

**Alternatives considered**:
- Passing the term as-is: `%` and `_` would act as wildcards and return
  misleading results.
- Normalizing case in the database with `citext`: a schema change not needed for
  this feature.

## Decision: Trim text and reject values above schema lengths

**Rationale**: Values are trimmed before blank-to-null normalization, so
accidental padding does not change results. Length limits mirror the stored
columns (`q` 200, `category` 80, `tag` 60, `language` 40) and return a field
error instead of a database failure or silent truncation.

**Alternatives considered**:
- Silent truncation: hides client bugs and can broaden a filter.
- No length check: lets invalid input reach the database.

## Decision: Bound the year filter to the administration range

**Rationale**: STORY-005 defines a plausible publication year as `>= 1000` and
`<= current year + 1`. The filter uses the same rule so search and admin accept
the same domain values and reject the same impossible ones. The contract
documents the lower bound and the dynamic upper bound in prose.

**Alternatives considered**:
- Accept any positive integer: a `year=99999` request would silently return an
  empty page instead of a clear error.
- A fixed upper bound in the contract: would drift every year.

## Decision: No new dependency, schema change or index

**Rationale**: Parsing is explicit, so Bean Validation is not needed. The
existing schema and indexes cover equality and range filters. The story
explicitly defers `pg_trgm`, full-text indexes and duration/weight filters.

**Alternatives considered**:
- Adding `quarkus-hibernate-validator`: unused dependency and still leaves the
  non-numeric conversion problem.
- Adding a trigram index now: no measured latency need.

## Decision: Test through HTTP plus focused repository checks

**Rationale**: Controller tests exercise parameter parsing, error mapping and
serialization through the real endpoint. Repository tests assert the composed
query returns the expected IDs, that collection filters do not duplicate rows
and that filtered totals match the page.

**Alternatives considered**:
- Service-only tests: skip the HTTP contract being delivered.
- Controller-only tests: do not pin the count/pagination behavior of the
  composed query.

## Open questions

None.
