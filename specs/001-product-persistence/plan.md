# Implementation Plan: Product Catalog Persistence

**Branch**: `001-product-persistence` | **Date**: 2026-12-11 | **Spec**: [spec.md](spec.md)
**Input**: Feature specification from `/specs/001-product-persistence/spec.md`

## Summary

Add the product domain model and data-access behavior required by STORY-001 on
top of the existing Flyway-managed schema. The change introduces a `Product`
model backed by the `product`, `product_category` and `product_tag` tables, a
`ProductRepository` interface with a Panache implementation, and tests for
round-trip persistence, uniqueness/check constraints and the platform
observability baseline. No HTTP endpoint, service layer or contract is added in
this slice.

## Technical Context

**Language/Version**: Java 25  
**Primary Dependencies**: Quarkus 4.0.1, Hibernate ORM Panache, Flyway, SmallRye Health, SmallRye OpenAPI, Micrometer Prometheus, REST Assured, JUnit 5  
**Storage**: PostgreSQL 17; `dev` uses the compose PostgreSQL, `test` uses Quarkus Dev Services  
**Testing**: JUnit 5 with `@QuarkusTest`, REST Assured for endpoint checks, Podman socket via `scripts/podman-env.sh`  
**Target Platform**: Linux JVM service (containerized)  
**Project Type**: Single-module Quarkus web service  
**Performance Goals**: No new performance target; repository operations stay within the existing baseline  
**Constraints**: One database per service; no HTTP/auth/contract in this slice; dev and test datasources differ; schema owned by Flyway  
**Scale/Scope**: 49 development seed products; 3 persisted structures (`product`, `product_category`, `product_tag`)

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Gate | Result | Evidence |
| --- | --- | --- |
| I. Service and data ownership | PASS | Only the `bgg_products` database is touched; no shared model/DTO/contract. |
| II. Layered architecture | PASS | Adds `model/` and `repository/` only. No controller or service is needed because the slice is persistence-only; the repository implementation owns Panache. |
| III. Contract-first, documented API | PASS (N/A) | This feature exposes no HTTP interface. The products contract is created before the first HTTP story (STORY-002) and consolidated in STORY-006. |
| IV. Flyway-owned schema and simple data | PASS | `V1__create_product_catalog.sql` is the baseline; the model uses `PanacheEntityBase` with `@GeneratedValue(strategy = GenerationType.IDENTITY)`. No schema change is required. |
| V. Podman-only, observable and secure | PASS | Tests run through the Podman socket; health, metrics and OpenAPI already exist and are covered by a test. No identity data is stored. |
| VI. Spec-driven and minimal | PASS | Scope is the spec's remaining persistence slice; one round-trip plus constraint tests cover the new logic. |

Post-design re-check: PASS. Phase 1 introduces no new layer, dependency,
contract or schema migration beyond the baseline.

## Project Structure

### Documentation (this feature)

```text
specs/001-product-persistence/
├── plan.md              # This file
├── research.md          # Phase 0 output
├── data-model.md        # Phase 1 output
├── quickstart.md        # Phase 1 output
└── checklists/
    └── requirements.md  # Spec quality checklist
```

No `contracts/` directory is created: this slice has no external interface.

### Source Code (repository root)

```text
src/main/java/org/ecommerce/bgg/
├── model/
│   └── Product.java                   # new entity
└── repository/
    ├── ProductRepository.java         # new interface
    └── ProductRepositoryImpl.java     # new Panache implementation

src/main/resources/
├── application.properties             # existing datasource/Flyway config
└── db/
    ├── migration/V1__create_product_catalog.sql   # baseline schema
    └── dev/V900__seed_products.sql                # dev-only seed

src/test/java/org/ecommerce/bgg/
├── repository/
│   └── ProductRepositoryTest.java     # new
└── PlatformEndpointsTest.java         # new
```

**Structure Decision**: Single-module Quarkus service. New domain code lives in
`org.ecommerce.bgg.model` and `org.ecommerce.bgg.repository`, matching the
portfolio layout. The generated greeting scaffold was removed to keep template
code out of the service.

## Complexity Tracking

No constitution violations; no complexity to justify.
