# Tasks: Product Catalog Persistence

**Input**: Design documents from `/specs/001-product-persistence/`
**Prerequisites**: plan.md, spec.md, research.md, data-model.md, quickstart.md

**Tests**: Included because STORY-001 explicitly requires repository and platform endpoint tests.

**Organization**: Tasks are grouped by user story. The service baseline (Flyway schema, datasource, health/metrics/OpenAPI, dev seed) already exists, so the only new code is the `Product` model, the repository and tests.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (US1, US2, US3)
- Include exact file paths in descriptions

## Phase 1: Setup (Baseline Verification)

**Purpose**: Confirm the existing baseline is green before adding the product domain.

- [x] T001 Run the existing test suite and confirm it passes on `main` state: `source ../bgg-platform/scripts/podman-env.sh && ./mvnw test` (baseline before the product slice; build config in `pom.xml`)
- [x] T002 [P] Review the baseline schema and datasource configuration in `src/main/resources/db/migration/V1__create_product_catalog.sql` and `src/main/resources/application.properties` to confirm `dev` uses compose and `test` uses Dev Services

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Shared infrastructure required before the product domain.

**Checkpoint**: No new foundational work is required. The Flyway-managed schema, datasource profiles, health, metrics, OpenAPI and dev-only seed already exist from the baseline.

---

## Phase 3: User Story 1 - Persist a complete product record (Priority: P1) 🎯 MVP

**Goal**: Store and reload a product with all scalar fields, categories, tags and lifecycle timestamps.

**Independent Test**: Save a fully populated product with several categories and tags, reload it by id, and verify every value is preserved. Then verify retrieval by active slug, inactive retrieval by id, and SKU/slug existence checks.

### Implementation for User Story 1

- [x] T003 [P] [US1] Create the `Product` entity in `src/main/java/org/ecommerce/bgg/model/Product.java` with `PanacheEntityBase`, explicit `@Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id`, scalar fields from `data-model.md`, `Set<String>` `categories` and `tags` element collections mapped to `product_category` and `product_tag`, and `@PrePersist`/`@PreUpdate` timestamp callbacks
- [x] T004 [P] [US1] Create the `ProductRepository` interface in `src/main/java/org/ecommerce/bgg/repository/ProductRepository.java` with `save`, `findById`, `findActiveBySlug`, `existsBySku` and `existsBySlug`
- [x] T005 [US1] Implement `ProductRepositoryImpl` in `src/main/java/org/ecommerce/bgg/repository/ProductRepositoryImpl.java` as `@ApplicationScoped`, using Panache `persist`/`merge`, `findByIdOptional`, an active-slug filter and `count` for existence checks (depends on T003, T004)
- [x] T006 [US1] Add round-trip tests in `src/test/java/org/ecommerce/bgg/repository/ProductRepositoryTest.java` with `@QuarkusTest` and `@TestTransaction`: all scalar fields, multiple categories and tags, inactive product retrieval by id, active-slug lookup and SKU/slug existence checks
- [x] T007 [US1] Run `source ../bgg-platform/scripts/podman-env.sh && ./mvnw test -Dtest=ProductRepositoryTest` and fix failures before moving on

**Checkpoint**: User Story 1 is independently functional and testable.

---

## Phase 4: User Story 2 - Reject invalid catalog data (Priority: P2)

**Goal**: Reject duplicate identity and out-of-range values, leaving no partial records.

**Independent Test**: Attempt duplicate SKU, duplicate slug, negative price, negative stock, non-positive weight, non-positive player counts/time and `minPlayers > maxPlayers`; each save is rejected and the catalog is unchanged.

### Implementation for User Story 2

- [x] T008 [US2] Add uniqueness and check-constraint tests to `src/test/java/org/ecommerce/bgg/repository/ProductRepositoryTest.java`: duplicate SKU, duplicate slug, negative price, negative stock, zero/negative weight, zero/negative player counts, zero/negative playing time and `minPlayers > maxPlayers`; flush to force database checks and assert rejection (depends on T006)
- [x] T009 [US2] Verify each rejected save leaves no partial product, category or tag row and adjust `src/main/java/org/ecommerce/bgg/model/Product.java` or `src/main/java/org/ecommerce/bgg/repository/ProductRepositoryImpl.java` only if the test exposes a gap
- [x] T010 [US2] Run `source ../bgg-platform/scripts/podman-env.sh && ./mvnw test -Dtest=ProductRepositoryTest` and confirm all uniqueness and constraint tests pass

**Checkpoint**: User Stories 1 and 2 both pass independently.

---

## Phase 5: User Story 3 - Confirm the service is ready (Priority: P3)

**Goal**: Verify health, metrics and OpenAPI are available for operators.

**Independent Test**: Request `/q/health`, `/q/metrics` and `/q/openapi`; each returns `200`.

### Implementation for User Story 3

- [x] T011 [P] [US3] Create `src/test/java/org/ecommerce/bgg/PlatformEndpointsTest.java` with `@QuarkusTest` and REST Assured checks for `/q/health`, `/q/metrics` and `/q/openapi` returning `200`
- [x] T012 [US3] Run `source ../bgg-platform/scripts/podman-env.sh && ./mvnw test -Dtest=PlatformEndpointsTest` and confirm all three endpoints pass

**Checkpoint**: Operability baseline is verified.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Validate the whole feature and close traceability.

- [x] T013 [P] Run the full suite `source ../bgg-platform/scripts/podman-env.sh && ./mvnw test` and fix any regression in `src/main/java/org/ecommerce/bgg/` or `src/test/java/org/ecommerce/bgg/`
- [x] T014 [P] Validate the commands in `specs/001-product-persistence/quickstart.md` against the dev compose database, including the 49-product / 61-category seed counts, and confirm the test profile loads no seed data
- [x] T015 Update `bgg-platform/docs/stories/001-catalog-persistence.md` traceability with the tasks file, test evidence and final status, and update the story index in `bgg-platform/docs/stories/README.md`

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies; run before code changes.
- **Foundational (Phase 2)**: No new work; baseline is already in place.
- **User Story 1 (Phase 3)**: Depends on Setup.
- **User Story 2 (Phase 4)**: Depends on User Story 1 (shares the model, repository and test file).
- **User Story 3 (Phase 5)**: Depends only on Setup; can run in parallel with US1/US2 if needed.
- **Polish (Phase 6)**: Depends on US1, US2 and US3.

### User Story Dependencies

- **US1 (P1)**: No dependency on other stories.
- **US2 (P2)**: Depends on US1 for the `Product` model and repository; adds constraint coverage.
- **US3 (P3)**: Independent of US1 and US2.

### Within Each User Story

- Model and interface before the implementation.
- Tests before running the story verification.
- T008 extends the same test file created in T006, so it cannot run in parallel with T006.

### Parallel Opportunities

- T001 and T002 can run in parallel.
- T003 and T004 can run in parallel; T005 waits for both.
- T011 can run in parallel with T003–T010 because it touches a different test file.
- T013 and T014 can run in parallel after the story work is complete.

---

## Parallel Example: User Story 1

```bash
# Launch the model and interface together:
Task: "Create Product entity in src/main/java/org/ecommerce/bgg/model/Product.java"
Task: "Create ProductRepository interface in src/main/java/org/ecommerce/bgg/repository/ProductRepository.java"

# Then implement the repository and write tests sequentially:
Task: "Implement ProductRepositoryImpl in src/main/java/org/ecommerce/bgg/repository/ProductRepositoryImpl.java"
Task: "Add round-trip tests in src/test/java/org/ecommerce/bgg/repository/ProductRepositoryTest.java"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1 baseline verification.
2. Implement T003–T007 (model, repository, round-trip tests).
3. **STOP and VALIDATE**: run `ProductRepositoryTest`.
4. Demo the persisted catalog.

### Incremental Delivery

1. US1 → round-trip persistence works.
2. US2 → invalid data is rejected.
3. US3 → operability baseline is verified.
4. Polish → full suite and quickstart validation.

---

## Notes

- [P] tasks touch different files and have no incomplete dependencies.
- No HTTP endpoint, service layer, contract or schema migration is added; those belong to later stories.
- Run tests with the Podman environment sourced; Dev Services provides PostgreSQL in the test profile.
- Do not commit `.env` or real credentials.
