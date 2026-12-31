package edu.sst.volunteershifthub.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import edu.sst.volunteershifthub.validation.NoExplicitNulls;
import edu.sst.volunteershifthub.validation.PartialUpdate;
import edu.sst.volunteershifthub.validation.TrimmedSize;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Partial update request for a volunteer shift.
 * Omitted fields are left unchanged; explicit null values are rejected.
 * Supplying an empty array [] for tags clears all tags.
 */
@NoExplicitNulls
public class VolunteerShiftPatchRequest implements PartialUpdate {

    @TrimmedSize(min = 2, max = 100, message = "title must be 2 to 100 characters after trimming")
    private String title;

    @TrimmedSize(min = 5, max = 1000, message = "description must be 5 to 1000 characters after trimming")
    private String description;

    @Size(max = 10, message = "tags must contain at most 10 tags")
    private Set<@NotBlank(message = "tag must not be blank")
            @TrimmedSize(min = 1, max = 40, message = "tag must be 1 to 40 characters after trimming") String> tags;

    @Positive(message = "ownerId must be a positive integer")
    private Long ownerId;

    @JsonIgnore
    private boolean titlePresent;
    @JsonIgnore
    private boolean descriptionPresent;
    @JsonIgnore
    private boolean tagsPresent;
    @JsonIgnore
    private boolean ownerIdPresent;

    // Only a no-arg constructor: JSON must bind through setters so omitted fields stay "not present".
    public VolunteerShiftPatchRequest() {
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
        this.titlePresent = true;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
        this.descriptionPresent = true;
    }

    public Set<String> getTags() {
        return tags;
    }

    public void setTags(Set<String> tags) {
        this.tags = tags;
        this.tagsPresent = true;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        this.ownerIdPresent = true;
    }

    @JsonIgnore
    public boolean isTitlePresent() {
        return titlePresent;
    }

    @JsonIgnore
    public boolean isDescriptionPresent() {
        return descriptionPresent;
    }

    @JsonIgnore
    public boolean isTagsPresent() {
        return tagsPresent;
    }

    @JsonIgnore
    public boolean isOwnerIdPresent() {
        return ownerIdPresent;
    }

    @Override
    public Set<String> explicitNullFields() {
        Set<String> fields = new LinkedHashSet<>();
        if (titlePresent && title == null) {
            fields.add("title");
        }
        if (descriptionPresent && description == null) {
            fields.add("description");
        }
        if (tagsPresent && tags == null) {
            fields.add("tags");
        }
        if (ownerIdPresent && ownerId == null) {
            fields.add("ownerId");
        }
        return fields;
    }
}
