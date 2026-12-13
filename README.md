# bgg

Quarkus 4.0.1 products service on Java 25, part of a Podman-only microservices portfolio.

## Prerequisites

- JDK 25
- Podman (no Docker)
- `unzip` if you use the Maven wrapper (see troubleshooting below)

## Podman setup

```bash
systemctl --user enable podman.socket --now
source scripts/podman-env.sh
podman info
```

`scripts/podman-env.sh` exports `DOCKER_HOST` (the Podman socket) and `TESTCONTAINERS_RYUK_DISABLED=true`. Without a running socket, tests fail with `Previous attempts to find a Docker environment failed`.

If `./mvnw` aborts with `Failed to validate Maven distribution SHA-256`, install `unzip` or use a system Maven.

## Running the application in dev mode

```bash
cd ../bgg-platform && podman compose up -d
cd ../bgg
set -a && source ../bgg-platform/.env && set +a
source scripts/podman-env.sh
./mvnw quarkus:dev
```

Dev UI: <http://localhost:8080/q/dev/>.

## Testing

```bash
source scripts/podman-env.sh && ./mvnw test
source scripts/podman-env.sh && ./mvnw test -Dtest=ProductRepositoryTest
source scripts/podman-env.sh && ./mvnw verify -DskipITs=false
```

Quarkus Dev Services starts PostgreSQL through Podman. Integration tests are skipped by default (`skipITs=true`).

## Packaging and running the application

```bash
./mvnw package
java -jar target/quarkus-app/quarkus-run.jar
```

It produces `quarkus-run.jar` in `target/quarkus-app/`, not an uber-jar. For an uber-jar:

```bash
./mvnw package -Dquarkus.package.jar.type=uber-jar
```

## Container image

```bash
./mvnw package
podman build -f src/main/docker/Containerfile.jvm -t quarkus/bgg-jvm .
podman run -i --rm -p 8080:8080 quarkus/bgg-jvm
```

## Native executable

```bash
./mvnw package -Dnative
podman build -f src/main/docker/Containerfile.native-micro -t quarkus/bgg-native .
podman run -i --rm -p 8080:8080 quarkus/bgg-native
```

The `native` Maven profile uses `quarkus.native.container-build=true` with `quarkus.native.container-runtime=podman`; the build needs Podman and roughly 4-8 GB of RAM. Run `./mvnw verify -Dnative` to also run the integration tests.

## Agents

Shared subagents from `bgg-platform` are installed under `.opencode/agent/` (`code-implementer`, `unit-test-writer`, `integration-test-writer`, `security-reviewer`, `contract-generator`, `api-documenter`, `decision-documenter`, `git-committer`). Refresh them with:

```bash
../bgg-platform/scripts/install-agents.sh .
```

## Related guides

- REST: <https://quarkus.io/guides/rest>
- Hibernate ORM with Panache: <https://quarkus.io/guides/hibernate-orm-panache>
- JDBC Driver - PostgreSQL: <https://quarkus.io/guides/datasource>
- Using Podman with Quarkus: <https://quarkus.io/guides/podman>
