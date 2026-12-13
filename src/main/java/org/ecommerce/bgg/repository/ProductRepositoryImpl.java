package org.ecommerce.bgg.repository;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.LinkedHashSet;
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
