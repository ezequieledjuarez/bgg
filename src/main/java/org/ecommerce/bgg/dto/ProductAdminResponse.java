package org.ecommerce.bgg.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ProductAdminResponse(
        Long id,
        String sku,
        String slug,
        String name,
        String description,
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
        List<String> tags,
        Boolean active,
        Instant createdAt,
        Instant updatedAt) {
}
