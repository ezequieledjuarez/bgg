package org.ecommerce.bgg.mapper;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Set;
import org.ecommerce.bgg.dto.ProductAdminResponse;
import org.ecommerce.bgg.dto.ProductDetailResponse;
import org.ecommerce.bgg.dto.ProductSummaryResponse;
import org.ecommerce.bgg.model.Product;

@ApplicationScoped
public class ProductMapper {

    public ProductDetailResponse toDetail(Product product) {
        return new ProductDetailResponse(
                product.id,
                product.slug,
                product.name,
                product.description,
                product.price,
                product.stock,
                product.publisher,
                product.publicationYear,
                product.minPlayers,
                product.maxPlayers,
                product.playingTimeMinutes,
                product.weightGrams,
                product.language,
                sorted(product.categories),
                sorted(product.tags));
    }

    public ProductAdminResponse toAdmin(Product product) {
        return new ProductAdminResponse(
                product.id,
                product.sku,
                product.slug,
                product.name,
                product.description,
                product.price,
                product.stock,
                product.publisher,
                product.publicationYear,
                product.minPlayers,
                product.maxPlayers,
                product.playingTimeMinutes,
                product.weightGrams,
                product.language,
                sorted(product.categories),
                sorted(product.tags),
                product.active,
                product.createdAt,
                product.updatedAt);
    }

    public ProductSummaryResponse toSummary(Product product) {
        return new ProductSummaryResponse(
                product.id,
                product.slug,
                product.name,
                product.price,
                product.stock,
                product.publisher,
                product.publicationYear,
                product.minPlayers,
                product.maxPlayers,
                product.playingTimeMinutes,
                product.weightGrams,
                product.language,
                sorted(product.categories),
                sorted(product.tags));
    }

    private static List<String> sorted(Set<String> values) {
        return values == null ? List.of() : values.stream().sorted().toList();
    }
}
