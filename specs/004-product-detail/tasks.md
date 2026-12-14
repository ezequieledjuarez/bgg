# Tasks: Product Detail by Public Slug

**Input**: `specs/004-product-detail/plan.md`, `spec.md`, `data-model.md`, `quickstart.md`
**Contract**: `../bgg-platform/contracts/products.yaml`

## Phase 1: Contract and Specification

- [x] T001 Extend `contracts/products.yaml` with `GET /api/v1/products/{slug}`, the `ProductDetail` schema and the `404` problem response.
- [x] T002 Lint the contract with Redocly and confirm it is valid.
- [x] T003 Write `spec.md`, the requirements checklist and point `.specify/feature.json` at this feature.
- [x] T004 Mark STORY-004 `Specified` and link the spec.

## Phase 2: Repository and DTO

- [x] T005 Add `dto/ProductDetailResponse` with the public detail fields.
- [x] T006 Add `ProductMapper.toDetail(Product)` with sorted categories and tags.
- [x] T007 Update `findActiveBySlug` to fetch categories and tags without duplicate rows.

## Phase 3: Service and Controller

- [x] T008 Add `ProductService.findPublicBySlug(String slug)`.
- [x] T009 Implement the service lookup and map an absent or inactive product to the shared `404` problem.
- [x] T010 Add `GET /api/v1/products/{slug}` to `ProductController` with OpenAPI annotations for `200` and `404`.

## Phase 4: Tests

- [x] T011 Add controller tests for active detail shape, unknown slug, inactive product and hidden internal fields.
- [x] T012 Extend repository tests to prove the active-slug lookup returns fetched categories and tags.
- [x] T013 Run `./mvnw clean test` with Podman and confirm all tests pass.

## Phase 5: Verification and Documentation

- [x] T014 Run `./mvnw verify` and confirm the build is green.
- [x] T015 Validate the dev endpoint against the seeded catalog.
- [x] T016 Update the story traceability, story index and `bgg/AGENTS.md` plan pointer with evidence.

## Dependencies and order

- T001-T003 before T005-T010 (contract-first).
- T005-T007 before T008-T010.
- T008-T010 before T011-T013.
- T014-T016 after implementation and tests.
