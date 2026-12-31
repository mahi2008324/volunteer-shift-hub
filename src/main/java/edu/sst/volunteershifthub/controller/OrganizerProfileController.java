package edu.sst.volunteershifthub.controller;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePageResponse;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.service.OrganizerProfileService;
import edu.sst.volunteershifthub.validation.TrimmedSize;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profiles")
public class OrganizerProfileController {

    private final OrganizerProfileService organizerProfileService;

    public OrganizerProfileController(OrganizerProfileService organizerProfileService) {
        this.organizerProfileService = organizerProfileService;
    }

    @PostMapping
    public ResponseEntity<OrganizerProfileResponse> create(
            @Valid @RequestBody OrganizerProfileCreateRequest request
    ) {
        OrganizerProfileResponse created = organizerProfileService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<OrganizerProfilePageResponse> findAll(
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "page must be greater than or equal to 0") int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "size must be between 1 and 100")
            @Max(value = 100, message = "size must be between 1 and 100") int size
    ) {
        return ResponseEntity.ok(organizerProfileService.findAll(page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrganizerProfileResponse> findById(@PathVariable @Positive(message = "id must be a positive integer") Long id) {
        return ResponseEntity.ok(organizerProfileService.findById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<OrganizerProfileResponse> replace(
            @PathVariable @Positive(message = "id must be a positive integer") Long id,
            @Valid @RequestBody OrganizerProfileReplaceRequest request
    ) {
        return ResponseEntity.ok(organizerProfileService.replace(id, request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<OrganizerProfileResponse> patch(
            @PathVariable @Positive(message = "id must be a positive integer") Long id,
            @Valid @RequestBody OrganizerProfilePatchRequest request
    ) {
        return ResponseEntity.ok(organizerProfileService.patch(id, request));
    }

    @GetMapping("/search")
    public ResponseEntity<OrganizerProfilePageResponse> searchByTag(
            @RequestParam
            @NotBlank(message = "tag must not be blank")
            @TrimmedSize(min = 1, max = 40, message = "tag must be 1 to 40 characters after trimming") String tag,
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "page must be greater than or equal to 0") int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "size must be between 1 and 100")
            @Max(value = 100, message = "size must be between 1 and 100") int size
    ) {
        return ResponseEntity.ok(organizerProfileService.searchByTag(tag, page, size));
    }
}
