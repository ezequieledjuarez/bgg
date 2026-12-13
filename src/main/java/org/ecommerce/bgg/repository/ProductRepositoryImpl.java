package org.ecommerce.bgg.repository;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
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
        if (product.id == null) {
            product.persist();
            return product;
        }
        return Product.getEntityManager().merge(product);
    }

    @Override
    public Optional<Product> findById(Long id) {
        return Product.findByIdOptional(id);
    }

    @Override
    public Optional<Product> findActiveBySlug(String slug) {
        return Product.<Product>find("slug = ?1 and active = true", slug).firstResultOptional();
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
    public PageResult<Product> findActivePage(int page, int size, String sort) {
        String order = orderBy(sort);
        long total = Product.count("active = true");
        int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
        List<Long> ids = Product.<Product>find("active = true order by " + order)
                .page(page, size)
                .list()
                .stream()
                .map(product -> product.id)
                .toList();
        if (ids.isEmpty()) {
            return new PageResult<>(List.of(), page, size, total, totalPages);
        }
        List<Product> fetched = Product.<Product>find(
                "select p from Product p left join fetch p.categories left join fetch p.tags where p.id in ?1",
                ids).list();
        Map<Long, Product> byId = new HashMap<>();
        for (Product product : fetched) {
            byId.put(product.id, product);
        }
        List<Product> content = ids.stream().map(byId::get).toList();
        return new PageResult<>(content, page, size, total, totalPages);
    }

    private static String orderBy(String sort) {
        return switch (sort) {
            case "name" -> "lower(name) asc, id asc";
            case "price_asc" -> "price asc, id asc";
            case "price_desc" -> "price desc, id asc";
            case "newest" -> "createdAt desc, id desc";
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
