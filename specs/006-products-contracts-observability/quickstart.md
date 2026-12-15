# Quickstart: Products Contracts, Human API Docs and Observability

## Prerequisites

- Podman socket available and the platform environment sourced.
- Platform `.env` present for the dev PostgreSQL password.
- Keycloak and PostgreSQL containers running (`podman compose up -d` in `bgg-platform`).

```bash
source /home/eze/develop/bgg-platform/scripts/podman-env.sh
set -a; source /home/eze/develop/bgg-platform/.env; set +a
```

## 1. Validate the contract

```bash
cd /home/eze/develop/bgg-platform
npx @redocly/cli lint contracts/products.yaml
```

Expected: no errors and no warnings.

## 2. Read the human guide

```bash
sed -n '1,240p' /home/eze/develop/bgg-platform/docs/api/products.md
```

Confirm it documents public and admin authentication, pagination, sorting, filters, every operation, the field tables and the problem detail shape.

## 3. Run the service tests

```bash
cd /home/eze/develop/bgg
source ../bgg-platform/scripts/podman-env.sh
./mvnw clean verify
```

Expected: the full suite passes, including `ProductsOpenApiTest` and the Swagger UI assertion in `PlatformEndpointsTest`.

## 4. Start the service

```bash
cd /home/eze/develop/bgg
source ../bgg-platform/scripts/podman-env.sh
set -a; source ../bgg-platform/.env; set +a
setsid -f ./mvnw quarkus:dev > /tmp/bgg-dev.log 2>&1
```

Wait for `Listening on: http://0.0.0.0:8080`, then verify:

```bash
curl -s -o /dev/null -w '%{http_code}\n' http://localhost:8080/q/health
curl -s -o /dev/null -w '%{http_code}\n' http://localhost:8080/q/metrics
curl -s -H 'Accept: application/json' -o /dev/null -w '%{http_code}\n' http://localhost:8080/q/openapi
curl -sL -o /dev/null -w '%{http_code}\n' http://localhost:8080/q/swagger-ui
```

Expected: `200` for each endpoint.

## 5. Smoke-check public and admin access

```bash
curl -s -o /dev/null -w '%{http_code}\n' 'http://localhost:8080/api/v1/products?page=0&size=5'
curl -s -o /dev/null -w '%{http_code}\n' http://localhost:8080/api/v1/admin/products
```

Expected: public browse succeeds; admin list returns `401` without a token.

```bash
TOKEN=$(curl -s -X POST http://localhost:8180/realms/bgg/protocol/openid-connect/token \
  -d client_id=bgg \
  -d username=catalog-admin \
  -d password=catalog-admin \
  -d grant_type=password | python3 -c 'import json,sys; print(json.load(sys.stdin)["access_token"])')

curl -s -H "Authorization: Bearer $TOKEN" \
  -H 'Accept: application/json' \
  'http://localhost:8080/api/v1/admin/products?page=0&size=5'
```

Expected: an admin page containing active and inactive products.

## 6. Stop the service

```bash
ps -eo pid,args | rg '[q]uarkus:dev|[b]gg-dev\.jar'
kill <quarkus-pid> <bgg-dev-pid>
```
