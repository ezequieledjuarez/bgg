package org.ecommerce.bgg.dto;

import java.math.BigDecimal;
import java.util.List;

public record ProductSummaryResponse(
        Long id,
        String slug,
        String name,
        BigDecimal price,
        Integer stock,
        String publisher,
        Integer publicationYear,
        Integer minPlayers,
        Integer maxPlayers,
        Integer playingTimeMinutes,
        Integer weightGrams,
        String language,
        List<String> categories,
        List<String> tags) {
}
