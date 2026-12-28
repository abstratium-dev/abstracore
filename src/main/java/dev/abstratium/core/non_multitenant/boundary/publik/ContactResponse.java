package dev.abstratium.core.non_multitenant.boundary.publik;

import io.quarkus.runtime.annotations.RegisterForReflection;

/**
 * Response returned after a contact form submission was accepted.
 */
@RegisterForReflection
public record ContactResponse(String id) {
}
