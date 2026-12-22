package edu.sst.volunteershifthub.controller;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.service.OrganizerProfileService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profiles")
public class OrganizerProfileController {

    private final OrganizerProfileService profileService;

    public OrganizerProfileController(OrganizerProfileService profileService) {
        this.profileService = profileService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrganizerProfileResponse create(@Valid @RequestBody OrganizerProfileCreateRequest request) {
        return profileService.create(request);
    }

    @GetMapping
    public List<OrganizerProfileResponse> findAll() {
        return profileService.findAll();
    }

    @GetMapping("/{id}")
    public OrganizerProfileResponse findById(@PathVariable Long id) {
        return profileService.findById(id);
    }

    @PutMapping("/{id}")
    public OrganizerProfileResponse replace(@PathVariable Long id,
            @Valid @RequestBody OrganizerProfileReplaceRequest request) {
        return profileService.replace(id, request);
    }

    @PatchMapping("/{id}")
    public OrganizerProfileResponse patch(@PathVariable Long id,
            @Valid @RequestBody OrganizerProfilePatchRequest request) {
        return profileService.patch(id, request);
    }

    @GetMapping("/search")
    public List<OrganizerProfileResponse> searchByTag(@RequestParam String tag) {
        return profileService.searchByTag(tag);
    }
}
