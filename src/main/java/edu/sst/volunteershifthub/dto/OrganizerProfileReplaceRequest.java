package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;

/** The full editable state of a profile. The ID comes from the URL. */
public record OrganizerProfileReplaceRequest(
        @NotBlank
        @Size(max = 150)
        String organizationName,

        @NotBlank
        @Email
        @Size(max = 254)
        String email,

        @NotBlank
        @Size(max = 2000)
        String mission,

        @NotNull
        @Size(max = 20)
        Set<@NotBlank @Size(max = 50) String> causes
) {
}
