package edu.sst.volunteershifthub.service;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Keeps stored tags and search input in the same trimmed, lower-case form. */
final class TagNormalizer {

    private TagNormalizer() {
    }

    static Set<String> normalizeAll(Set<String> tags) {
        Set<String> normalized = new HashSet<>();
        for (String tag : tags) {
            normalized.add(normalize(tag));
        }
        return normalized;
    }

    static String normalizeSearch(String tag) {
        if (tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tag must not be blank");
        }
        return normalize(tag);
    }

    private static String normalize(String tag) {
        return tag.strip().toLowerCase(Locale.ROOT);
    }
}
