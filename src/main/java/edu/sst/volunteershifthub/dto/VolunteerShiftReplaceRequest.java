package edu.sst.volunteershifthub.dto;

import edu.sst.volunteershifthub.validation.TrimmedSize;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.Set;

public class VolunteerShiftReplaceRequest {

    @NotBlank(message = "title is required")
    @TrimmedSize(min = 2, max = 100, message = "title must be 2 to 100 characters after trimming")
    private String title;

    @NotBlank(message = "description is required")
    @TrimmedSize(min = 5, max = 1000, message = "description must be 5 to 1000 characters after trimming")
    private String description;

    @NotNull(message = "tags is required")
    @Size(max = 10, message = "tags must contain at most 10 tags")
    private Set<@NotBlank(message = "tag must not be blank")
            @TrimmedSize(min = 1, max = 40, message = "tag must be 1 to 40 characters after trimming") String> tags;

    @NotNull(message = "ownerId is required")
    @Positive(message = "ownerId must be a positive integer")
    private Long ownerId;

    public VolunteerShiftReplaceRequest() {
    }

    public VolunteerShiftReplaceRequest(String title, String description, Set<String> tags, Long ownerId) {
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
