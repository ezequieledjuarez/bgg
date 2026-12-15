# Implementation Plan: Products Contracts, Human API Docs and Observability

**Branch**: `006-products-contracts-observability` | **Date**: 2026-12-15 | **Spec**: `specs/006-products-contracts-observability/spec.md`

**Input**: Consolidate the products OpenAPI contract, publish human API documentation and prove health, metrics, OpenAPI and Swagger UI are available.

## Summary

Keep `bgg-platform/contracts/products.yaml` as the single authoritative API description, add a named field-error schema, write `bgg-platform/docs/api/products.md` from the contract, and add service tests that verify the runtime OpenAPI document exposes the same paths, operations and bearer security. Extend the existing observability test with Swagger UI. No product behaviour, schema or endpoint changes.

## Technical Context

**Language/Version**: Java 25  
**Primary Dependencies**: Quarkus 4.0.1, RESTEasy Reactive, SmallRye OpenAPI, SmallRye Health, Micrometer, Hibernate ORM Panache, Flyway, PostgreSQL  
**Storage**: PostgreSQL `bgg_products`; no schema change in this story  
**Testing**: JUnit 5, RestAssured, `@QuarkusTest`; Podman for Dev Services  
**Target Platform**: Linux container; local dev on `8080`  
**Project Type**: Single Quarkus service plus a shared platform repository  
**Performance Goals**: No runtime path changes; documentation and tests only  
**Constraints**: Podman only; no sibling-repository dependency in service tests; no production dependency for validation  
**Scale/Scope**: Seven products operations, one contract, one human guide, two test additions

## Constitution Check

- Contract-first: the contract remains authoritative; runtime output is verified against it.
- Controller -> service -> repository: no production code path changes.
- One database per service: unchanged.
- Flyway owns the schema: no migration.
- Testing: contract and observability checks are automated; contract linting is run explicitly.
- Security: admin bearer JWT and `catalog-admin` role remain unchanged.
- Ponytail: no new abstraction, dependency, config or endpoint; reuse the existing endpoint test.

**Result**: PASS.

## Project Structure

### Documentation (platform repository)

```text
bgg-platform/
├── contracts/products.yaml          # authoritative contract; add FieldError schema
└── docs/api/
    ├── README.md                    # mark products documentation available
    └── products.md                  # human API guide
```

### Source and tests (service repository)

```text
bgg/
├── src/test/java/org/ecommerce/bgg/
│   ├── PlatformEndpointsTest.java   # add Swagger UI assertion
│   └── contract/
│       └── ProductsOpenApiTest.java # runtime paths, operations and security
├── specs/006-products-contracts-observability/
│   ├── spec.md
│   ├── research.md
│   ├── plan.md
│   ├── quickstart.md
│   ├── tasks.md
│   └── checklists/requirements.md
└── AGENTS.md                        # point to this plan
```

**Structure Decision**: The contract and human documentation live in `bgg-platform`; all executable verification lives in `bgg`.

## Phase 0: Research

Completed in `research.md`. Decisions:

- The contract is authoritative.
- Contract linting is a platform step; service tests never read a sibling checkout.
- Runtime tests assert paths, operations and bearer security, not the full generated schema tree.
- Human documentation links to the contract.
- Swagger UI is added to the existing platform endpoint test.

## Phase 1: Design

1. Add a named `FieldError` schema and reference it from `ProblemDetail.errors`.
2. Write the human guide with sections for base URL, authentication, pagination, sorting, filters, public operations, admin operations, schemas, errors and observability.
3. Add `ProductsOpenApiTest` that requests `/q/openapi` as JSON and asserts:
   - all seven paths and operations exist;
   - `bearerAuth` is an HTTP bearer JWT scheme;
   - every admin operation requires `bearerAuth`;
   - public operations do not.
4. Add a Swagger UI assertion to `PlatformEndpointsTest`.
5. Run the OpenAPI validator, the full Maven test suite and a dev smoke check.

## Phase 2: Implementation

- Contract change is limited to the `FieldError` schema and its reference.
- Documentation change is limited to `docs/api/products.md` and the index status.
- Test change is limited to one new test class and one existing test method.
- No production code, migration or configuration change is expected.

## Phase 3: Verification

- `npx @redocly/cli lint contracts/products.yaml`
- `source ../bgg-platform/scripts/podman-env.sh && ./mvnw clean verify`
- Start the service with the platform `.env` and Podman environment; request health, metrics, OpenAPI and Swagger UI.
- Confirm the runtime document contains all seven operations.
- Update the story status, traceability and evidence; update the story index.

## Complexity Tracking

No constitution violations and no new complexity.
