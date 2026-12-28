package dev.abstratium.core.non_multitenant.boundary.publik;

import io.quarkus.runtime.annotations.RegisterForReflection;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload of a public contact form submission.
 */
@RegisterForReflection
public record ContactRequest(

        @NotBlank
        @Size(max = 255)
        String name,

        @NotBlank
        @Size(max = 100)
        String country,

        @NotBlank
        @Email
        @Size(max = 255)
        String email,

        @NotBlank
        @Size(max = 5000)
        String query,

        @Size(max = 100)
        String context
) {
}
