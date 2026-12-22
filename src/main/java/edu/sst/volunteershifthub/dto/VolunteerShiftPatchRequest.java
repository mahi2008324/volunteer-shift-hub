package edu.sst.volunteershifthub.dto;

import java.util.Set;

/**
 * Partial update request for a volunteer shift.
 * Omitted or explicit null fields are left unchanged.
 */
public class VolunteerShiftPatchRequest {

    private String title;
    private String description;
    private Set<String> tags;
    private Long ownerId;

    public VolunteerShiftPatchRequest() {
    }

    public VolunteerShiftPatchRequest(String title, String description, Set<String> tags, Long ownerId) {
        this.title = title;
        this.description = description;
        this.tags = tags;
        this.ownerId = ownerId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Set<String> getTags() {
        return tags;
    }

    public void setTags(Set<String> tags) {
        this.tags = tags;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }
}
