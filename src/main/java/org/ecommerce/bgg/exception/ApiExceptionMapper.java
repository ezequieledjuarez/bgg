package org.ecommerce.bgg.exception;

import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.ecommerce.bgg.dto.ProblemDetailResponse;

@Provider
public class ApiExceptionMapper implements ExceptionMapper<ApiException> {

    @Context
    UriInfo uriInfo;

    @Override
    public Response toResponse(ApiException exception) {
        String instance = uriInfo == null ? null : uriInfo.getRequestUri().toString();
        ProblemDetailResponse body = new ProblemDetailResponse(
                "about:blank",
                exception.title(),
                exception.status(),
                exception.detail(),
                instance,
                exception.errors());
        return Response.status(exception.status())
                .type("application/problem+json")
                .entity(body)
                .build();
    }
}
