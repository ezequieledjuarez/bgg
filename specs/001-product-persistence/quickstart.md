# Quickstart: Product Catalog Persistence

**Feature**: `001-product-persistence` | **Date**: 2026-12-11

## Prerequisites

- Java 25 (the Maven wrapper is committed).
- Podman with the user socket enabled:
  `systemctl --user enable podman.socket --now`
- For dev mode only: `bgg-platform/.env` copied from `.env.example` and the
  compose stack running.

## Run the tests (no dev stack required)

Dev Services starts an isolated PostgreSQL through Podman:

```bash
cd ../bgg
source ../bgg-platform/scripts/podman-env.sh
./mvnw test
```

Run only the new coverage:

```bash
./mvnw test -Dtest=ProductRepositoryTest,PlatformEndpointsTest
```

Expected: the Flyway migration runs, the product/repository tests pass, and the
health, metrics and OpenAPI checks return `200`.

## Run in dev mode with the compose database

```bash
cd ../bgg-platform
podman compose up -d

cd ../bgg
set -a && source ../bgg-platform/.env && set +a
source ../bgg-platform/scripts/podman-env.sh
./mvnw quarkus:dev
```

`%dev` applies `db/migration` plus `db/dev`, so the sample catalog is loaded.

## Verify the service and data

```bash
curl -s http://localhost:8080/q/health
curl -s http://localhost:8080/q/metrics | head
curl -s http://localhost:8080/q/openapi | head
```

Check the sample catalog (container name may differ; find it with
`podman ps --format '{{.Names}}'`):

```bash
podman exec bgg-platform_postgres_1 \
  psql -U bgg_products -d bgg_products \
  -c "select count(*) from product;" \
  -c "select count(*) from product_category;"
```

Expected counts: 49 products and 61 category assignments. The test profile does
not load `db/dev`, so tests see no sample products.

## Scope reminders

- No HTTP product endpoint or contract is part of this feature.
- The repository is the only new entry point; callers stay in the persistence
  layer until STORY-002 adds the public API.
- Do not commit `.env` or real credentials.
