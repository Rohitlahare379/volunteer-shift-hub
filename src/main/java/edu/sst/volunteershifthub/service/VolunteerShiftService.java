package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.VolunteerShiftCreateRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftPatchRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftReplaceRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.entity.VolunteerShift;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class VolunteerShiftService {

    private final VolunteerShiftRepository shiftRepository;
    private final OrganizerProfileRepository profileRepository;

    public VolunteerShiftService(VolunteerShiftRepository shiftRepository,
                                 OrganizerProfileRepository profileRepository) {
        this.shiftRepository = shiftRepository;
        this.profileRepository = profileRepository;
    }

    @Transactional
    public VolunteerShiftResponse create(VolunteerShiftCreateRequest request) {
        VolunteerShift shift = new VolunteerShift();
        shift.setOwner(getOwner(request.ownerId()));
        shift.setTitle(request.title().strip());
        shift.setDescription(request.description().strip());
        shift.setTags(TagNormalizer.normalizeAll(request.tags()));
        return toResponse(shiftRepository.save(shift));
    }

    public List<VolunteerShiftResponse> findAll() {
        return shiftRepository.findAll().stream().map(this::toResponse).toList();
    }

    public VolunteerShiftResponse findById(Long id) {
        return toResponse(getShift(id));
    }

    @Transactional
    public VolunteerShiftResponse replace(Long id, VolunteerShiftReplaceRequest request) {
        VolunteerShift shift = getShift(id);
        shift.setOwner(getOwner(request.ownerId()));
        shift.setTitle(request.title().strip());
        shift.setDescription(request.description().strip());
        shift.setTags(TagNormalizer.normalizeAll(request.tags()));
        return toResponse(shiftRepository.save(shift));
    }

    /** Changes only the supplied fields; null means "not supplied". */
    @Transactional
    public VolunteerShiftResponse patch(Long id, VolunteerShiftPatchRequest request) {
        VolunteerShift shift = getShift(id);

        if (request.ownerId() != null) {
            shift.setOwner(getOwner(request.ownerId()));
        }
        if (request.title() != null) {
            shift.setTitle(request.title().strip());
        }
        if (request.description() != null) {
            shift.setDescription(request.description().strip());
        }
        if (request.tags() != null) {
            shift.setTags(TagNormalizer.normalizeAll(request.tags()));
        }
        return toResponse(shiftRepository.save(shift));
    }

    public List<VolunteerShiftResponse> searchByTag(String tag) {
        return shiftRepository.findDistinctByTag(TagNormalizer.normalizeSearch(tag)).stream()
                .map(this::toResponse)
                .toList();
    }

    /** An unknown owner is a 404; an existing owner without shifts gives an empty list. */
    public List<VolunteerShiftResponse> findByOwnerId(Long ownerId) {
        getOwner(ownerId);
        return shiftRepository.findByOwner_Id(ownerId).stream().map(this::toResponse).toList();
    }

    private VolunteerShift getShift(Long id) {
        return shiftRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Volunteer shift " + id + " not found"));
    }

    private OrganizerProfile getOwner(Long ownerId) {
        return profileRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Organizer profile " + ownerId + " not found"));
    }

    private VolunteerShiftResponse toResponse(VolunteerShift shift) {
        return new VolunteerShiftResponse(
                shift.getId(),
                shift.getTitle(),
                shift.getDescription(),
                shift.getTags().stream().sorted().toList(),
                shift.getOwner().getId());
    }
}
