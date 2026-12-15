# Data Model: Public Catalog Browse

This feature is read-only. It adds no table, column, index or migration; it
reads the STORY-001 entities and exposes API shapes.

## Persisted source (unchanged)

- **Product** (`product`): `id`, `sku`, `slug`, `name`, `description`, `price`,
  `stock`, `publisher`, `publication_year`, `min_players`, `max_players`,
  `playing_time_minutes`, `weight_grams`, `language`, `active`, `created_at`,
  `updated_at`.
- **Product categories** (`product_category`): `product_id`, `category`.
- **Product tags** (`product_tag`): `product_id`, `tag`.

Public browse filters `active = true` and never exposes `sku`, `description`,
`active`, `created_at` or `updated_at`.

## API records

### `ProductSummaryResponse`

| Field | Type | Source | Rules |
| --- | --- | --- | --- |
| `id` | `Long` | `product.id` | required |
| `slug` | `String` | `product.slug` | required, max 160 |
| `name` | `String` | `product.name` | required, max 200 |
| `price` | `BigDecimal` | `product.price` | required, ARS amount |
| `stock` | `Integer` | `product.stock` | required, `>= 0` |
| `publisher` | `String` | `product.publisher` | optional, max 120 |
| `publicationYear` | `Integer` | `product.publicationYear` | optional |
| `minPlayers` | `Integer` | `product.minPlayers` | optional |
| `maxPlayers` | `Integer` | `product.maxPlayers` | optional |
| `playingTimeMinutes` | `Integer` | `product.playingTimeMinutes` | optional |
| `weightGrams` | `Integer` | `product.weightGrams` | required, `> 0` |
| `language` | `String` | `product.language` | optional, max 40 |
| `categories` | `List<String>` | `product.categories` | sorted, may be empty |
| `tags` | `List<String>` | `product.tags` | sorted, may be empty |

Optional columns may be `null`; collection fields are always arrays.

### `PageResponse<T>` (generic)

| Field | Type | Rules |
| --- | --- | --- |
| `content` | `List<T>` | required, may be empty |
| `page` | `int` | required, 0-based |
| `size` | `int` | required, 1..100 |
| `totalElements` | `long` | required, `>= 0` |
| `totalPages` | `int` | required, `0` when empty |

`totalPages = ceil(totalElements / size)`, or `0` when there are no matches.
A page beyond the last page returns an empty `content` with unchanged totals.

### `ProblemDetailResponse`

| Field | Type | Rules |
| --- | --- | --- |
| `type` | `String` | required; `about:blank` for generic errors |
| `title` | `String` | required; e.g. `Bad Request` |
| `status` | `int` | required; `400` for this feature |
| `detail` | `String` | optional human-readable summary |
| `instance` | `String` | optional request URI |
| `errors` | `List<FieldViolation>` | optional field-level messages |

`FieldViolation` has `field` and `message` (both required).

## Internal records

### `PageResult<T>`

Repository return type that keeps Panache and entity details out of the
controller. Fields: `content` (`List<T>`), `page`, `size`, `totalElements`,
`totalPages`. The service maps `T = Product` to `ProductSummaryResponse`.

## Validation rules

| Input | Rule | Failure |
| --- | --- | --- |
| `page` | integer, `>= 0`; default `0` | 400 problem details |
| `size` | integer, `1..100`; default `20` | 400 problem details |
| `sort` | one of `name`, `price_asc`, `price_desc`, `newest`; default `name` | 400 problem details |
| non-numeric `page`/`size` | rejected | 400 problem details |

All validation happens before the repository query, so a rejected request
returns no product data.

## Ordering

| `sort` | JPQL order clause |
| --- | --- |
| `name` (default) | `lower(name) asc, id asc` |
| `price_asc` | `price asc, id asc` |
| `price_desc` | `price desc, id asc` |
| `newest` | `createdAt desc, id desc` |

The `id` tie-breaker makes paging deterministic when products share a name,
price or creation instant.

## Relationships

A page is `ProductSummaryResponse` records produced from `Product` entities; the
page envelope has no persistence identity. Categories and tags are flattened
from the product's element collections into sorted lists.
