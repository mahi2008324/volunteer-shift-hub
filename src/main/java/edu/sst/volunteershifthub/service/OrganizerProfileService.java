package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePageResponse;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.exception.DuplicateOrganizerProfileEmailException;
import edu.sst.volunteershifthub.exception.InvalidRequestException;
import edu.sst.volunteershifthub.exception.OrganizerProfileNotFoundException;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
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
import java.util.regex.Pattern;

@Service
public class OrganizerProfileService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final OrganizerProfileRepository organizerProfileRepository;

    public OrganizerProfileService(OrganizerProfileRepository organizerProfileRepository) {
        this.organizerProfileRepository = organizerProfileRepository;
    }

    @Transactional
    public OrganizerProfileResponse create(OrganizerProfileCreateRequest request) {
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        String name = requireTrimmedLength(request.getName(), "name", 2, 100);
        String email = requireValidEmail(request.getEmail());
        String mission = requireTrimmedLength(request.getMission(), "mission", 5, 1000);
        Set<String> causes = requireValidTags(request.getCauses(), "causes");

        if (organizerProfileRepository.findByEmailIgnoreCase(email).isPresent()) {
            throw new DuplicateOrganizerProfileEmailException(email);
        }

        OrganizerProfile saved = saveHandlingDuplicateEmail(
                new OrganizerProfile(name, email, mission, causes),
                email
        );
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public OrganizerProfilePageResponse findAll(int page, int size) {
        Pageable pageable = buildPageable(page, size);
        return toPageResponse(organizerProfileRepository.findAll(pageable), page);
    }

    @Transactional(readOnly = true)
    public OrganizerProfileResponse findById(Long id) {
        return toResponse(getProfileOrThrow(id));
    }

    @Transactional
    public OrganizerProfileResponse replace(Long id, OrganizerProfileReplaceRequest request) {
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        OrganizerProfile profile = getProfileOrThrow(id);

        String name = requireTrimmedLength(request.getName(), "name", 2, 100);
        String email = requireValidEmail(request.getEmail());
        String mission = requireTrimmedLength(request.getMission(), "mission", 5, 1000);
        Set<String> causes = requireValidTags(request.getCauses(), "causes");

        ensureEmailAvailableForProfile(email, id);

        profile.setName(name);
        profile.setEmail(email);
        profile.setMission(mission);
        profile.setCauses(causes);

        return toResponse(saveHandlingDuplicateEmail(profile, email));
    }

    @Transactional
    public OrganizerProfileResponse patch(Long id, OrganizerProfilePatchRequest request) {
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        OrganizerProfile profile = getProfileOrThrow(id);
        String emailToCheck = profile.getEmail();

        if (request.isNamePresent()) {
            profile.setName(requireTrimmedLength(request.getName(), "name", 2, 100));
        }
        if (request.isEmailPresent()) {
            String email = requireValidEmail(request.getEmail());
            ensureEmailAvailableForProfile(email, id);
            profile.setEmail(email);
            emailToCheck = email;
        }
        if (request.isMissionPresent()) {
            profile.setMission(requireTrimmedLength(request.getMission(), "mission", 5, 1000));
        }
        if (request.isCausesPresent()) {
            profile.setCauses(requireValidTags(request.getCauses(), "causes"));
        }

        return toResponse(saveHandlingDuplicateEmail(profile, emailToCheck));
    }

    @Transactional(readOnly = true)
    public OrganizerProfilePageResponse searchByTag(String tag, int page, int size) {
        String normalizedTag = requireTrimmedLength(tag, "tag", 1, 40);
        Pageable pageable = buildPageable(page, size);
        return toPageResponse(organizerProfileRepository.findDistinctByTag(normalizedTag, pageable), page);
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

    private OrganizerProfile getProfileOrThrow(Long id) {
        return organizerProfileRepository.findById(id)
                .orElseThrow(() -> new OrganizerProfileNotFoundException(id));
    }

    private void ensureEmailAvailableForProfile(String email, Long currentId) {
        organizerProfileRepository.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (!existing.getId().equals(currentId)) {
                throw new DuplicateOrganizerProfileEmailException(email);
            }
        });
    }

    private OrganizerProfile saveHandlingDuplicateEmail(OrganizerProfile profile, String email) {
        try {
            return organizerProfileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateOrganizerProfileEmailException(email);
        }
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

    private String requireValidEmail(String value) {
        if (value == null || value.isBlank()) {
            throw new InvalidRequestException("email must not be null or blank");
        }
        String email = value.trim();
        if (email.length() > 254 || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new InvalidRequestException("email must be a valid email address of at most 254 characters");
        }
        return email;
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

    private OrganizerProfilePageResponse toPageResponse(Page<OrganizerProfile> pageResult, int requestedPage) {
        List<OrganizerProfileResponse> content = pageResult.getContent().stream()
                .map(this::toResponse)
                .toList();
        boolean empty = pageResult.getTotalElements() == 0;
        return new OrganizerProfilePageResponse(
                content,
                requestedPage,
                pageResult.getSize(),
                pageResult.getTotalElements(),
                pageResult.getTotalPages(),
                empty || pageResult.isFirst(),
                empty || pageResult.isLast()
        );
    }

    private OrganizerProfileResponse toResponse(OrganizerProfile profile) {
        return new OrganizerProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getMission(),
                new LinkedHashSet<>(profile.getCauses())
        );
    }
}
