package org.ecommerce.bgg.service;

import org.ecommerce.bgg.dto.PageResponse;
import org.ecommerce.bgg.dto.ProductSummaryResponse;

public interface ProductService {

    PageResponse<ProductSummaryResponse> browse(
            String page,
            String size,
            String sort,
            String q,
            String category,
            String tag,
            String language,
            String minPrice,
            String maxPrice,
            String players,
            String year);
}
