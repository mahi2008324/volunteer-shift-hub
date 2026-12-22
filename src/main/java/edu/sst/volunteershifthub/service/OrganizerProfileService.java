package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        String name = requireNonBlank(request.getName(), "name");
        String email = requireValidEmail(request.getEmail());
        String mission = requireNonBlank(request.getMission(), "mission");
        Set<String> causes = normalizeTags(request.getCauses(), "causes");

        if (organizerProfileRepository.findByEmailIgnoreCase(email).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Contact email is already in use: " + email);
        }

        OrganizerProfile saved = organizerProfileRepository.save(
                new OrganizerProfile(name, email, mission, causes)
        );
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<OrganizerProfileResponse> findAll() {
        return organizerProfileRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrganizerProfileResponse findById(Long id) {
        return toResponse(getProfileOrThrow(id));
    }

    @Transactional
    public OrganizerProfileResponse replace(Long id, OrganizerProfileReplaceRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        OrganizerProfile profile = getProfileOrThrow(id);

        String name = requireNonBlank(request.getName(), "name");
        String email = requireValidEmail(request.getEmail());
        String mission = requireNonBlank(request.getMission(), "mission");
        Set<String> causes = normalizeTags(request.getCauses(), "causes");

        ensureEmailAvailableForProfile(email, id);

        profile.setName(name);
        profile.setEmail(email);
        profile.setMission(mission);
        profile.setCauses(causes);

        return toResponse(organizerProfileRepository.save(profile));
    }

    @Transactional
    public OrganizerProfileResponse patch(Long id, OrganizerProfilePatchRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        OrganizerProfile profile = getProfileOrThrow(id);

        if (request.getName() != null) {
            profile.setName(requireNonBlank(request.getName(), "name"));
        }
        if (request.getEmail() != null) {
            String email = requireValidEmail(request.getEmail());
            ensureEmailAvailableForProfile(email, id);
            profile.setEmail(email);
        }
        if (request.getMission() != null) {
            profile.setMission(requireNonBlank(request.getMission(), "mission"));
        }
        if (request.getCauses() != null) {
            profile.setCauses(normalizeTags(request.getCauses(), "causes"));
        }

        return toResponse(organizerProfileRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public List<OrganizerProfileResponse> searchByTag(String tag) {
        String normalizedTag = requireNonBlank(tag, "tag");
        return organizerProfileRepository.findDistinctByTag(normalizedTag).stream()
                .map(this::toResponse)
                .toList();
    }

    private OrganizerProfile getProfileOrThrow(Long id) {
        return organizerProfileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Organizer profile not found with id: " + id
                ));
    }

    private void ensureEmailAvailableForProfile(String email, Long currentId) {
        organizerProfileRepository.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (!existing.getId().equals(currentId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Contact email is already in use: " + email
                );
            }
        });
    }

    private String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " must not be blank");
        }
        return value.trim();
    }

    private String requireValidEmail(String value) {
        String email = requireNonBlank(value, "email");
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "email must be a valid email address");
        }
        return email;
    }

    private Set<String> normalizeTags(Set<String> rawTags, String fieldName) {
        Set<String> normalized = new LinkedHashSet<>();
        if (rawTags == null) {
            return normalized;
        }
        Set<String> seenLower = new LinkedHashSet<>();
        for (String tag : rawTags) {
            if (tag == null || tag.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " must not contain blank entries");
            }
            String trimmed = tag.trim();
            if (seenLower.add(trimmed.toLowerCase(Locale.ROOT))) {
                normalized.add(trimmed);
            }
        }
        return normalized;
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
