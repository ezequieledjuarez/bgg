package org.ecommerce.bgg.exception;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import org.ecommerce.bgg.dto.ProblemDetailResponse;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;
import tools.jackson.databind.exc.MismatchedInputException;

@ApplicationScoped
public class RequestExceptionMappers {

    private static final int PRIORITY = 4999;

    @ServerExceptionMapper(value = BadRequestException.class, priority = PRIORITY)
    public Response badRequest(BadRequestException exception, UriInfo uriInfo) {
        return problem("Malformed request", uriInfo);
    }

    @ServerExceptionMapper(value = MismatchedInputException.class, priority = PRIORITY)
    public Response mismatchedInput(MismatchedInputException exception, UriInfo uriInfo) {
        return problem("Malformed request", uriInfo);
    }

    @ServerExceptionMapper(value = WebApplicationException.class, priority = PRIORITY)
    public Response webApplication(WebApplicationException exception, UriInfo uriInfo) {
        Response response = exception.getResponse();
        if (response.getStatus() == 400) {
            return problem("Malformed request", uriInfo);
        }
        return response;
    }

    private static Response problem(String detail, UriInfo uriInfo) {
        return Response.status(400)
                .type("application/problem+json")
                .entity(new ProblemDetailResponse(
                        "about:blank",
                        "Bad Request",
                        400,
                        detail,
                        uriInfo == null ? null : uriInfo.getRequestUri().toString(),
                        null))
                .build();
    }
}
