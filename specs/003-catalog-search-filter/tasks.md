# Tasks: Public Catalog Search and Filters

**Input**: `specs/003-catalog-search-filter/plan.md`, `spec.md`, `data-model.md`, `quickstart.md`
**Contract**: `../bgg-platform/contracts/products.yaml`

## Phase 1: Contract and Specification

- [x] T001 Extend `contracts/products.yaml` with `q`, `category`, `tag`, `language`, `minPrice`, `maxPrice`, `players` and `year`, including lengths, bounds and the `400` description.
- [x] T002 Lint the contract with Redocly and confirm it is valid.
- [x] T003 Write `spec.md`, the requirements checklist and point `.specify/feature.json` at this feature.
- [x] T004 Mark STORY-003 `Specified` and link the spec.

## Phase 2: Repository

- [x] T005 Add `repository/ProductFilter` with `q`, `category`, `tag`, `language`, `minPrice`, `maxPrice`, `players` and `year`.
- [x] T006 Change `ProductRepository.findActivePage` to accept a `ProductFilter`.
- [x] T007 Compose the active predicate with optional `q`, membership, equality and range clauses using named parameters.
- [x] T008 Escape LIKE wildcards and use `escape '\'` for a literal contains search.
- [x] T009 Count the filtered query, page matching IDs and keep the two-step collection fetch and sort whitelist.

## Phase 3: Service and Controller

- [x] T010 Parse and validate `q`, `category`, `tag` and `language` (trim, blank to absent, maximum lengths).
- [x] T011 Parse and validate `minPrice`, `maxPrice` (number, non-negative, ordered), `players` (`>= 1`) and `year` (`1000..next year`).
- [x] T012 Build `ProductFilter` and call the repository with the existing page, size and sort validation.
- [x] T013 Add the eight query parameters to `ProductController` and update the OpenAPI annotations.

## Phase 4: Tests

- [x] T014 Add controller tests for name/publisher search, category, tag, language, year, price range, player count, combined filters with pagination, invalid input and empty results.
- [x] T015 Add controller tests proving `%` and `_` are matched literally.
- [x] T016 Add repository tests for search, collection membership, active-only filtering, count consistency, ranges, combination and pagination.
- [x] T017 Run `./mvnw clean test` with Podman and confirm all tests pass.

## Phase 5: Verification and Documentation

- [x] T018 Run `./mvnw verify` and confirm the build is green.
- [x] T019 Validate the dev endpoint with the seeded catalog and the documented examples.
- [x] T020 Update `AGENTS.md`, the story traceability and the story index with evidence.

## Dependencies and order

- T001-T002 before T003-T004 (contract-first).
- T005-T009 before T010-T013.
- T010-T013 before T014-T017.
- T018-T020 after implementation and tests.
