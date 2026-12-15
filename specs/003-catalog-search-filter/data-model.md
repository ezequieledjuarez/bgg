# Data Model: Public Catalog Search and Filters

No stored data changes. This feature adds an internal, per-request filter and
one repository read query over the existing schema from STORY-001.

## Internal filter record

`repository/ProductFilter` is a request-scoped query record. `null` means the
filter is absent; the service normalizes blank text to `null` before building
it.

| Field | Type | Source | Rules |
| --- | --- | --- | --- |
| `q` | `String` | `q` | Trimmed; blank ignored; max 200; contains match on name or publisher, case-insensitive; `%` and `_` are literal |
| `category` | `String` | `category` | Trimmed; blank ignored; max 80; exact membership in `product_category` |
| `tag` | `String` | `tag` | Trimmed; blank ignored; max 60; exact membership in `product_tag` |
| `language` | `String` | `language` | Trimmed; blank ignored; max 40; exact match |
| `minPrice` | `BigDecimal` | `minPrice` | Optional; `>= 0`; inclusive |
| `maxPrice` | `BigDecimal` | `maxPrice` | Optional; `>= 0`; inclusive; `>= minPrice` when both are present |
| `players` | `Integer` | `players` | Optional; `>= 1`; matches `minPlayers <= players <= maxPlayers`; products with absent player bounds never match |
| `year` | `Integer` | `year` | Optional; `1000 <= year <= current year + 1`; exact match |

## Query composition

The repository starts from `p.active = true` and appends, for each present
field, one fixed predicate with a named parameter:

```text
q:        (lower(p.name) like :q escape '\' or lower(p.publisher) like :q escape '\')
category: :category member of p.categories
tag:      :tag member of p.tags
language: p.language = :language
minPrice: p.price >= :minPrice
maxPrice: p.price <= :maxPrice
players:  p.minPlayers <= :players and p.maxPlayers >= :players
year:     p.publicationYear = :year
```

Predicates combine with `and`. Because collection filters are membership
subqueries, no join duplicates rows and `count` needs no `distinct`.

## Ordering and paging

The validated sort value maps to a fixed clause over the explicit `p` alias:

| Sort | Clause |
| --- | --- |
| `name` | `lower(p.name) asc, p.id asc` |
| `price_asc` | `p.price asc, p.id asc` |
| `price_desc` | `p.price desc, p.id asc` |
| `newest` | `p.createdAt desc, p.id desc` |

The repository counts the filtered query, pages the matching IDs, then
join-fetches categories and tags for those IDs. The `PageResult<Product>` and
`PageResponse<T>` shapes are unchanged.

## Validation summary

| Input | Rejection |
| --- | --- |
| Non-numeric `minPrice`, `maxPrice`, `players`, `year` | `400`, field error `must be a number` / `must be an integer` |
| Negative price | `400`, field error `must be greater than or equal to 0` |
| `minPrice > maxPrice` | `400`, field error on `maxPrice` |
| `players < 1` | `400`, field error `must be greater than or equal to 1` |
| `year` outside `1000..next year` | `400`, field error with the accepted range |
| Text above its maximum length | `400`, field error with the maximum |
| Invalid `page`, `size`, `sort` | `400` as in STORY-002 |

## Response

Unchanged `ProductSummaryPage`: `content`, `page`, `size`, `totalElements`,
`totalPages`, where `content` contains `ProductSummary` entries and totals
describe the filtered active set. An empty filtered set returns `200` with an
empty `content` array and zero totals.

## Error shape

Unchanged `ProblemDetail`: `type`, `title`, `status`, `detail`, `instance` and
an optional `errors` array of `{field, message}`. No product data is returned
with a rejected request.
