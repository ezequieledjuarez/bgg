# Quickstart: Product Detail by Public Slug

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

The dev seed contains active products. Request one by slug:

```bash
curl -s 'http://localhost:8080/api/v1/products/ark-nova' | jq
```

Expected shape: `id`, `slug`, `name`, `description`, `price`, `stock`,
`publisher`, `publicationYear`, `minPlayers`, `maxPlayers`,
`playingTimeMinutes`, `weightGrams`, `language`, `categories` and `tags`. The
response must not contain `sku`, `active`, `createdAt` or `updatedAt`.

An unknown slug returns `404 application/problem+json`:

```bash
curl -s -i 'http://localhost:8080/api/v1/products/does-not-exist'
```

An inactive product returns the same `404`; create one in a test or temporarily
set `active=false` for a dev product and request it.

## Tests

```bash
source ../bgg-platform/scripts/podman-env.sh
./mvnw clean test
```

Expected coverage:

- Active product detail returns every public field, including description,
  categories and tags.
- Unknown slug returns `404` problem details with no product data.
- Inactive product returns the same `404`.
- The response omits `sku`, `active`, `createdAt` and `updatedAt`.
- The repository active-slug lookup still returns the product with its
  collections.

## Contract

The OpenAPI contract lives in the platform repository:

```bash
cd ../bgg-platform
npx --yes @redocly/cli@latest lint contracts/products.yaml
```

The running service also exposes `/q/openapi` and Swagger UI at `/q/swagger-ui`.
