package edu.sst.volunteershifthub.dto;

import java.util.List;

/** A shift as returned to API clients. The owner is exposed only by ID. */
public record VolunteerShiftResponse(
        Long id,
        String title,
        String description,
        List<String> tags,
        Long ownerId
) {
}
