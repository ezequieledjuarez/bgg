# Tasks: Admin Product Management

**Input**: `specs/005-admin-product-management/plan.md`, `spec.md`, `data-model.md`, `quickstart.md`
**Contract**: `../bgg-platform/contracts/products.yaml`

## Phase 1: Contract and Specification

- [x] T001 Extend `contracts/products.yaml` with admin paths, schemas, `bearerAuth`, `401`, `403` and `409` responses.
- [x] T002 Lint the contract with Redocly and confirm it is valid.
- [x] T003 Write the spec, research, data model, quickstart, plan and requirements checklist; point `.specify/feature.json` at this feature.

## Phase 2: Dependencies and Configuration

- [x] T004 Add `quarkus-oidc`, `quarkus-hibernate-validator` and test-scoped `quarkus-test-security`.
- [x] T005 Configure OIDC for dev/prod, disable it in tests, and declare the `bearerAuth` OpenAPI scheme.

## Phase 3: DTOs, Repository and Service

- [x] T006 Add `ProductCreateRequest`, `ProductUpdateRequest` and `ProductAdminResponse` with validation annotations.
- [x] T007 Add `ProductMapper.toAdmin` and fetch collections in `findById`.
- [x] T008 Add `findAdminPage`, `existsBySkuAndIdNot` and `existsBySlugAndIdNot` to the repository.
- [x] T009 Add `AdminProductService` and `AdminProductServiceImpl` with create, list, detail, update and archive.
- [x] T010 Add `AdminProductController` with `@RolesAllowed("catalog-admin")` and OpenAPI annotations.

## Phase 4: Tests

- [x] T011 Add `AdminProductControllerTest` for CRUD, archive/reactivation, validation, conflicts, `401` and `403`.
- [x] T012 Extend `ProductRepositoryTest` for the admin page and update-excluding uniqueness checks.
- [x] T013 Run `./mvnw clean test` with Podman and confirm all tests pass.

## Phase 5: Verification and Documentation

- [x] T014 Run `./mvnw verify` and confirm the build is green.
- [x] T015 Validate the dev flow with a real Keycloak token and seeded catalog.
- [x] T016 Update STORY-005 traceability, the story index and `bgg/AGENTS.md` plan pointer with evidence.

## Dependencies and order

- T001-T003 before T004-T010 (contract-first).
- T004-T005 before T010 and T013.
- T006-T010 before T011-T013.
- T014-T016 after implementation and tests.
