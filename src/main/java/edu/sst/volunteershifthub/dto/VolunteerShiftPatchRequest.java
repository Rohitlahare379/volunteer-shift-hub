package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Set;

/** Fields to change. A field that is omitted or null keeps its stored value. */
public record VolunteerShiftPatchRequest(
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank")
        @Size(max = 150)
        String title,

        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank")
        @Size(max = 2000)
        String description,

        @Size(max = 20)
        Set<@NotBlank @Size(max = 50) String> tags,

        Long ownerId
) {
}
