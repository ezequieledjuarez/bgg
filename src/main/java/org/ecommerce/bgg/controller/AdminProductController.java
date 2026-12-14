package org.ecommerce.bgg.controller;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponses;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.ecommerce.bgg.dto.PageResponse;
import org.ecommerce.bgg.dto.ProblemDetailResponse;
import org.ecommerce.bgg.dto.ProductAdminResponse;
import org.ecommerce.bgg.dto.ProductCreateRequest;
import org.ecommerce.bgg.dto.ProductUpdateRequest;
import org.ecommerce.bgg.service.AdminProductService;

@Path("/api/v1/admin/products")
@RolesAllowed("catalog-admin")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin Products")
public class AdminProductController {

    private final AdminProductService service;

    public AdminProductController(AdminProductService service) {
        this.service = service;
    }

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(
            summary = "List products for administrators",
            description = "Returns a paginated list of active and inactive products. "
                    + "Requires the Keycloak realm role catalog-admin.")
    @APIResponses({
            @APIResponse(responseCode = "200", description = "A page of active and inactive products"),
            @APIResponse(
                    responseCode = "400",
                    description = "Invalid pagination or sort value",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailResponse.class))),
            @APIResponse(
                    responseCode = "401",
                    description = "Missing or invalid bearer token",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailResponse.class))),
            @APIResponse(
                    responseCode = "403",
                    description = "Authenticated caller without the catalog-admin role",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailResponse.class)))
    })
    public PageResponse<ProductAdminResponse> list(
            @QueryParam("page") @DefaultValue("0") String page,
            @QueryParam("size") @DefaultValue("20") String size,
            @QueryParam("sort") @DefaultValue("name") String sort) {
        return service.list(page, size, sort);
    }

    @GET
    @Path("/{id}")
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(
            summary = "Get a product for administrators",
            description = "Returns one product, active or inactive. "
                    + "Requires the Keycloak realm role catalog-admin.")
    @APIResponses({
            @APIResponse(responseCode = "200", description = "The product admin representation"),
            @APIResponse(
                    responseCode = "401",
                    description = "Missing or invalid bearer token",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailResponse.class))),
            @APIResponse(
                    responseCode = "403",
                    description = "Authenticated caller without the catalog-admin role",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailResponse.class))),
            @APIResponse(
                    responseCode = "404",
                    description = "Unknown product identifier",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailResponse.class)))
    })
    public ProductAdminResponse detail(@PathParam("id") Long id) {
        return service.findById(id);
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(
            summary = "Create a product",
            description = "Creates a product. Requires the Keycloak realm role catalog-admin.")
    @APIResponses({
            @APIResponse(
                    responseCode = "201",
                    description = "The created product in its admin representation",
                    content = @Content(schema = @Schema(implementation = ProductAdminResponse.class))),
            @APIResponse(
                    responseCode = "400",
                    description = "Validation or malformed input",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailResponse.class))),
            @APIResponse(
                    responseCode = "401",
                    description = "Missing or invalid bearer token",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailResponse.class))),
            @APIResponse(
                    responseCode = "403",
                    description = "Authenticated caller without the catalog-admin role",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailResponse.class))),
            @APIResponse(
                    responseCode = "409",
                    description = "SKU or slug already exists",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailResponse.class)))
    })
    public Response create(ProductCreateRequest request) {
        return Response.status(Response.Status.CREATED)
                .entity(service.create(request))
                .build();
    }

    @PUT
    @Path("/{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(
            summary = "Replace a product",
            description = "Replaces the full product representation, including its final active state. "
                    + "Requires the Keycloak realm role catalog-admin.")
    @APIResponses({
            @APIResponse(responseCode = "200", description = "The updated product admin representation"),
            @APIResponse(
                    responseCode = "400",
                    description = "Validation or malformed input",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailResponse.class))),
            @APIResponse(
                    responseCode = "401",
                    description = "Missing or invalid bearer token",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailResponse.class))),
            @APIResponse(
                    responseCode = "403",
                    description = "Authenticated caller without the catalog-admin role",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailResponse.class))),
            @APIResponse(
                    responseCode = "404",
                    description = "Unknown product identifier",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailResponse.class))),
            @APIResponse(
                    responseCode = "409",
                    description = "SKU or slug already belongs to another product",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailResponse.class)))
    })
    public ProductAdminResponse update(@PathParam("id") Long id, ProductUpdateRequest request) {
        return service.update(id, request);
    }

    @DELETE
    @Path("/{id}")
    @Operation(
            summary = "Archive a product",
            description = "Soft-deletes a product by setting active to false. The operation is idempotent. "
                    + "Requires the Keycloak realm role catalog-admin.")
    @APIResponses({
            @APIResponse(responseCode = "204", description = "The product is archived"),
            @APIResponse(
                    responseCode = "401",
                    description = "Missing or invalid bearer token",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailResponse.class))),
            @APIResponse(
                    responseCode = "403",
                    description = "Authenticated caller without the catalog-admin role",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailResponse.class))),
            @APIResponse(
                    responseCode = "404",
                    description = "Unknown product identifier",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailResponse.class)))
    })
    public Response archive(@PathParam("id") Long id) {
        service.archive(id);
        return Response.noContent().build();
    }
}
