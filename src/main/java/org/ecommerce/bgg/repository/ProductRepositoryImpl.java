package org.ecommerce.bgg.repository;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.ecommerce.bgg.model.Product;

@ApplicationScoped
public class ProductRepositoryImpl implements ProductRepository {

    @Override
    public Product save(Product product) {
        normalize(product.categories);
        normalize(product.tags);
        Product saved;
        if (product.id == null) {
            product.persist();
            saved = product;
        } else {
            saved = Product.getEntityManager().merge(product);
        }
        Product.getEntityManager().flush();
        return saved;
    }

    @Override
    public Optional<Product> findById(Long id) {
        return Product.<Product>find(
                "select distinct p from Product p left join fetch p.categories "
                        + "left join fetch p.tags where p.id = ?1",
                id).firstResultOptional();
    }

    @Override
    public Optional<Product> findActiveBySlug(String slug) {
        return Product.<Product>find(
                "select distinct p from Product p left join fetch p.categories "
                        + "left join fetch p.tags where p.slug = ?1 and p.active = true",
                slug).firstResultOptional();
    }

    @Override
    public boolean existsBySku(String sku) {
        return Product.count("sku", sku) > 0;
    }

    @Override
    public boolean existsBySlug(String slug) {
        return Product.count("slug", slug) > 0;
    }

    @Override
    public boolean existsBySkuAndIdNot(String sku, Long id) {
        return Product.count("sku = ?1 and id <> ?2", sku, id) > 0;
    }

    @Override
    public boolean existsBySlugAndIdNot(String slug, Long id) {
        return Product.count("slug = ?1 and id <> ?2", slug, id) > 0;
    }

    @Override
    public PageResult<Product> findActivePage(ProductFilter filter, int page, int size, String sort) {
        Map<String, Object> params = new HashMap<>();
        String baseQuery = "select p from Product p where " + where(filter, params);
        long total = Product.<Product>find(baseQuery, params).count();
        int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
        List<Long> ids = Product.<Product>find(baseQuery + " order by " + orderBy(sort), params)
                .page(page, size)
                .list()
                .stream()
                .map(product -> product.id)
                .toList();
        return fetchPage(ids, page, size, total, totalPages);
    }

    @Override
    public PageResult<Product> findAdminPage(int page, int size, String sort) {
        long total = Product.count();
        int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
        List<Long> ids = Product.<Product>find("select p from Product p order by " + orderBy(sort))
                .page(page, size)
                .list()
                .stream()
                .map(product -> product.id)
                .toList();
        return fetchPage(ids, page, size, total, totalPages);
    }

    private static PageResult<Product> fetchPage(List<Long> ids, int page, int size, long total, int totalPages) {
        if (ids.isEmpty()) {
            return new PageResult<>(List.of(), page, size, total, totalPages);
        }
        List<Product> fetched = Product.<Product>find(
                "select distinct p from Product p left join fetch p.categories "
                        + "left join fetch p.tags where p.id in ?1",
                ids).list();
        Map<Long, Product> byId = new HashMap<>();
        for (Product product : fetched) {
            byId.put(product.id, product);
        }
        List<Product> content = ids.stream().map(byId::get).toList();
        return new PageResult<>(content, page, size, total, totalPages);
    }

    private static String where(ProductFilter filter, Map<String, Object> params) {
        StringBuilder where = new StringBuilder("p.active = true");
        if (filter.q() != null) {
            where.append(" and (lower(p.name) like :q escape '\\' or lower(p.publisher) like :q escape '\\')");
            params.put("q", "%" + escapeLike(filter.q().toLowerCase(Locale.ROOT)) + "%");
        }
        if (filter.category() != null) {
            where.append(" and :category member of p.categories");
            params.put("category", filter.category());
        }
        if (filter.tag() != null) {
            where.append(" and :tag member of p.tags");
            params.put("tag", filter.tag());
        }
        if (filter.language() != null) {
            where.append(" and p.language = :language");
            params.put("language", filter.language());
        }
        if (filter.minPrice() != null) {
            where.append(" and p.price >= :minPrice");
            params.put("minPrice", filter.minPrice());
        }
        if (filter.maxPrice() != null) {
            where.append(" and p.price <= :maxPrice");
            params.put("maxPrice", filter.maxPrice());
        }
        if (filter.players() != null) {
            where.append(" and p.minPlayers <= :players and p.maxPlayers >= :players");
            params.put("players", filter.players());
        }
        if (filter.year() != null) {
            where.append(" and p.publicationYear = :year");
            params.put("year", filter.year());
        }
        return where.toString();
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static String orderBy(String sort) {
        return switch (sort) {
            case "name" -> "lower(p.name) asc, p.id asc";
            case "price_asc" -> "p.price asc, p.id asc";
            case "price_desc" -> "p.price desc, p.id asc";
            case "newest" -> "p.createdAt desc, p.id desc";
            default -> throw new IllegalArgumentException("Unsupported sort: " + sort);
        };
    }

    private static void normalize(Set<String> values) {
        if (values == null) {
            return;
        }
        Set<String> normalized = new LinkedHashSet<>();
        for (String value : values) {
            if (value == null) {
                continue;
            }
            String trimmed = value.trim();
            if (!trimmed.isEmpty()) {
                normalized.add(trimmed);
            }
        }
        values.clear();
        values.addAll(normalized);
    }
}
