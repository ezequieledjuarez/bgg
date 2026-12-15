# Implementation Plan: Product Detail by Public Slug

**Branch**: `004-product-detail` | **Date**: 2026-12-14 | **Spec**: [spec.md](spec.md)
**Input**: Feature specification from `specs/004-product-detail/spec.md`

## Summary

Add the public `GET /api/v1/products/{slug}` endpoint. The service looks up one
active product by its exact slug, maps it to a new `ProductDetailResponse`, and
returns the same RFC 7807 `404` problem for unknown and inactive products. The
existing `ProductRepository.findActiveBySlug` is reused with a fetch of its
categories and tags so the response can be mapped without lazy-loading outside a
session. The OpenAPI contract was extended in
`../bgg-platform/contracts/products.yaml` before this plan. No schema change and
no new runtime dependency are required.

## Technical Context

**Language/Version**: Java 25  
**Primary Dependencies**: Quarkus 4.0.1, `quarkus-rest`, `quarkus-rest-jackson`,
`quarkus-hibernate-orm-panache`, Flyway, `quarkus-smallrye-openapi` (existing
`pom.xml`)  
**Storage**: PostgreSQL `bgg_products`; read-only lookup over the existing
`product`, `product_category` and `product_tag` tables  
**Testing**: JUnit 5 + RestAssured with `@QuarkusTest`; Dev Services PostgreSQL
through Podman  
**Target Platform**: Linux server (container), JVM mode  
**Project Type**: Single-module Quarkus web service  
**Performance Goals**: One indexed slug lookup per detail request; one query
with collections fetched; no N+1 loads  
**Constraints**: Public endpoint, no token; exact slug match; only active
products; shared not-found problem; response excludes SKU, active flag and
timestamps  
**Scale/Scope**: One new endpoint, one response DTO, one mapper method, one
service method and one repository fetch change; no migration

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Gate | Assessment |
| --- | --- |
| I. Service and data ownership | Reads only `bgg_products`; no shared model or DTO; the contract lives in `bgg-platform/contracts`. PASS |
| II. Layered architecture | `ProductController -> ProductService -> ProductRepository`; the controller receives the slug, the service maps absence to `404`, the repository owns the lookup, and `ProductMapper` converts the model to a DTO. PASS |
| III. Contract-first, documented API | `contracts/products.yaml` v0.3.0 was extended and linted before implementation; the not-found response uses `application/problem+json`. PASS |
| IV. Flyway-owned schema and simple data | No schema change; the unique `slug` index and existing collection tables are reused. PASS |
| V. Podman-only, observable and secure | Existing health, metrics and OpenAPI endpoints; public read requires no token; tests use Podman. PASS |
| VI. Spec-driven and minimal | Spec, contract, plan and tasks precede code; one endpoint, one DTO and no speculative layers. PASS |

No violations. Complexity Tracking is not needed.

## Project Structure

### Documentation (this feature)

```text
specs/004-product-detail/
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
│   └── ProductController.java          # add GET /{slug}
├── dto/
│   └── ProductDetailResponse.java      # new public detail record
├── mapper/
│   └── ProductMapper.java               # add toDetail(Product)
├── repository/
│   ├── ProductRepository.java           # existing findActiveBySlug
│   └── ProductRepositoryImpl.java       # fetch categories and tags
└── service/
    ├── ProductService.java              # add findPublicBySlug
    └── ProductServiceImpl.java          # map absence to 404

src/test/java/org/ecommerce/bgg/
├── controller/
│   └── ProductControllerTest.java       # detail success, unknown and inactive
└── repository/
    └── ProductRepositoryTest.java       # active slug lookup with collections
```

**Structure Decision**: Keep the existing packages and layers. The controller
only knows the service and DTOs; the service uses the existing repository and
mapper; the repository owns the Panache query. No new layer or dependency is
needed.

## Phase 0: Outline & Research

See [research.md](research.md). Key decisions:

- Use the existing `findActiveBySlug` repository method and make it fetch
  categories and tags so the mapper never depends on an open lazy session.
- Return a dedicated `ProductDetailResponse` instead of extending the summary,
  because the detail adds `description` and the summary must stay unchanged.
- Treat an absent or inactive product identically with `ApiException(404, ...)`
  and the existing problem mapper.
- Do not add slug history, redirects or caching in this story.

## Phase 1: Design & Contracts

See [data-model.md](data-model.md) and [quickstart.md](quickstart.md).

The contract is `../bgg-platform/contracts/products.yaml` (OpenAPI 3.1,
`getProductBySlug`). It documents the path parameter, the `ProductDetail`
schema, the `200` response and the `404` problem response. The generated
`/q/openapi` remains the service's runtime description; STORY-006 reconciles it
with the static contract.

## Phase 2: Stop

Planning ends here. `/speckit.tasks` produces the ordered task list.

## Post-Design Constitution Check

Re-evaluated after the design above: all gates still pass. No new dependency,
no schema change, no cross-service model sharing, no write transaction and no
caller text in JPQL.

## Risks and Limits

- Slugs are immutable in the MVP; a renamed slug makes old links return `404`
  until redirects exist.
- The detail fetches categories and tags eagerly for one product. This is the
  smallest way to avoid lazy-loading failures and N+1 queries.
- No cache or ETag; add only after catalog read latency is measured.
- The static contract is updated by hand until STORY-006 reconciles generated
  and static descriptions.

```text
// ponytail: no slug history or redirects, add when products are renamed in production
// ponytail: no detail caching, add when catalog read latency is measured
```
