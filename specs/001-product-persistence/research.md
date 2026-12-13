# Phase 0 Research: Product Catalog Persistence

**Feature**: `001-product-persistence` | **Date**: 2026-12-11

All Technical Context items are resolved. No `NEEDS CLARIFICATION` markers
remain.

## 1. Mapping categories and tags to the baseline schema

- **Decision**: Model `categories` and `tags` as `Set<String>` element
  collections using `@ElementCollection(fetch = FetchType.LAZY)`,
  `@CollectionTable` and `@Column`, backed by `product_category` and
  `product_tag`.
- **Rationale**: The baseline tables use a composite primary key
  `(product_id, label)`, so a set matches the uniqueness rule and makes a
  repeated category or tag harmless. Trimming values before insertion keeps the
  exact-match keys clean.
- **Alternatives considered**: `List<String>` (allows duplicates and would break
  the composite primary key), separate `Category`/`Tag` entities (rejected by
  the story's ponytail limit until category administration exists), and a JSON
  column (loses relational filtering needed by later stories).

## 2. Timestamps

- **Decision**: Use `Instant` fields mapped to `TIMESTAMPTZ`, set by
  `@PrePersist` (`createdAt`, `updatedAt`) and `@PreUpdate` (`updatedAt`).
- **Rationale**: The schema already defaults both columns to `now()`; lifecycle
  callbacks keep the entity values visible after a save without an extra query.
- **Alternatives considered**: Database-only defaults (values missing on the
  returned entity until reload), `LocalDateTime` (loses the offset), and manual
  application timestamps (easy to forget).

## 3. Repository implementation

- **Decision**: `ProductRepository` is an interface; `ProductRepositoryImpl` is
  an `@ApplicationScoped` class that uses Panache static queries. `save` calls
  `persist` for new entities and `merge` for existing ones; existence checks use
  `count`; slug lookup filters on `active = true`.
- **Rationale**: Matches the constitution's repository ownership rule and keeps
  Panache out of any future service or controller. Returning the managed entity
  keeps the interface simple.
- **Alternatives considered**: Active Record calls from callers (violates the
  layering rule), a generic repository (speculative abstraction), and
  `EntityManager` directly (Panache already provides the needed operations).

## 4. Test isolation and constraint verification

- **Decision**: Use `@QuarkusTest` with `@TestTransaction` on repository tests so
  each test rolls back. Force constraint checks with `flush()` and assert the
  rejection with `assertThrows`. Access lazy collections inside the
  transaction.
- **Rationale**: The test profile uses Dev Services with the `db/migration`
  location only, so `V900` seed data is absent; rollback keeps tests
  independent. Flushing is required for the database to evaluate unique and
  check constraints during the test.
- **Alternatives considered**: Deleting all rows between tests (manual and
  error-prone), a shared `@QuarkusTest` transaction without rollback (leaks
  state), and asserting at the service layer (no service exists in this slice).

## 5. Dev versus test data sources

- **Decision**: Keep `dev` on the compose PostgreSQL through
  `BGG_PRODUCTS_*` variables and keep `test` on Dev Services. `%dev` includes
  `db/dev` in the Flyway locations; `test` uses only `db/migration`.
- **Rationale**: This is the agreed platform topology and already implemented in
  `application.properties`. It gives developers realistic seed data while tests
  stay isolated and reproducible.
- **Alternatives considered**: Dev Services in dev (loses the shared
  per-service database), a shared test database (non-deterministic), and loading
  the seed in test (breaks SC-005).

## 6. Scope of interfaces and contracts

- **Decision**: Add no HTTP endpoint and no `contracts/` artifact in this slice.
- **Rationale**: The spec has no external interface. The products contract is
  created before the first HTTP story (STORY-002) and consolidated in STORY-006,
  per the contract-first decision.
- **Alternatives considered**: Drafting the full products contract now
  (premature and untestable without endpoints) and adding a placeholder contract
  (no consumer).
