# Research: Product Detail by Public Slug

## Decision: Reuse `findActiveBySlug` and fetch its collections

**Rationale**: STORY-001 already provides the exact active-slug lookup. The
detail mapper needs categories and tags, so the query uses
`left join fetch p.categories` and `left join fetch p.tags` with `distinct`.
This keeps one repository method and avoids a lazy-loading failure or an extra
query after the repository returns.

**Alternatives considered**:
- Keep the simple lookup and rely on an open request-scoped Hibernate session:
  fragile and can fail with `LazyInitializationException`.
- Fetch collections in the service: leaks persistence concerns into the service.
- Add a second repository method: duplicates the same lookup.

## Decision: Return a dedicated `ProductDetailResponse`

**Rationale**: The detail adds `description` and keeps the same public fields as
the summary. A separate record keeps the browse response stable and makes the
detail contract explicit.

**Alternatives considered**:
- Add `description` to `ProductSummaryResponse`: changes the browse payload for
  no browse requirement.
- Return the model: violates the layer boundary and exposes internal fields.

## Decision: Use the shared `ApiException` for both not-found cases

**Rationale**: Unknown and inactive products must be indistinguishable. The
service throws the same `404` problem for an empty repository result, and the
existing `ApiExceptionMapper` produces `application/problem+json` with
`type`, `title`, `status`, `detail` and `instance`.

**Alternatives considered**:
- Return `Optional` from the service and let the controller build a response:
  moves the not-found rule out of the service.
- Return `403` for inactive products: discloses that the slug exists.

## Decision: No schema, dependency or cache change

**Rationale**: The unique `slug` index from STORY-001 supports the lookup. The
response is a projection of existing data. Caching, slug history and redirects
are explicitly out of scope and have no measured need.

**Alternatives considered**:
- Add a detail cache: no latency measurement and invalidation complexity.
- Add slug aliases: a schema change for a behavior not requested.
- Add a new dependency: no new capability is needed.

## Decision: Test through HTTP plus the existing repository test

**Rationale**: Controller tests exercise path routing, the `404` problem mapping
and JSON shape. The existing repository test proves the active lookup still
works after the fetch change. This is the smallest coverage that protects the
new behavior.

**Alternatives considered**:
- Service-only tests: skip routing, problem content type and serialization.
- Controller-only tests: do not pin the collection fetch behavior.

## Open questions

None.
