package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class OrganizerProfileService {

    private final OrganizerProfileRepository profileRepository;

    public OrganizerProfileService(OrganizerProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Transactional
    public OrganizerProfileResponse create(OrganizerProfileCreateRequest request) {
        String email = normalizeEmail(request.email());
        requireEmailAvailable(email, null);

        OrganizerProfile profile = new OrganizerProfile();
        profile.setOrganizationName(request.organizationName().strip());
        profile.setEmail(email);
        profile.setMission(request.mission().strip());
        profile.setCauses(TagNormalizer.normalizeAll(request.causes()));
        return toResponse(save(profile));
    }

    public List<OrganizerProfileResponse> findAll() {
        return profileRepository.findAll().stream().map(this::toResponse).toList();
    }

    public OrganizerProfileResponse findById(Long id) {
        return toResponse(getProfile(id));
    }

    @Transactional
    public OrganizerProfileResponse replace(Long id, OrganizerProfileReplaceRequest request) {
        OrganizerProfile profile = getProfile(id);
        String email = normalizeEmail(request.email());
        requireEmailAvailable(email, id);

        profile.setOrganizationName(request.organizationName().strip());
        profile.setEmail(email);
        profile.setMission(request.mission().strip());
        profile.setCauses(TagNormalizer.normalizeAll(request.causes()));
        return toResponse(save(profile));
    }

    /** Changes only the supplied fields; null means "not supplied". */
    @Transactional
    public OrganizerProfileResponse patch(Long id, OrganizerProfilePatchRequest request) {
        OrganizerProfile profile = getProfile(id);

        if (request.email() != null) {
            String email = normalizeEmail(request.email());
            requireEmailAvailable(email, id);
            profile.setEmail(email);
        }
        if (request.organizationName() != null) {
            profile.setOrganizationName(request.organizationName().strip());
        }
        if (request.mission() != null) {
            profile.setMission(request.mission().strip());
        }
        if (request.causes() != null) {
            profile.setCauses(TagNormalizer.normalizeAll(request.causes()));
        }
        return toResponse(save(profile));
    }

    public List<OrganizerProfileResponse> searchByTag(String tag) {
        return profileRepository.findDistinctByTag(TagNormalizer.normalizeSearch(tag)).stream()
                .map(this::toResponse)
                .toList();
    }

    private OrganizerProfile getProfile(Long id) {
        return profileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Organizer profile " + id + " not found"));
    }

    /** A profile may keep its own email, so its ID is excluded on updates. */
    private void requireEmailAvailable(String email, Long currentId) {
        profileRepository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw emailConflict();
                });
    }

    /**
     * Flushes immediately so that a duplicate email inserted by a concurrent request
     * after the check above is still reported as 409. Email is the only unique column.
     */
    private OrganizerProfile save(OrganizerProfile profile) {
        try {
            OrganizerProfile saved = profileRepository.save(profile);
            profileRepository.flush();
            return saved;
        } catch (DataIntegrityViolationException exception) {
            throw emailConflict();
        }
    }

    private ResponseStatusException emailConflict() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Contact email is already in use");
    }

    private String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private OrganizerProfileResponse toResponse(OrganizerProfile profile) {
        return new OrganizerProfileResponse(
                profile.getId(),
                profile.getOrganizationName(),
                profile.getEmail(),
                profile.getMission(),
                profile.getCauses().stream().sorted().toList());
    }
}
