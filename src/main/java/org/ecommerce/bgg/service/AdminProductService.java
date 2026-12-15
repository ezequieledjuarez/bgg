package org.ecommerce.bgg.service;

import org.ecommerce.bgg.dto.PageResponse;
import org.ecommerce.bgg.dto.ProductAdminResponse;
import org.ecommerce.bgg.dto.ProductCreateRequest;
import org.ecommerce.bgg.dto.ProductUpdateRequest;

public interface AdminProductService {

    PageResponse<ProductAdminResponse> list(String page, String size, String sort);

    ProductAdminResponse findById(Long id);

    ProductAdminResponse create(ProductCreateRequest request);

    ProductAdminResponse update(Long id, ProductUpdateRequest request);

    void archive(Long id);
}
