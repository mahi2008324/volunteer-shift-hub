package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.VolunteerShiftCreateRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftPageResponse;
import edu.sst.volunteershifthub.dto.VolunteerShiftPatchRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftReplaceRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.entity.VolunteerShift;
import edu.sst.volunteershifthub.exception.InvalidRequestException;
import edu.sst.volunteershifthub.exception.OrganizerProfileNotFoundException;
import edu.sst.volunteershifthub.exception.VolunteerShiftNotFoundException;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class VolunteerShiftService {

    private final VolunteerShiftRepository volunteerShiftRepository;
    private final OrganizerProfileRepository organizerProfileRepository;

    public VolunteerShiftService(
            VolunteerShiftRepository volunteerShiftRepository,
            OrganizerProfileRepository organizerProfileRepository
    ) {
        this.volunteerShiftRepository = volunteerShiftRepository;
        this.organizerProfileRepository = organizerProfileRepository;
    }

    @Transactional
    public VolunteerShiftResponse create(VolunteerShiftCreateRequest request) {
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        String title = requireTrimmedLength(request.getTitle(), "title", 2, 100);
        String description = requireTrimmedLength(request.getDescription(), "description", 5, 1000);
        Set<String> tags = requireValidTags(request.getTags(), "tags");
        Long ownerId = requirePositiveOwnerId(request.getOwnerId());
        OrganizerProfile owner = getOwnerOrThrow(ownerId);

        VolunteerShift saved = volunteerShiftRepository.save(
                new VolunteerShift(title, description, tags, owner)
        );
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public VolunteerShiftPageResponse findAll(int page, int size) {
        Pageable pageable = buildPageable(page, size);
        return toPageResponse(volunteerShiftRepository.findAll(pageable), page);
    }

    @Transactional(readOnly = true)
    public VolunteerShiftResponse findById(Long id) {
        return toResponse(getShiftOrThrow(id));
    }

    @Transactional
    public VolunteerShiftResponse replace(Long id, VolunteerShiftReplaceRequest request) {
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        VolunteerShift shift = getShiftOrThrow(id);

        String title = requireTrimmedLength(request.getTitle(), "title", 2, 100);
        String description = requireTrimmedLength(request.getDescription(), "description", 5, 1000);
        Set<String> tags = requireValidTags(request.getTags(), "tags");
        Long ownerId = requirePositiveOwnerId(request.getOwnerId());
        OrganizerProfile owner = getOwnerOrThrow(ownerId);

        shift.setTitle(title);
        shift.setDescription(description);
        shift.setTags(tags);
        shift.setOwner(owner);

        return toResponse(volunteerShiftRepository.save(shift));
    }

    @Transactional
    public VolunteerShiftResponse patch(Long id, VolunteerShiftPatchRequest request) {
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        VolunteerShift shift = getShiftOrThrow(id);

        if (request.isTitlePresent()) {
            shift.setTitle(requireTrimmedLength(request.getTitle(), "title", 2, 100));
        }
        if (request.isDescriptionPresent()) {
            shift.setDescription(requireTrimmedLength(request.getDescription(), "description", 5, 1000));
        }
        if (request.isTagsPresent()) {
            shift.setTags(requireValidTags(request.getTags(), "tags"));
        }
        if (request.isOwnerIdPresent()) {
            Long ownerId = requirePositiveOwnerId(request.getOwnerId());
            shift.setOwner(getOwnerOrThrow(ownerId));
        }

        return toResponse(volunteerShiftRepository.save(shift));
    }

    @Transactional(readOnly = true)
    public VolunteerShiftPageResponse searchByTag(String tag, int page, int size) {
        String normalizedTag = requireTrimmedLength(tag, "tag", 1, 40);
        Pageable pageable = buildPageable(page, size);
        return toPageResponse(volunteerShiftRepository.findDistinctByTag(normalizedTag, pageable), page);
    }

    @Transactional(readOnly = true)
    public VolunteerShiftPageResponse findByOwnerId(Long ownerId, int page, int size) {
        requirePositiveOwnerId(ownerId);
        if (!organizerProfileRepository.existsById(ownerId)) {
            throw new OrganizerProfileNotFoundException(ownerId);
        }
        Pageable pageable = buildPageable(page, size);
        return toPageResponse(volunteerShiftRepository.findByOwner_Id(ownerId, pageable), page);
    }

    private Pageable buildPageable(int page, int size) {
        if (page < 0) {
            throw new InvalidRequestException("page must be greater than or equal to 0");
        }
        if (size < 1 || size > 100) {
            throw new InvalidRequestException("size must be between 1 and 100");
        }
        // JPA offsets are ints: cap the queried page so a huge page number is an empty page, not an error.
        int queryPage = Math.min(page, Integer.MAX_VALUE / size);
        return PageRequest.of(queryPage, size, Sort.by(Sort.Direction.ASC, "id"));
    }

    private VolunteerShift getShiftOrThrow(Long id) {
        return volunteerShiftRepository.findById(id)
                .orElseThrow(() -> new VolunteerShiftNotFoundException(id));
    }

    private OrganizerProfile getOwnerOrThrow(Long ownerId) {
        return organizerProfileRepository.findById(ownerId)
                .orElseThrow(() -> new OrganizerProfileNotFoundException(ownerId));
    }

    private Long requirePositiveOwnerId(Long ownerId) {
        if (ownerId == null || ownerId <= 0) {
            throw new InvalidRequestException("ownerId must be a positive integer");
        }
        return ownerId;
    }

    private String requireTrimmedLength(String value, String fieldName, int min, int max) {
        if (value == null || value.isBlank()) {
            throw new InvalidRequestException(fieldName + " must not be null or blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() < min || trimmed.length() > max) {
            throw new InvalidRequestException(
                    fieldName + " must be " + min + " to " + max + " characters after trimming"
            );
        }
        return trimmed;
    }

    private Set<String> requireValidTags(Set<String> rawTags, String fieldName) {
        if (rawTags == null) {
            throw new InvalidRequestException(fieldName + " must not be null");
        }
        if (rawTags.size() > 10) {
            throw new InvalidRequestException(fieldName + " must contain at most 10 tags");
        }
        Set<String> normalized = new LinkedHashSet<>();
        Set<String> seenLower = new LinkedHashSet<>();
        for (String tag : rawTags) {
            String trimmed = requireTrimmedLength(tag, fieldName + " entry", 1, 40);
            if (seenLower.add(trimmed.toLowerCase(Locale.ROOT))) {
                normalized.add(trimmed);
            }
        }
        return normalized;
    }

    private VolunteerShiftPageResponse toPageResponse(Page<VolunteerShift> pageResult, int requestedPage) {
        List<VolunteerShiftResponse> content = pageResult.getContent().stream()
                .map(this::toResponse)
                .toList();
        boolean empty = pageResult.getTotalElements() == 0;
        return new VolunteerShiftPageResponse(
                content,
                requestedPage,
                pageResult.getSize(),
                pageResult.getTotalElements(),
                pageResult.getTotalPages(),
                empty || pageResult.isFirst(),
                empty || pageResult.isLast()
        );
    }

    private VolunteerShiftResponse toResponse(VolunteerShift shift) {
        return new VolunteerShiftResponse(
                shift.getId(),
                shift.getTitle(),
                shift.getDescription(),
                new LinkedHashSet<>(shift.getTags()),
                shift.getOwner().getId()
        );
    }
}
