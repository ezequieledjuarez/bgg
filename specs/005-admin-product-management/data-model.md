# Data Model: Admin Product Management

## Stored model

No schema change. `Product` keeps the existing fields and collections:

- `id`, `sku`, `slug`, `name`, `description`, `price`, `stock`
- `publisher`, `publicationYear`, `minPlayers`, `maxPlayers`,
  `playingTimeMinutes`, `weightGrams`, `language`
- `categories`, `tags`, `active`, `createdAt`, `updatedAt`

`sku` and `slug` are unique for active and inactive rows.

## Request records

### ProductCreateRequest

| Field | Type | Validation |
| --- | --- | --- |
| `sku` | string | required, pattern `[A-Za-z0-9][A-Za-z0-9_-]{0,63}` |
| `slug` | string | required, pattern `[a-z0-9]+(?:-[a-z0-9]+)*`, max 160 |
| `name` | string | required, max 200 |
| `description` | string? | max 10000 |
| `price` | decimal | required, >= 0, at most 2 decimals |
| `stock` | integer | required, >= 0 |
| `publisher` | string? | max 120 |
| `publicationYear` | integer? | >= 1000, <= current year + 1 |
| `minPlayers` | integer? | > 0 |
| `maxPlayers` | integer? | > 0, >= `minPlayers` |
| `playingTimeMinutes` | integer? | > 0 |
| `weightGrams` | integer | required, > 0 |
| `language` | string? | max 40 |
| `categories` | string set? | each trimmed, non-blank, max 80 |
| `tags` | string set? | each trimmed, non-blank, max 60 |
| `active` | boolean? | defaults to `true` |

### ProductUpdateRequest

Same fields, but `active` is required and represents the final state.

## Response record

`ProductAdminResponse` returns every stored field, including `sku`, `active`,
`createdAt` and `updatedAt`, with categories and tags sorted for stable output.

## Mappings

- `ProductMapper.toAdmin(Product)` maps the stored model to the admin response.
- Create builds a new `Product`; update replaces every mutable field on the
  existing row, including the final `active` state.
- Archive sets `active=false`; it does not delete the row or its collections.

## Validation order

1. Jakarta Validation on the request record.
2. Cross-field checks: player range and publication-year upper bound.
3. Trim and de-duplicate collection values.
4. Uniqueness checks, excluding the current row on update.
5. Persist and map the response.
