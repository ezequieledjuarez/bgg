# Tasks: Public Catalog Browse

**Input**: Design documents from `/specs/002-catalog-browse/`
**Prerequisites**: plan.md, spec.md, research.md, data-model.md, quickstart.md, `../bgg-platform/contracts/products.yaml`

**Tests**: Included because STORY-002 explicitly requires `ProductControllerTest`
coverage for browse, pagination, sorts, errors and the summary shape.

**Organization**: Tasks are grouped by user story. The contract and the
STORY-001 model/repository already exist; this feature adds the read path.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (US1–US4)
- Include exact file paths in descriptions

## Phase 1: Setup (Baseline Verification)

**Purpose**: Confirm the contract and the existing suite are ready.

- [x] T001 [P] Validate `../bgg-platform/contracts/products.yaml` with `python3 -c 'import yaml,sys; yaml.safe_load(open(sys.argv[1]))' contracts/products.yaml` and `npx --yes @redocly/cli lint contracts/products.yaml` from `../bgg-platform`
- [x] T002 [P] Run the current suite `source ../bgg-platform/scripts/podman-env.sh && ./mvnw test` and confirm 16 tests pass before adding the browse path (baseline in `pom.xml`)

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Shared records, error mapping and paging access needed by every
browse story.

**⚠️ CRITICAL**: No user story work can begin until this phase is complete.

- [x] T003 [P] Create the internal `PageResult<T>` record in `src/main/java/org/ecommerce/bgg/repository/PageResult.java` with `content`, `page`, `size`, `totalElements` and `totalPages`
- [x] T004 [P] Create `src/main/java/org/ecommerce/bgg/dto/FieldViolation.java` and `src/main/java/org/ecommerce/bgg/dto/ProblemDetailResponse.java` (`type`, `title`, `status`, `detail`, `instance`, `errors`; omit null fields with `@JsonInclude(NON_NULL)`)
- [x] T005 [P] Create `src/main/java/org/ecommerce/bgg/dto/ProductSummaryResponse.java` and `src/main/java/org/ecommerce/bgg/dto/PageResponse.java` matching `data-model.md`
- [x] T006 [P] Create `src/main/java/org/ecommerce/bgg/exception/ApiException.java` (status, title, detail, field errors) and `src/main/java/org/ecommerce/bgg/exception/ApiExceptionMapper.java` producing `application/problem+json`
- [x] T007 Create `src/main/java/org/ecommerce/bgg/mapper/ProductMapper.java` as `@ApplicationScoped`, mapping `Product` to `ProductSummaryResponse` with sorted categories and tags
- [x] T008 Add `PageResult<Product> findActivePage(int page, int size, String sort)` to `src/main/java/org/ecommerce/bgg/repository/ProductRepository.java` and implement it in `src/main/java/org/ecommerce/bgg/repository/ProductRepositoryImpl.java` using the two-step ID/fetch query and fixed sort clauses from `research.md`

**Checkpoint**: Records, errors, mapper and paging access exist; user stories can start.

---

## Phase 3: User Story 1 - Browse the active catalog (Priority: P1) 🎯 MVP

**Goal**: `GET /api/v1/products` returns active products with the summary shape,
alphabetically by name, without authentication.

**Independent Test**: Seed active and inactive products, request the catalog, and
confirm only active products appear once, in name order, with all summary fields.

### Implementation for User Story 1

- [x] T009 [P] [US1] Create the `ProductService` interface in `src/main/java/org/ecommerce/bgg/service/ProductService.java` with `PageResponse<ProductSummaryResponse> browse(String page, String size, String sort)`
- [x] T010 [US1] Implement `ProductServiceImpl` in `src/main/java/org/ecommerce/bgg/service/ProductServiceImpl.java`: parse `page`/`size`, validate ranges and the sort whitelist, throw `ApiException` on errors, call the repository and map the result (depends on T005, T006, T007, T008, T009)
- [x] T011 [US1] Create `src/main/java/org/ecommerce/bgg/controller/ProductController.java` at `@Path("/api/v1/products")` with `@GET`, `@DefaultValue("0")`, `@DefaultValue("20")`, `@DefaultValue("name")` and OpenAPI `@Operation`/`@Tag` annotations (depends on T010)
- [x] T012 [US1] Create `src/test/java/org/ecommerce/bgg/controller/ProductControllerTest.java` with `@QuarkusTest`, RestAssured, and `QuarkusTransaction.requiringNew()` seeding/cleanup; cover active-only filtering, default alphabetical order, full summary fields, empty collections/nulls and anonymous access
- [x] T013 [US1] Run `source ../bgg-platform/scripts/podman-env.sh && ./mvnw test -Dtest=ProductControllerTest` and fix failures before moving on

**Checkpoint**: The P1 browse path is functional and independently testable.

---

## Phase 4: User Story 2 - Page through the catalog (Priority: P2)

**Goal**: Correct, non-overlapping pages with consistent totals and a bounded
page size.

**Independent Test**: Seed more products than one page holds, compare page 0 and
page 1, request the default size and the last page, and confirm slices, totals
and page metadata.

### Implementation for User Story 2

- [x] T014 [US2] Extend `src/test/java/org/ecommerce/bgg/controller/ProductControllerTest.java` with pagination tests: default size 20, `size` boundaries 1 and 100, consecutive non-overlapping slices, consistent `totalElements`/`totalPages`, last page and page beyond the last
- [x] T015 [US2] Run `source ../bgg-platform/scripts/podman-env.sh && ./mvnw test -Dtest=ProductControllerTest` and fix paging failures in `src/main/java/org/ecommerce/bgg/repository/ProductRepositoryImpl.java` or the service

**Checkpoint**: Paging works independently of later ordering changes.

---

## Phase 5: User Story 3 - Choose how results are ordered (Priority: P2)

**Goal**: `name`, `price_asc`, `price_desc` and `newest` orderings with stable
ties across pages.

**Independent Test**: Seed products with distinct names, prices and creation
instants, request each sort, and confirm order; page through tied values to
confirm stability.

### Implementation for User Story 3

- [x] T016 [US3] Extend `src/test/java/org/ecommerce/bgg/controller/ProductControllerTest.java` with tests for each supported sort and for deterministic tie-breaking across pages (space saves so `created_at` differs)
- [x] T017 [US3] Run `source ../bgg-platform/scripts/podman-env.sh && ./mvnw test -Dtest=ProductControllerTest` and fix ordering issues in `src/main/java/org/ecommerce/bgg/repository/ProductRepositoryImpl.java`

**Checkpoint**: All four orderings are verified.

---

## Phase 6: User Story 4 - Reject invalid browse requests (Priority: P2)

**Goal**: Invalid page, size or sort values return RFC 7807 errors with no
product data.

**Independent Test**: Request `page=-1`, `size=0`, `size=101`, non-numeric page
or size, and `sort=bogus`; each returns `400 application/problem+json` with a
field message.

### Implementation for User Story 4

- [x] T018 [US4] Extend `src/test/java/org/ecommerce/bgg/controller/ProductControllerTest.java` with invalid `page`, `size`, non-numeric and unsupported `sort` cases; assert status, content type, problem fields and absence of `content`
- [x] T019 [US4] Run `source ../bgg-platform/scripts/podman-env.sh && ./mvnw test -Dtest=ProductControllerTest` and fix validation or mapper issues in `src/main/java/org/ecommerce/bgg/service/ProductServiceImpl.java` or `src/main/java/org/ecommerce/bgg/exception/ApiExceptionMapper.java`

**Checkpoint**: Public input is validated with the shared error shape.

---

## Phase 7: Polish & Cross-Cutting Concerns

**Purpose**: Validate the whole feature and close traceability.

- [x] T020 [P] Run the full suite `source ../bgg-platform/scripts/podman-env.sh && ./mvnw test` and fix any regression in `src/main/java/org/ecommerce/bgg/` or `src/test/java/org/ecommerce/bgg/`
- [x] T021 [P] Validate the commands in `specs/002-catalog-browse/quickstart.md` against the dev compose database: default page, paging, each sort, invalid inputs and the OpenAPI endpoint
- [x] T022 [P] Update `bgg-platform/docs/stories/002-catalog-browse.md` traceability with the tasks file, test evidence and final status; update the index in `bgg-platform/docs/stories/README.md`; update the SPECKIT marker in `AGENTS.md`
- [x] T023 Re-lint `../bgg-platform/contracts/products.yaml` and confirm the generated `/q/openapi` still exposes the browse operation

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies.
- **Foundational (Phase 2)**: Depends on Setup; blocks all stories.
- **US1 (Phase 3)**: Depends on Foundational.
- **US2 (Phase 4)**: Depends on US1 (same controller and test file).
- **US3 (Phase 5)**: Depends on US1 (same controller and test file).
- **US4 (Phase 6)**: Depends on US1 (same controller and test file).
- **Polish (Phase 7)**: Depends on US1–US4.

### User Story Dependencies

- **US1 (P1)**: The base read path; no dependency on other stories.
- **US2 (P2)**: Adds paging coverage on the US1 endpoint.
- **US3 (P2)**: Adds ordering coverage on the US1 endpoint.
- **US4 (P2)**: Adds validation coverage on the US1 endpoint.

### Within Each User Story

- Interface before implementation; service before controller; controller before
  controller tests.
- US2, US3 and US4 extend the same test file created in T012, so they run after
  US1 and sequentially with each other.

### Parallel Opportunities

- T001 and T002 can run in parallel.
- T003, T004, T005 and T006 touch different files and can run in parallel; T007
  and T008 follow.
- T009 can start with T003–T008; T010 waits for the foundational records.
- T020, T021 and T022 can run in parallel after implementation.

---

## Parallel Example: Foundational

```bash
# Launch the independent records together:
Task: "Create PageResult in src/main/java/org/ecommerce/bgg/repository/PageResult.java"
Task: "Create problem records in src/main/java/org/ecommerce/bgg/dto/"
Task: "Create summary/page records in src/main/java/org/ecommerce/bgg/dto/"
Task: "Create ApiException and mapper in src/main/java/org/ecommerce/bgg/exception/"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Setup and Foundational phases.
2. Implement T009–T013 (service, controller, browse tests).
3. **STOP and VALIDATE**: run `ProductControllerTest`.
4. Demo anonymous catalog browsing.

### Incremental Delivery

1. US1 → active products are browsable.
2. US2 → paging is correct and bounded.
3. US3 → sorting is available and stable.
4. US4 → invalid input is rejected consistently.
5. Polish → full suite, quickstart, traceability and contract check.

---

## Notes

- [P] tasks touch different files and have no incomplete dependencies.
- No schema migration, authentication or new dependency is added.
- Run tests with the Podman environment sourced; Dev Services provides
  PostgreSQL in the test profile.
- Do not commit `.env` or real credentials.
