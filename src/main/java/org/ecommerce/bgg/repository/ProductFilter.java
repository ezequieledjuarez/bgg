package org.ecommerce.bgg.repository;

import java.math.BigDecimal;

public record ProductFilter(
        String q,
        String category,
        String tag,
        String language,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        Integer players,
        Integer year) {
}
