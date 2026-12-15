package org.ecommerce.bgg.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.Set;

public record ProductUpdateRequest(
        @NotBlank
        @Pattern(regexp = "[A-Za-z0-9][A-Za-z0-9_-]{0,63}", message = "must match [A-Za-z0-9][A-Za-z0-9_-]{0,63}")
        String sku,
        @NotBlank
        @Pattern(regexp = "[a-z0-9]+(?:-[a-z0-9]+)*", message = "must be lowercase words separated by hyphens")
        @Size(max = 160)
        String slug,
        @NotBlank
        @Size(max = 200)
        String name,
        @Size(max = 10000)
        String description,
        @NotNull
        @DecimalMin(value = "0.00")
        @Digits(integer = 10, fraction = 2, message = "must have at most 2 decimals")
        BigDecimal price,
        @NotNull
        @Min(0)
        Integer stock,
        @Size(max = 120)
        String publisher,
        @Min(1000)
        Integer publicationYear,
        @Min(1)
        Integer minPlayers,
        @Min(1)
        Integer maxPlayers,
        @Min(1)
        Integer playingTimeMinutes,
        @NotNull
        @Min(1)
        Integer weightGrams,
        @Size(max = 40)
        String language,
        Set<@NotBlank @Size(max = 80) String> categories,
        Set<@NotBlank @Size(max = 60) String> tags,
        @NotNull
        Boolean active) {
}
