# Quickstart: Public Catalog Browse

## Prerequisites

- Java 25 and the Maven wrapper.
- Podman socket running; `../bgg-platform` checked out beside `bgg`.
- Compose PostgreSQL started once from the platform repository.

## Start the service

```bash
cd ../bgg-platform && podman compose up -d
cd ../bgg
set -a && source ../bgg-platform/.env && set +a
source scripts/podman-env.sh
./mvnw quarkus:dev
```

Dev mode loads `db/migration` plus `db/dev`, so the catalog already contains the
sample products. Dev UI: <http://localhost:8080/q/dev/>.

## Call the endpoint

```bash
curl -s 'http://localhost:8080/api/v1/products' | jq
curl -s 'http://localhost:8080/api/v1/products?page=1&size=5' | jq
curl -s 'http://localhost:8080/api/v1/products?sort=price_desc' | jq
curl -s 'http://localhost:8080/api/v1/products?sort=newest' | jq
```

Invalid input returns `application/problem+json`:

```bash
curl -i 'http://localhost:8080/api/v1/products?page=-1'
curl -i 'http://localhost:8080/api/v1/products?size=101'
curl -i 'http://localhost:8080/api/v1/products?sort=bogus'
```

## Run the tests

```bash
source scripts/podman-env.sh && ./mvnw test
source scripts/podman-env.sh && ./mvnw test -Dtest=ProductControllerTest
```

The test profile uses Dev Services and has no sample data; controller tests seed
and clean their own products.

## Validate the contract

```bash
cd ../bgg-platform
python3 -c 'import yaml,sys; yaml.safe_load(open(sys.argv[1]))' contracts/products.yaml
npx --yes @redocly/cli lint contracts/products.yaml
```

The runtime description is at <http://localhost:8080/q/openapi>.
