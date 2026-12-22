package edu.sst.volunteershifthub.dto;

import java.util.List;

/** A profile as returned to API clients. Causes are sorted alphabetically. */
public record OrganizerProfileResponse(
        Long id,
        String organizationName,
        String email,
        String mission,
        List<String> causes
) {
}
