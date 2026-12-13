# Quickstart: Public Catalog Search and Filters

## Prerequisites

- Podman socket and shared environment:

```bash
source ../bgg-platform/scripts/podman-env.sh
```

- Dev infrastructure running in `../bgg-platform` (`podman compose up -d`).

## Run the service

```bash
./mvnw quarkus:dev
```

Search and filter examples against the dev server:

```bash
# Search name or publisher (case-insensitive contains)
curl -s 'http://localhost:8080/api/v1/products?q=catan' | jq
curl -s 'http://localhost:8080/api/v1/products?q=kosmos' | jq

# One category or tag
curl -s 'http://localhost:8080/api/v1/products?category=estrategia' | jq
curl -s 'http://localhost:8080/api/v1/products?tag=clasico' | jq

# Language and exact year
curl -s 'http://localhost:8080/api/v1/products?language=es&year=1995' | jq

# Inclusive price range
curl -s 'http://localhost:8080/api/v1/products?minPrice=20000&maxPrice=40000' | jq

# Products whose player range contains 4
curl -s 'http://localhost:8080/api/v1/products?players=4' | jq

# Combined filters with pagination and ordering
curl -s 'http://localhost:8080/api/v1/products?category=estrategia&tag=clasico&language=es&sort=price_asc&page=0&size=10' | jq
```

Invalid input returns `400 application/problem+json` with an `errors` entry:

```bash
curl -s -i 'http://localhost:8080/api/v1/products?minPrice=40&maxPrice=30'
curl -s -i 'http://localhost:8080/api/v1/products?players=0'
curl -s -i 'http://localhost:8080/api/v1/products?year=3000'
```

No match returns `200` with an empty `content` array:

```bash
curl -s 'http://localhost:8080/api/v1/products?q=zzzz' | jq
```

## Tests

```bash
source ../bgg-platform/scripts/podman-env.sh
./mvnw clean test
```

Expected coverage:

- Controller: search by name and publisher, category, tag, language, year,
  inclusive price range, player count, combined filters with pagination,
  wildcard-literal search, invalid values and empty filtered results.
- Repository: filter predicates, active-only behavior, collection membership
  without duplication and filtered totals with paging.

## Contract

The OpenAPI contract lives in the platform repository:

```bash
cd ../bgg-platform
npx --yes @redocly/cli@latest lint contracts/products.yaml
```

The running service also exposes `/q/openapi` and Swagger UI at `/q/swagger-ui`.
