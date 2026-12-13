package org.ecommerce.bgg.mapper;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Set;
import org.ecommerce.bgg.dto.ProductSummaryResponse;
import org.ecommerce.bgg.model.Product;

@ApplicationScoped
public class ProductMapper {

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
