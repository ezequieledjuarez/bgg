# Feature Specification: Products Contracts, Human API Docs and Observability

**Feature Branch**: `006-products-contracts-observability`  
**Created**: 2026-12-15  
**Status**: Draft  
**Input**: Story 006: consolidate the products OpenAPI contract, publish human-readable API documentation and prove health, metrics, OpenAPI and Swagger UI are available.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Consume one authoritative contract (Priority: P1)

A frontend developer or another service needs one OpenAPI document that describes every public and admin products operation, its request and response schemas, its security requirements and its error format.

**Why this priority**: The catalog MVP is contract-first. Consumers must not infer behaviour from generated runtime output or from the code.

**Independent Test**: Open `contracts/products.yaml`, lint it with the project's OpenAPI validator and confirm every products operation is present with its parameters, bodies, responses and security.

**Acceptance Scenarios**:

1. **Given** the products contract, **When** the project's OpenAPI validator runs, **Then** it reports no errors or warnings.
2. **Given** the contract, **When** a consumer reads it, **Then** it contains browse, detail, admin list, admin detail, create, update and archive operations with the documented status codes.
3. **Given** the contract, **When** a consumer looks for authentication, **Then** public operations declare no security and admin operations require the `bearerAuth` JWT scheme with the `catalog-admin` role.
4. **Given** the contract, **When** a consumer looks for errors, **Then** every error response uses the shared RFC 7807 problem schema and validation errors expose `field` and `message`.

---

### User Story 2 - Read human API documentation (Priority: P2)

A developer who does not want to read raw OpenAPI needs a human-readable page that explains how to call the products API, how to authenticate as an administrator, how pagination and filters work and how errors look.

**Why this priority**: The contract is authoritative, but day-to-day integration is faster with a concise guide that links back to it.

**Independent Test**: Read `docs/api/products.md` and follow it to call the public and admin endpoints without opening the contract.

**Acceptance Scenarios**:

1. **Given** the API documentation, **When** a developer reads it, **Then** it lists every endpoint, its method, path, purpose, parameters, request body and success/error responses.
2. **Given** the API documentation, **When** a developer reads the authentication section, **Then** it explains that public reads need no token and admin operations need a bearer token with realm role `catalog-admin`, including `401` and `403` behaviour.
3. **Given** the API documentation, **When** a developer reads a field table, **Then** field names, requiredness, limits and error responses agree with the contract.
4. **Given** the API documentation, **When** the contract changes, **Then** the documentation links to the contract and states that the contract wins on disagreement.

---

### User Story 3 - Prove runtime contract and observability (Priority: P3)

An operator or reviewer needs evidence that the running service exposes a valid OpenAPI document, Swagger UI, health and metrics, and that the runtime document agrees with the authoritative contract.

**Why this priority**: Contract and operational endpoints are only useful if they are actually served and verified.

**Independent Test**: Start the service and request `/q/openapi`, `/q/swagger-ui`, `/q/health` and `/q/metrics`; run the contract tests that check paths, operations and bearer security.

**Acceptance Scenarios**:

1. **Given** the service is running, **When** a client requests `/q/health`, `/q/metrics`, `/q/openapi` and `/q/swagger-ui`, **Then** each endpoint responds successfully.
2. **Given** the runtime OpenAPI document, **When** the contract test reads it, **Then** all seven products operations exist and the `bearerAuth` HTTP bearer JWT scheme is declared.
3. **Given** the runtime OpenAPI document, **When** the contract test inspects security, **Then** every admin operation requires `bearerAuth` and public operations do not.
4. **Given** the runtime document and the contract, **When** their paths and operations are compared, **Then** no operation is missing from either side.

### Edge Cases

- The contract and runtime document drift after a code change; the contract test must fail instead of silently accepting the drift.
- A public operation accidentally inherits a global security requirement; the test must fail.
- An admin operation loses its security requirement; the test must fail.
- The contract file is unavailable in a single-repository test run; contract linting remains a separate platform step and the runtime test must not depend on a sibling checkout.
- Swagger UI answers with a redirect instead of a direct success; the observability test must still prove it is reachable.
- Documentation describes a field or status code that the contract does not contain; review must correct the documentation, not the contract.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: `contracts/products.yaml` MUST remain the single authoritative description of the products HTTP API.
- **FR-002**: The contract MUST describe the public browse and product detail operations with query parameters, responses and problem details.
- **FR-003**: The contract MUST describe admin list, admin detail, create, update and archive operations, including `401`, `403`, `404` and `409` where applicable.
- **FR-004**: The contract MUST declare the `bearerAuth` HTTP bearer JWT security scheme and apply it only to admin operations.
- **FR-005**: The contract MUST expose a named field-error schema with `field` and `message` used by the shared problem detail schema.
- **FR-006**: The contract MUST pass the project's OpenAPI validator with no errors or warnings.
- **FR-007**: `docs/api/products.md` MUST document every operation, its purpose, parameters, request body, success responses and error responses.
- **FR-008**: The human documentation MUST explain public versus admin authentication, the `catalog-admin` role, and `401` versus `403` outcomes.
- **FR-009**: The human documentation MUST describe pagination, sorting, filters, field limits, price currency, stock semantics and the RFC 7807 error shape consistently with the contract.
- **FR-010**: The human documentation MUST link to the contract and state that the contract is authoritative.
- **FR-011**: The service MUST expose health, metrics, OpenAPI and Swagger UI endpoints.
- **FR-012**: Automated tests MUST prove the observability endpoints respond successfully.
- **FR-013**: Automated tests MUST prove the runtime OpenAPI document contains all products paths and operations.
- **FR-014**: Automated tests MUST prove the runtime document declares the bearer JWT scheme and protects every admin operation with it.
- **FR-015**: Automated tests MUST prove public operations do not require bearer authentication.
- **FR-016**: The change MUST NOT alter product behaviour, the database schema or the public/admin endpoint set.

### Key Entities

- **Products OpenAPI contract**: The authoritative YAML document containing metadata, servers, paths, operations, security schemes and schemas.
- **Human API guide**: A Markdown page for integrators that summarises the contract and links to it.
- **Runtime OpenAPI document**: The JSON document served by the running service, used to verify the contract's paths, operations and security.
- **Observability endpoints**: Health, metrics, OpenAPI and Swagger UI endpoints exposed by the service.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: The OpenAPI validator reports zero errors and zero warnings for the products contract.
- **SC-002**: The contract contains all seven products operations: browse, detail, admin list, admin detail, create, update and archive.
- **SC-003**: A reader can identify the authentication requirement for every operation from the contract and the human guide.
- **SC-004**: The full service test suite passes with the new contract and observability tests.
- **SC-005**: Requests to health, metrics, OpenAPI and Swagger UI succeed against the running service.
- **SC-006**: The runtime contract test fails if a products path, operation or admin security requirement disappears.
- **SC-007**: The documentation and contract agree on every documented field, limit and status code.

## Assumptions

- The seven operations delivered by stories 001 to 005 are the complete products API for this MVP.
- Admin authentication is delegated to Keycloak; the service validates bearer tokens and the realm role `catalog-admin`.
- The contract linting step may run in the platform repository, while the service tests run without a sibling checkout.
- No product behaviour, schema or endpoint changes are part of this story.
