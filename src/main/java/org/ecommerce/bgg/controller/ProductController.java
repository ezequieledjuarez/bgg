package org.ecommerce.bgg.controller;

import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponses;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.ecommerce.bgg.dto.PageResponse;
import org.ecommerce.bgg.dto.ProblemDetailResponse;
import org.ecommerce.bgg.dto.ProductDetailResponse;
import org.ecommerce.bgg.dto.ProductSummaryResponse;
import org.ecommerce.bgg.service.ProductService;

@Path("/api/v1/products")
@Tag(name = "Products")
public class ProductController {

    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @GET
    @Path("/{slug}")
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(
            summary = "Get an active product by slug",
            description = "Returns the public detail of one active product. "
                    + "Unknown and inactive slugs return the same not-found problem. "
                    + "No authentication is required.")
    @APIResponses({
            @APIResponse(responseCode = "200", description = "The public detail of an active product"),
            @APIResponse(
                    responseCode = "404",
                    description = "No active product matches the slug",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailResponse.class)))
    })
    public ProductDetailResponse detail(@PathParam("slug") String slug) {
        return service.findPublicBySlug(slug);
    }

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(
            summary = "Browse, search and filter active products",
            description = "Returns a paginated list of active products matching the supplied "
                    + "search and filters. No authentication is required.")
    @APIResponses({
            @APIResponse(responseCode = "200", description = "A page of active products"),
            @APIResponse(
                    responseCode = "400",
                    description = "Invalid page, size, sort or filter value",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailResponse.class)))
    })
    public PageResponse<ProductSummaryResponse> browse(
            @QueryParam("page") @DefaultValue("0") String page,
            @QueryParam("size") @DefaultValue("20") String size,
            @QueryParam("sort") @DefaultValue("name") String sort,
            @QueryParam("q") String q,
            @QueryParam("category") String category,
            @QueryParam("tag") String tag,
            @QueryParam("language") String language,
            @QueryParam("minPrice") String minPrice,
            @QueryParam("maxPrice") String maxPrice,
            @QueryParam("players") String players,
            @QueryParam("year") String year) {
        return service.browse(
                page, size, sort, q, category, tag, language, minPrice, maxPrice, players, year);
    }
}
