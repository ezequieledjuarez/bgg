# Quickstart: Admin Product Management

## Prerequisites

- Podman socket and shared environment:

```bash
source ../bgg-platform/scripts/podman-env.sh
```

- Local infrastructure running in `../bgg-platform`:

```bash
podman compose up -d
```

Keycloak listens on `http://localhost:8180`; the realm is `bgg`.

## Obtain a development token

```bash
curl -s \
  -d 'client_id=bgg' \
  -d 'grant_type=password' \
  -d 'username=catalog-admin' \
  -d 'password=catalog-admin' \
  http://localhost:8180/realms/bgg/protocol/openid-connect/token
```

Use the returned `access_token` as `Authorization: Bearer <token>`.

## Run the service

```bash
./mvnw quarkus:dev
```

Create a product:

```bash
curl -s -i \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{
    "sku": "BGG-NEW-1",
    "slug": "new-game",
    "name": "New Game",
    "description": "A new catalog entry.",
    "price": 29.99,
    "stock": 5,
    "weightGrams": 800,
    "language": "es",
    "categories": ["Estrategia"],
    "tags": ["nuevo"],
    "active": true
  }' \
  http://localhost:8080/api/v1/admin/products
```

List all products, including archived ones:

```bash
curl -s \
  -H "Authorization: Bearer $TOKEN" \
  'http://localhost:8080/api/v1/admin/products?page=0&size=20&sort=name'
```

Archive and reactivate a product:

```bash
curl -s -i -X DELETE \
  -H "Authorization: Bearer $TOKEN" \
  http://localhost:8080/api/v1/admin/products/1

curl -s -i -X PUT \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{ "...": "full replacement with active=true" }' \
  http://localhost:8080/api/v1/admin/products/1
```

## Tests

```bash
source ../bgg-platform/scripts/podman-env.sh
./mvnw clean verify
```

Tests use `@TestSecurity`; they do not contact Keycloak. The test profile
disables OIDC and exercises authorization with `catalog-admin` and an unrelated
role.

## Contract

```bash
cd ../bgg-platform
npx --yes @redocly/cli@latest lint contracts/products.yaml
```

The running service exposes `/q/openapi` and Swagger UI at `/q/swagger-ui`.
