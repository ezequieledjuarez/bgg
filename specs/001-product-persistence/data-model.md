# Phase 1 Data Model: Product Catalog Persistence

**Feature**: `001-product-persistence` | **Date**: 2026-12-11

## Product

Maps the `product` table. Extends `PanacheEntityBase` with an explicit identity
identifier.

| Field | Java type | Column | Required | Rules |
| --- | --- | --- | --- | --- |
| `id` | `Long` | `id` | yes | `@Id @GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `sku` | `String` | `sku` | yes | unique, max 64, caller-provided |
| `slug` | `String` | `slug` | yes | unique, max 160, caller-provided |
| `name` | `String` | `name` | yes | max 200 |
| `description` | `String` | `description` | no | unbounded text |
| `price` | `BigDecimal` | `price` | yes | `NUMERIC(12,2)`, `>= 0`, ARS |
| `stock` | `Integer` | `stock` | yes | `>= 0`, defaults to 0 |
| `publisher` | `String` | `publisher` | no | max 120 |
| `publicationYear` | `Integer` | `publication_year` | no | no range check in the baseline |
| `minPlayers` | `Integer` | `min_players` | no | `> 0` when present |
| `maxPlayers` | `Integer` | `max_players` | no | `> 0` when present; `>= minPlayers` |
| `playingTimeMinutes` | `Integer` | `playing_time_minutes` | no | `> 0` when present |
| `weightGrams` | `Integer` | `weight_grams` | yes | `> 0`, physical box weight |
| `language` | `String` | `language` | no | max 40, free text |
| `active` | `Boolean` | `active` | yes | defaults to `true` |
| `createdAt` | `Instant` | `created_at` | yes | set on persist |
| `updatedAt` | `Instant` | `updated_at` | yes | set on persist and update |
| `categories` | `Set<String>` | `product_category` | no | element collection, trimmed, unique per product, max 80 |
| `tags` | `Set<String>` | `product_tag` | no | element collection, trimmed, unique per product, max 60 |

### Lifecycle

- **Create**: `@PrePersist` sets `createdAt` and `updatedAt`; the database
  identity assigns `id`.
- **Update**: `@PreUpdate` refreshes `updatedAt`.
- **Archive**: `active` is set to `false`; the row and its classifications
  remain stored.
- **Delete**: no hard delete in this feature; the schema cascades child rows if
  a deletion is ever added.

### Validation ownership

- The database enforces required values, uniqueness, check constraints and
  column lengths.
- The model trims category and tag values and de-duplicates them through a
  `Set`.
- No bean-validation or HTTP error mapping is added in this slice; constraint
  failures surface as persistence exceptions.

## Category assignment (`product_category`)

- **Owner**: `Product.categories` element collection.
- **Key**: `(product_id, category)`.
- **Value**: free-text label, max 80, case-sensitive as stored.
- **Relationship**: many labels per product; a label can appear on many
  products.
- **Delete behavior**: cascade with the owning product.

## Tag assignment (`product_tag`)

- **Owner**: `Product.tags` element collection.
- **Key**: `(product_id, tag)`.
- **Value**: free-text label, max 60, case-sensitive as stored.
- **Relationship**: many labels per product; a label can appear on many
  products.
- **Delete behavior**: cascade with the owning product.

## Repository contract

`org.ecommerce.bgg.repository.ProductRepository`

```java
Product save(Product product);
Optional<Product> findById(Long id);
Optional<Product> findActiveBySlug(String slug);
boolean existsBySku(String sku);
boolean existsBySlug(String slug);
```

`ProductRepositoryImpl` (`@ApplicationScoped`) owns the Panache calls. The model
never leaves the repository layer in this slice.

## Index coverage

The baseline already indexes the columns later stories filter on: `active`,
`publisher`, `publication_year`, `language`, `price`, `lower(name)`,
`product_category.category` and `product_tag.tag`. No new index is required.
