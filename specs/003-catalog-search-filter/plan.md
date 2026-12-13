# Implementation Plan: Public Catalog Search and Filters

**Branch**: `003-catalog-search-filter` | **Date**: 2026-12-13 | **Spec**: [spec.md](spec.md)
**Input**: Feature specification from `specs/003-catalog-search-filter/spec.md`

## Summary

Extend the existing public browse endpoint `GET /api/v1/products` with optional
`q`, `category`, `tag`, `language`, `minPrice`, `maxPrice`, `players` and `year`
filters that combine with AND over active products. The response shape,
pagination and ordering stay unchanged. Invalid values keep returning RFC 7807
`400` responses. The OpenAPI contract was extended in
`../bgg-platform/contracts/products.yaml` before this plan. No schema change and
no new runtime dependency are required.

## Technical Context

**Language/Version**: Java 25  
**Primary Dependencies**: Quarkus 4.0.1, `quarkus-rest`, `quarkus-rest-jackson`,
`quarkus-hibernate-orm-panache`, Flyway, `quarkus-smallrye-openapi` (existing
`pom.xml`)  
**Storage**: PostgreSQL `bgg_products`; read-only queries over the existing
`product`, `product_category` and `product_tag` tables  
**Testing**: JUnit 5 + RestAssured with `@QuarkusTest`; Dev Services PostgreSQL
through Podman  
**Target Platform**: Linux server (container), JVM mode  
**Project Type**: Single-module Quarkus web service  
**Performance Goals**: One filtered page of up to 100 products; existing indexes
on `active`, `lower(name)`, `publisher`, `price`, `language`,
`publication_year`; collection filters use `member of` subqueries so no row
multiplication or in-memory pagination  
**Constraints**: Public endpoint, no token; all filters AND-combined; stable
response shape; no N+1 loads; problem details for rejected input; caller text
never concatenated into JPQL  
**Scale/Scope**: Eight new query parameters, one internal filter record, one
repository signature change; no new DTOs, endpoints or dependencies

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Gate | Assessment |
| --- | --- |
| I. Service and data ownership | Reads only `bgg_products`; no shared model or DTO; the contract lives in `bgg-platform/contracts`. PASS |
| II. Layered architecture | `ProductController -> ProductService -> ProductRepository`; parsing and validation stay in the service, JPQL in the repository, mapping in `ProductMapper`; no writes, so no `@Transactional`. PASS |
| III. Contract-first, documented API | `contracts/products.yaml` was extended and linted before this plan; errors use `application/problem+json`. PASS |
| IV. Flyway-owned schema and simple data | No schema change; existing tables, element collections and indexes reused. PASS |
| V. Podman-only, observable and secure | Existing health, metrics and OpenAPI endpoints; public read requires no token; tests use Podman. PASS |
| VI. Spec-driven and minimal | Spec, contract, plan and tasks precede code; one endpoint, no speculative layers, dependencies or indexes. PASS |

No violations. Complexity Tracking is not needed.

## Project Structure

### Documentation (this feature)

```text
specs/003-catalog-search-filter/
├── plan.md              # This file
├── research.md          # Phase 0 output
├── data-model.md        # Phase 1 output
├── quickstart.md        # Phase 1 output
├── checklists/
│   └── requirements.md  # Spec quality checklist
└── tasks.md             # Created by /speckit.tasks
```

The cross-service contract is maintained in the platform repository at
`../bgg-platform/contracts/products.yaml`; this repository does not keep a copy.

### Source Code (repository root)

```text
src/main/java/org/ecommerce/bgg/
├── controller/
│   └── ProductController.java          # add filter query parameters
├── repository/
│   ├── ProductFilter.java              # new internal filter record
│   ├── ProductRepository.java          # findActivePage(filter, page, size, sort)
│   └── ProductRepositoryImpl.java      # compose predicates, count, paging
└── service/
    ├── ProductService.java             # extended browse signature
    └── ProductServiceImpl.java         # parse, validate and build the filter

src/test/java/org/ecommerce/bgg/
├── controller/
│   └── ProductControllerTest.java      # search, filter, error and edge tests
└── repository/
    └── ProductRepositoryTest.java      # filter query and count consistency
```

**Structure Decision**: Keep the existing packages. The controller only receives
raw query strings; the service trims, validates and builds an internal
`ProductFilter`; the repository composes a parameterized JPQL predicate and
returns the existing `PageResult<Product>`. No DTO or model changes are needed
because the response shape is unchanged.

## Phase 0: Outline & Research

See [research.md](research.md). Key decisions:

- Receive filter values as strings and parse them in the service so non-numeric
  input consistently returns `400` problem details rather than a framework
  conversion error.
- Compose one parameterized JPQL predicate from non-null filter fields, plus a
  fixed `order by` chosen from the existing sort whitelist; never concatenate
  caller text.
- Model category and tag membership with `:value member of p.categories/tags`
  instead of joins, so pagination and `count` stay exact without `distinct`.
- Escape `\`, `%` and `_` in the search term and use an explicit `escape '\'`
  clause so the term is a literal contains match.
- Trim text values, ignore blank ones and reject values above the schema lengths.
- Bound `year` to 1000 through the next calendar year, matching the product
  administration rule from STORY-005.
- Reuse the two-step page fetch for categories and tags and the generic
  `PageResponse<T>`.

## Phase 1: Design & Contracts

See [data-model.md](data-model.md) and [quickstart.md](quickstart.md).

The contract is `../bgg-platform/contracts/products.yaml` (OpenAPI 3.1,
`browseProducts`). It now documents the eight filter parameters, their lengths,
bounds and the `400` response. The schemas `ProductSummaryPage`,
`ProductSummary` and `ProblemDetail` are unchanged. The generated `/q/openapi`
remains the service's runtime description; STORY-006 reconciles it with the
static contract.

## Phase 2: Stop

Planning ends here. `/speckit.tasks` produces the ordered task list.

## Post-Design Constitution Check

Re-evaluated after the design above: all gates still pass. No new dependency,
no schema change, no cross-service model sharing, no write transaction and no
caller text in JPQL.

## Risks and Limits

- Contains search with leading wildcards cannot use the `lower(name)` index for
  large catalogs; add `pg_trgm` or full-text search only after measuring.
- Collection filters use correlated membership subqueries; acceptable at MVP
  scale with the existing collection tables and no measured need for a join
  rewrite.
- Only one category and one tag are supported per request.
- No caching or conditional requests; add after measuring catalog latency.
- The static contract is updated by hand until STORY-006 reconciles generated
  and static descriptions.

```text
// ponytail: contains search without pg_trgm, add when search latency or relevance is measured
// ponytail: one category and one tag per request, add repeated filters when discovery needs them
// ponytail: no caching or ETag, add when catalog latency or bandwidth is measured
```
