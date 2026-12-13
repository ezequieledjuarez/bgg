# Implementation Plan: Public Catalog Browse

**Branch**: `002-catalog-browse` | **Date**: 2026-12-13 | **Spec**: [spec.md](spec.md)
**Input**: Feature specification from `specs/002-catalog-browse/spec.md`

## Summary

Add the first public read path to `bgg`: `GET /api/v1/products` returns a page
of active products with a summary shape, deterministic ordering (`name`,
`price_asc`, `price_desc`, `newest`) and RFC 7807 errors for invalid page, size
or sort values. The OpenAPI contract already exists at
`../bgg-platform/contracts/products.yaml`. No schema change and no new runtime
dependency are required.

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
**Performance Goals**: One page of up to 100 products; bounded page size and
indexed ordering columns; no caching in this story  
**Constraints**: Public endpoint, no token; stable response shape; no N+1
collection loads; problem details for all rejected input  
**Scale/Scope**: One controller, one service, four DTOs/records, one mapper, two
error classes; one controller test class

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Gate | Assessment |
| --- | --- |
| I. Service and data ownership | Reads only `bgg_products`; no shared model or DTO; the contract lives in `bgg-platform/contracts`. PASS |
| II. Layered architecture | `ProductController -> ProductService -> ProductRepository`; no Panache outside the repository; mapping only in `ProductMapper`; no writes, so no `@Transactional`. PASS |
| III. Contract-first, documented API | `contracts/products.yaml` was created and linted before this plan. Errors use `application/problem+json`. PASS |
| IV. Flyway-owned schema and simple data | No schema change; existing Flyway migrations and indexes reused. PASS |
| V. Podman-only, observable and secure | Existing health, metrics and OpenAPI endpoints; public read requires no token; tests use Podman. PASS |
| VI. Spec-driven and minimal | Spec, contract, plan and tasks precede code; one endpoint, no speculative layers or dependencies. PASS |

No violations. Complexity Tracking is not needed.

## Project Structure

### Documentation (this feature)

```text
specs/002-catalog-browse/
├── plan.md              # This file
├── research.md          # Phase 0 output
├── data-model.md        # Phase 1 output
├── quickstart.md        # Phase 1 output
└── tasks.md             # Created by /speckit.tasks
```

The cross-service contract is maintained in the platform repository at
`../bgg-platform/contracts/products.yaml`; this repository does not keep a copy.

### Source Code (repository root)

```text
src/main/java/org/ecommerce/bgg/
├── controller/
│   └── ProductController.java          # new
├── dto/
│   ├── PageResponse.java               # new generic page envelope
│   ├── ProblemDetailResponse.java      # new RFC 7807 body
│   ├── ProductSummaryResponse.java     # new public product summary
│   └── FieldViolation.java             # new field-level error entry
├── exception/
│   ├── ApiException.java               # new validation error type
│   └── ApiExceptionMapper.java         # new problem+json mapper
├── mapper/
│   └── ProductMapper.java              # new model -> summary mapping
├── model/
│   └── Product.java                    # existing
├── repository/
│   ├── PageResult.java                 # new internal page result
│   ├── ProductRepository.java          # add findActivePage
│   └── ProductRepositoryImpl.java      # implement paging and fetch
└── service/
    ├── ProductService.java             # new
    └── ProductServiceImpl.java         # new

src/test/java/org/ecommerce/bgg/
└── controller/
    └── ProductControllerTest.java      # new
```

**Structure Decision**: Keep the single-module service layout from STORY-001 and
place each concern in its existing package. The controller returns DTOs only;
the service owns validation and orchestration; the repository owns JPQL and
paging and returns an internal `PageResult<Product>`.

## Phase 0: Outline & Research

See [research.md](research.md). Key decisions:

- Parse `page` and `size` as strings in the service so every invalid value,
  including non-numeric input, produces a 400 problem response instead of the
  JAX-RS conversion failure default.
- Validate a fixed sort whitelist in the service and map it to a fixed JPQL
  order clause in the repository; never concatenate caller text into the query.
- Fetch the page IDs first, then fetch those products with their categories and
  tags join-fetched, preserving the ID order. This avoids detached lazy
  collections and N+1 loads while keeping pagination correct.
- Build RFC 7807 bodies in an `ExceptionMapper`; reuse the same shape later.
- Keep `PageResponse<T>` generic so detail and admin reads can reuse it.

## Phase 1: Design & Contracts

See [data-model.md](data-model.md) and [quickstart.md](quickstart.md).

The contract is `../bgg-platform/contracts/products.yaml` (OpenAPI 3.1,
`browseProducts`). It defines the query parameters, the
`ProductSummaryPage`/`ProductSummary` schemas and the shared `ProblemDetail`
schema. The generated `/q/openapi` remains the service's runtime description;
STORY-006 reconciles it with the static contract.

## Phase 2: Stop

Planning ends here. `/speckit.tasks` produces the ordered task list.

## Post-Design Constitution Check

Re-evaluated after the design above: all gates still pass. No new dependency,
no schema change, no cross-service model sharing, and no write transaction.

## Risks and Limits

- `newest` ordering has no dedicated `created_at` index; the MVP sorts on the
  indexed page query. Add an index only after measuring.
- `q` and filters are out of scope for this story; the query stays simple.
- No caching or conditional requests; add after measuring catalog latency.
- The static contract is updated by hand until STORY-006 reconciles generated
  and static descriptions.

```text
// ponytail: no caching or ETag, add when catalog latency or bandwidth is measured
// ponytail: no created_at index for newest, add when sort latency is measured
```
