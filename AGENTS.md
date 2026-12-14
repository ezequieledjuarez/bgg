# AGENTS.md

Single-module Quarkus 4.0.1 REST app on Java 25, using Hibernate ORM Panache and PostgreSQL. Package root is `org.ecommerce.bgg`; current code includes the product persistence slice (`model/Product`, `repository/ProductRepository*`), the public browse endpoint (`GET /api/v1/products`) with search and filters, product detail by slug (`GET /api/v1/products/{slug}`), and the protected admin CRUD/archive API (`/api/v1/admin/products`) guarded by the Keycloak realm role `catalog-admin`. This repo is the products service of a Podman-only microservices portfolio; shared skills live in the sibling `bgg-platform` repo and are loaded through `opencode.json`. Shared subagents are installed under `.opencode/agent/`.

## Ponytail discipline
All code, tests and agent work follows the platform ruleset in `../bgg-platform/.opencode/skills/ponytail/SKILL.md`: read first, make the smallest complete change, reuse before adding, and skip speculative layers, options and dependencies. Never cut validation, error handling, security, accessibility or explicit requirements. Add one small test for new non-trivial logic and mark deliberate limits with `// ponytail: <limit>, <when to upgrade>`.

## Architecture
- Every domain follows `Controller -> Service -> Repository` with packages `controller`, `service`, `repository`, `model`, `dto`, `mapper` and `exception`.
- `XController` imports only `XService` and DTOs; it never imports repositories, models or Panache.
- `XService` is an interface with `XServiceImpl`; writes use `@Transactional` in the implementation.
- `XRepository` is an interface with `XRepositoryImpl`; it owns Panache and works with models only.
- Models map the database; DTOs map the API. Convert `model <-> dto` only in `XMapper`. Models never leave the service or repository.
- One database per service is the single source of truth. Do not split reads and writes; read replicas are deferred and dual-write is rejected (ADR 0004).
- The product domain is the reference layout (`model/Product`, `repository/ProductRepository*`); the generated `GreetingResource`/`MyEntity` scaffold has been removed. See ADR 0003 in `../bgg-platform/docs/adr/`.

## Commands
- Dev mode (live reload, Dev UI at http://localhost:8080/q/dev): start `bgg-platform` compose, then `set -a && source ../bgg-platform/.env && set +a`, `source scripts/podman-env.sh`, `./mvnw quarkus:dev`.
- Package: `./mvnw package` -> `target/quarkus-app/quarkus-run.jar` (not an uber-jar)
- Unit tests (requires Podman): `source scripts/podman-env.sh && ./mvnw test`
- Single test: `source scripts/podman-env.sh && ./mvnw test -Dtest=ProductRepositoryTest`
- Integration tests are skipped by default (`skipITs=true` in `pom.xml`). Run in JVM mode with `source scripts/podman-env.sh && ./mvnw verify -DskipITs=false`; `./mvnw verify -Dnative` enables the native build and ITs.
- CI runs `./mvnw verify -B` on Temurin JDK 25; it installs Podman and starts a socket before the build, so unit tests get a PostgreSQL Dev Service.
- Container image: `./mvnw package` then `podman build -f src/main/docker/Containerfile.jvm -t quarkus/bgg-jvm .`; run with `podman run -i --rm -p 8080:8080 quarkus/bgg-jvm`.

## Gotchas
- Podman only; do not use Docker. Quarkus Dev Services/Testcontainers talk to Podman through its Docker-compatible socket. Start it with `systemctl --user enable podman.socket --now` (or `podman system service --time=0 unix://${XDG_RUNTIME_DIR}/podman/podman.sock &`), then `source scripts/podman-env.sh`, which exports `DOCKER_HOST` and `TESTCONTAINERS_RYUK_DISABLED=true`. Without a reachable socket, `./mvnw test` fails during augmentation with `Previous attempts to find a Docker environment failed`.
- `./mvnw package -DskipTests` works without Podman. Native builds do not: the `native` profile sets `quarkus.native.container-build=true` and `quarkus.native.container-runtime=podman`, so they need Podman and roughly 4-8 GB of RAM.
- If `./mvnw` aborts with `Failed to validate Maven distribution SHA-256`, the machine has no `unzip`: the wrapper falls back to the `.tar.gz` distribution but validates it against the `.zip`-only `distributionSha256Sum` in `.mvn/wrapper/maven-wrapper.properties`. Install `unzip` or use a system Maven.
- `src/main/resources/application.properties` configures PostgreSQL, Flyway (`db/migration`, plus `db/dev` in dev) and the `dev`/`prod` datasources; `test` uses Dev Services. OIDC uses Keycloak at `http://localhost:8180/realms/bgg` in dev and `OIDC_AUTH_SERVER_URL` in prod; `test` disables OIDC and uses `@TestSecurity`.
- `model/Product` is the reference persistence model: extends `PanacheEntityBase` with an explicit identity id, maps `Set<String>` element collections and lifecycle timestamps, and is accessed only from `repository/ProductRepositoryImpl` (see the persistence skill).
- Container files live in `src/main/docker/Containerfile.*`; Podman builds them as-is. `.containerignore` (not `.dockerignore`) controls the build context.

## Documentation
- OpenAPI contracts live in `../bgg-platform/contracts/`; `contract-generator` owns them.
- Human API docs live in `../bgg-platform/docs/api/`; `api-documenter` owns them.
- Decisions are ADRs in `../bgg-platform/docs/adr/`; `decision-documenter` owns them.
- Engram is enabled in `opencode.json` with `ENGRAM_PROJECT=bgg`; files remain the source of truth.

## Agents
Shared subagents from `bgg-platform` are installed in `.opencode/agent/`:

- `code-implementer`: production code, endpoints and migrations.
- `unit-test-writer`: fast `*Test` coverage.
- `integration-test-writer`: `*IT` coverage against the packaged app.
- `security-reviewer`: read-only security review.
- `contract-generator`: OpenAPI contracts in `bgg-platform/contracts/`.
- `api-documenter`: human-readable API docs in `bgg-platform/docs/api/`.
- `decision-documenter`: ADRs in `bgg-platform/docs/adr/`.
- `git-committer`: leak review and Conventional Commits 1.0.0 commit.

Refresh them with `../bgg-platform/scripts/install-agents.sh .` from this repo.

<!-- SPECKIT START -->
Current implementation plan: `specs/005-admin-product-management/plan.md`
(see also `research.md`, `data-model.md` and `quickstart.md` in that directory).
<!-- SPECKIT END -->
