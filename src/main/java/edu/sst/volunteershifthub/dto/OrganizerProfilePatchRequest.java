package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Set;

/** Fields to change. A field that is omitted or null keeps its stored value. */
public record OrganizerProfilePatchRequest(
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank")
        @Size(max = 150)
        String organizationName,

        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank")
        @Email
        @Size(max = 254)
        String email,

        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank")
        @Size(max = 2000)
        String mission,

        @Size(max = 20)
        Set<@NotBlank @Size(max = 50) String> causes
) {
}
