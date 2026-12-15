# Research: Admin Product Management

## Decisions

- **Authorization**: `bgg` remains an OIDC resource server. The Keycloak realm
  role `catalog-admin` is read from `realm_access/roles` and enforced with
  `@RolesAllowed("catalog-admin")` on the admin controller. Tests use
  `@TestSecurity`; OIDC is disabled only in the test profile.
- **Validation**: Jakarta Validation annotations stay on the request records.
  The service runs `Validator.validate` explicitly so every violation becomes
  the shared `application/problem+json` response instead of Quarkus' automatic
  validation report. Cross-field rules remain in the service.
- **Uniqueness**: The service checks first to return a clean `409`; the existing
  unique indexes on `sku` and `slug` remain the database backstop. No migration.
- **Admin reads**: `findAdminPage` includes every product and uses the existing
  two-step identifier query so categories and tags are fetched without duplicates
  or lazy-loading outside the session.
- **Admin detail/update**: `findById` fetches categories and tags. The update
  replaces the full representation, including `active`, so reactivation is a
  normal `PUT`.
- **Archive**: `DELETE` sets `active=false` and is idempotent. There is no hard
  delete endpoint.
- **OpenAPI**: A small `@OpenAPIDefinition` declares the `bearerAuth` HTTP bearer
  scheme; admin operations reference it with `@SecurityRequirement`.
- **Local identity**: `bgg-platform/keycloak/realm-bgg.json` already contains the
  `bgg` realm, public client, `catalog-admin` role and local user. No platform
  identity change is required.

## Rejected alternatives

- Local admin table or `is_admin` column: violates identity ownership.
- Automatic validation report: its shape differs from the catalog problem format.
- Optimistic locking and audit log: explicitly out of scope for the MVP.
- Real Keycloak integration test in CI: deferred because it adds a containerized
  IdP without protecting new product behavior.

## Limits

```text
// ponytail: no optimistic locking, add when concurrent admin edits become real
// ponytail: no audit log, add when regulatory or operational traceability requires it
// ponytail: no real Keycloak integration test in CI, add when auth regressions justify a containerized IdP test
```
