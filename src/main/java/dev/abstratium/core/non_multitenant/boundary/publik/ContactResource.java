package dev.abstratium.core.non_multitenant.boundary.publik;

import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import dev.abstratium.core.filter.RateLimited;
import dev.abstratium.core.non_multitenant.entity.Contact;
import dev.abstratium.core.non_multitenant.service.ContactService;
import dev.abstratium.core.util.ClientIpUtil;
import io.vertx.ext.web.RoutingContext;
import jakarta.annotation.security.PermitAll;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/**
 * Public contact form endpoint. Anonymous visitors may submit a message which
 * is persisted for audit purposes and forwarded to the site operator by email.
 *
 * <p>Unauthenticated and exempt from CSRF protection (the CSRF filter only
 * guards /api/**). Abuse is mitigated by IP-based rate limiting and bean
 * validation.
 */
@Path("/public/contact")
@PermitAll
@Tag(name = "API", description = "Public API endpoints")
public class ContactResource {

    @Inject
    ContactService contactService;

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    @RateLimited(maxRequests = 5, windowSeconds = 600)
    public Response submit(@NotNull @Valid ContactRequest request,
            @Context HttpHeaders headers,
            @Context RoutingContext routingContext) {

        Contact contact = new Contact();
        contact.setName(request.name());
        contact.setCountry(request.country());
        contact.setEmail(request.email());
        contact.setQuery(request.query());
        contact.setContext(request.context());
        contact.setIpAddress(ClientIpUtil.extractIpAddress(headers, routingContext));

        contactService.submit(contact);

        return Response.status(Response.Status.CREATED)
                .entity(new ContactResponse(contact.getId()))
                .build();
    }
}
