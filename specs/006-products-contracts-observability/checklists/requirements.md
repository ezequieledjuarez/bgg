# Requirements Checklist: Products Contracts, Human API Docs and Observability

- [x] The contract remains the single authoritative API description.
- [x] Every products path and operation from stories 001 to 005 is present in the contract.
- [x] Public operations declare no security; admin operations require `bearerAuth`.
- [x] The contract declares an HTTP bearer JWT scheme.
- [x] The contract contains a named field-error schema used by the problem detail.
- [x] The contract passes the OpenAPI validator with no errors or warnings.
- [x] The human guide documents every operation, parameter, request body and response.
- [x] The human guide explains `401` versus `403` and the `catalog-admin` role.
- [x] The human guide documents pagination, sorting, filters, field limits, stock, ARS pricing and problem details.
- [x] The human guide links to the contract and states that the contract wins.
- [x] Health, metrics, OpenAPI and Swagger UI are verified against the running service.
- [x] Runtime tests verify paths, operations and bearer security without reading a sibling repository.
- [x] No product behaviour, database schema or endpoint set changes.
- [x] The full test suite passes with Podman.
- [x] Story status, traceability and evidence are updated.
- [x] No secrets or PII are committed.
