package org.ecommerce.bgg.repository;

import java.util.Optional;
import org.ecommerce.bgg.model.Product;

public interface ProductRepository {

    Product save(Product product);

    Optional<Product> findById(Long id);

    Optional<Product> findActiveBySlug(String slug);

    boolean existsBySku(String sku);

    boolean existsBySlug(String slug);

    boolean existsBySkuAndIdNot(String sku, Long id);

    boolean existsBySlugAndIdNot(String slug, Long id);

    PageResult<Product> findActivePage(ProductFilter filter, int page, int size, String sort);

    PageResult<Product> findAdminPage(int page, int size, String sort);
}
