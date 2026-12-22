package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;

/** The full editable state of a shift. The ID comes from the URL. */
public record VolunteerShiftReplaceRequest(
        @NotBlank
        @Size(max = 150)
        String title,

        @NotBlank
        @Size(max = 2000)
        String description,

        @NotNull
        @Size(max = 20)
        Set<@NotBlank @Size(max = 50) String> tags,

        @NotNull
        Long ownerId
) {
}
