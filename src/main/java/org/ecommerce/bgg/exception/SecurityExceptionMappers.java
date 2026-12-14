package org.ecommerce.bgg.exception;

import io.quarkus.security.AuthenticationFailedException;
import io.quarkus.security.ForbiddenException;
import io.quarkus.security.UnauthorizedException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import org.ecommerce.bgg.dto.ProblemDetailResponse;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

@ApplicationScoped
public class SecurityExceptionMappers {

    private static final int PRIORITY = 4999;

    @ServerExceptionMapper(value = UnauthorizedException.class, priority = PRIORITY)
    public Response unauthorized(UnauthorizedException exception, UriInfo uriInfo) {
        return unauthorizedResponse(uriInfo);
    }

    @ServerExceptionMapper(value = AuthenticationFailedException.class, priority = PRIORITY)
    public Response authenticationFailed(AuthenticationFailedException exception, UriInfo uriInfo) {
        return unauthorizedResponse(uriInfo);
    }

    @ServerExceptionMapper(value = ForbiddenException.class, priority = PRIORITY)
    public Response forbidden(ForbiddenException exception, UriInfo uriInfo) {
        return problem(403, "Forbidden", "Access denied", uriInfo);
    }

    private static Response unauthorizedResponse(UriInfo uriInfo) {
        return Response.status(401)
                .header("WWW-Authenticate", "Bearer")
                .type("application/problem+json")
                .entity(body(401, "Unauthorized", "Authentication required", uriInfo))
                .build();
    }

    private static Response problem(int status, String title, String detail, UriInfo uriInfo) {
        return Response.status(status)
                .type("application/problem+json")
                .entity(body(status, title, detail, uriInfo))
                .build();
    }

    private static ProblemDetailResponse body(int status, String title, String detail, UriInfo uriInfo) {
        return new ProblemDetailResponse(
                "about:blank",
                title,
                status,
                detail,
                uriInfo == null ? null : uriInfo.getRequestUri().toString(),
                null);
    }
}
