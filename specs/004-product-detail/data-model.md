# Data Model: Product Detail by Public Slug

No stored data changes. This feature reads the existing `product`,
`product_category` and `product_tag` tables from STORY-001 and returns a public
projection.

## Lookup

```text
select distinct p
from Product p
left join fetch p.categories
left join fetch p.tags
where p.slug = :slug and p.active = true
```

The query uses the unique `slug` index and returns at most one product. The
fetches make `categories` and `tags` available for mapping without a second
query or an open lazy session.

## Response record

`dto/ProductDetailResponse`:

| Field | Type | Source | Rules |
| --- | --- | --- | --- |
| `id` | `Long` | `product.id` | Public identifier |
| `slug` | `String` | `product.slug` | Public identifier |
| `name` | `String` | `product.name` | Required |
| `description` | `String` | `product.description` | Optional; `null` when absent |
| `price` | `BigDecimal` | `product.price` | Amount in ARS |
| `stock` | `Integer` | `product.stock` | Informational |
| `publisher` | `String` | `product.publisher` | Optional |
| `publicationYear` | `Integer` | `product.publicationYear` | Optional |
| `minPlayers` | `Integer` | `product.minPlayers` | Optional |
| `maxPlayers` | `Integer` | `product.maxPlayers` | Optional |
| `playingTimeMinutes` | `Integer` | `product.playingTimeMinutes` | Optional |
| `weightGrams` | `Integer` | `product.weightGrams` | Required |
| `language` | `String` | `product.language` | Optional |
| `categories` | `List<String>` | `product.categories` | Sorted; empty when none |
| `tags` | `List<String>` | `product.tags` | Sorted; empty when none |

`sku`, `active`, `createdAt` and `updatedAt` are intentionally absent.

## Absence

| Situation | Result |
| --- | --- |
| Unknown slug | `404 application/problem+json` with no product data |
| Inactive product | The same `404` problem |
| Active product without optional attributes | `200` with `null` optional fields and empty collections |
| Active product with categories and tags | `200` with sorted collections |

## Error shape

Unchanged `ProblemDetail`: `type`, `title`, `status`, `detail`, `instance` and an
optional `errors` array. Detail not-found responses have no product fields.
