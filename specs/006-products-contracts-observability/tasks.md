# Tasks: Products Contracts, Human API Docs and Observability

**Input**: `specs/006-products-contracts-observability/spec.md`, `plan.md`, `research.md`, `quickstart.md`

**Tests**: Contract and observability tests are required by the spec.

## Phase 1: Contract

- [x] T001 Validate the current `contracts/products.yaml` with Redocly and record the result.
- [x] T002 [P] Add a named `FieldError` schema and reference it from `ProblemDetail.errors` in `contracts/products.yaml`.
- [x] T003 Re-run Redocly lint after the contract change and confirm zero errors and warnings.

## Phase 2: Human documentation

- [x] T004 [P] Write `docs/api/products.md` covering base URL, authentication, pagination, sorting, filters, every operation, field limits, stock semantics, ARS pricing and problem details.
- [x] T005 Update `docs/api/README.md` to mark the products documentation available.
- [x] T006 Cross-check the guide against the contract for paths, status codes, required fields and security.

## Phase 3: Runtime verification

- [x] T007 [P] Add `ProductsOpenApiTest` under `src/test/java/org/ecommerce/bgg/contract/` asserting all seven paths and operations, the `bearerAuth` HTTP bearer JWT scheme, admin security and public no-security.
- [x] T008 Add a Swagger UI assertion to `PlatformEndpointsTest`.
- [x] T009 Run `./mvnw clean verify` with the Podman environment sourced and confirm the full suite passes.

## Phase 4: Manual verification

- [x] T010 Start the service with the platform `.env` and verify `/q/health`, `/q/metrics`, `/q/openapi` and `/q/swagger-ui` respond successfully.
- [x] T011 Smoke-check public browse, admin `401` without a token and admin list with a Keycloak `catalog-admin` token.

## Phase 5: Story closure

- [x] T012 Update story 006 status, traceability and evidence; update the story index; update `bgg/AGENTS.md` to point to this plan.
- [x] T013 Review the diff for secrets, PII, unintended production changes and contract/doc drift.
- [x] T014 Commit the platform and service changes with Conventional Commits; do not push.
