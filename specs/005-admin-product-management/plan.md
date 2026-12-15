# Implementation Plan: Admin Product Management

**Branch**: `005-admin-product-management` | **Date**: 2026-12-14 | **Spec**: [spec.md](spec.md)
**Input**: Feature specification from `specs/005-admin-product-management/spec.md`

## Summary

Add a protected `/api/v1/admin/products` API for creating, reading, listing,
updating and archiving products. `bgg` becomes an OIDC resource server and
requires the Keycloak realm role `catalog-admin`. The admin list includes
inactive products. Archive sets `active=false`; update with `active=true`
reactivates. The existing `Product` model, Flyway schema and unique indexes are
reused. No migration is needed.

## Technical Context

**Language/Version**: Java 25  
**Primary Dependencies**: Quarkus 4.0.1, `quarkus-rest`,
`quarkus-rest-jackson`, `quarkus-hibernate-orm-panache`, `quarkus-flyway`,
`quarkus-smallrye-openapi`, plus new `quarkus-oidc`,
`quarkus-hibernate-validator` and test-scoped `quarkus-test-security`  
**Storage**: PostgreSQL `bgg_products`; existing `product`, `product_category`
and `product_tag` tables  
**Testing**: JUnit 5, RestAssured `@QuarkusTest`, `@TestSecurity`; Dev Services
PostgreSQL through Podman  
**Target Platform**: Linux container, JVM mode  
**Project Type**: Single-module Quarkus web service  
**Performance Goals**: Indexed uniqueness checks and ID lookups; admin list uses
one count plus one page query plus one collection fetch  
**Constraints**: Keycloak owns identity; no local users or admin flags; archive
is soft; no hard delete; last-write-wins updates  
**Scale/Scope**: One controller, one service, five endpoints, three request or
response records, repository additions, one OpenAPI security declaration and
controller/repository tests

## Constitution Check

| Gate | Assessment |
| --- | --- |
| I. Service and data ownership | Only `bgg_products` is touched; no shared model or DTO. PASS |
| II. Layered architecture | `AdminProductController -> AdminProductService -> ProductRepository`; mapper converts the model. PASS |
| III. Contract-first, documented API | `contracts/products.yaml` is extended and linted before implementation; admin operations use `bearerAuth`. PASS |
| IV. Flyway-owned schema and simple data | No schema change; existing constraints are reused. PASS |
| V. Podman-only, observable and secure | Existing health, metrics and OpenAPI; OIDC resource server; no secrets committed. PASS |
| VI. Spec-driven and minimal | Spec, contract, plan and tasks precede code; no local admin table, audit log or optimistic locking. PASS |

No violations. Complexity Tracking is not needed.

## Project Structure

```text
specs/005-admin-product-management/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── checklists/
│   └── requirements.md
└── tasks.md

src/main/java/org/ecommerce/bgg/
├── config/ProductsApplication.java           # bearerAuth security scheme and API info
├── controller/AdminProductController.java    # protected admin API
├── dto/ProductAdminResponse.java
├── dto/ProductCreateRequest.java
├── dto/ProductUpdateRequest.java
├── mapper/ProductMapper.java                 # add toAdmin
├── repository/ProductRepository.java         # admin page and uniqueness checks
├── repository/ProductRepositoryImpl.java     # admin queries and collection fetch
├── service/AdminProductService.java
└── service/AdminProductServiceImpl.java

src/test/java/org/ecommerce/bgg/
├── controller/AdminProductControllerTest.java
└── repository/ProductRepositoryTest.java
```

**Structure Decision**: Keep the existing layers and packages. The controller
only knows the service, DTOs and `@RolesAllowed`; the service performs validation,
cross-field checks and orchestration; the repository owns Panache queries.

## Phase 0: Research

See [research.md](research.md). Key decisions: OIDC resource server with realm
role mapping, explicit `Validator` usage for problem-detail errors, service-first
uniqueness checks backed by database constraints, two-step admin page fetch, and
soft archive.

## Phase 1: Design

See [data-model.md](data-model.md) and [quickstart.md](quickstart.md). The
contract is `../bgg-platform/contracts/products.yaml` (OpenAPI 3.1). It documents
the five admin operations, request schemas, admin page, `bearerAuth`, and `400`,
`401`, `403`, `404` and `409` problem responses.

## Phase 2: Stop

Planning ends here. `/speckit.tasks` produces the ordered task list.

## Post-Design Constitution Check

All gates still pass: no new storage, no cross-service model sharing, no hard
delete, no caller text in JPQL, and no secrets in the repository.

## Risks and Limits

- Concurrent admin edits are last-write-wins by design.
- Real Keycloak integration is manual; automated tests exercise authorization
  with `@TestSecurity`.
- The dev realm and credentials are local-only.

```text
// ponytail: no optimistic locking, add when concurrent admin edits become real
// ponytail: no audit log, add when regulatory or operational traceability requires it
// ponytail: no real Keycloak integration test in CI, add when auth regressions justify a containerized IdP test
```
