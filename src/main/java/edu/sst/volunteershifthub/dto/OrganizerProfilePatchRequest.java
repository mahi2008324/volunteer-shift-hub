package edu.sst.volunteershifthub.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import edu.sst.volunteershifthub.validation.NoExplicitNulls;
import edu.sst.volunteershifthub.validation.PartialUpdate;
import edu.sst.volunteershifthub.validation.TrimmedSize;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Partial update request for an organizer profile.
 * Omitted fields are left unchanged; explicit null values are rejected.
 * Supplying an empty array [] for causes clears all tags.
 */
@NoExplicitNulls
public class OrganizerProfilePatchRequest implements PartialUpdate {

    @TrimmedSize(min = 2, max = 100, message = "name must be 2 to 100 characters after trimming")
    private String name;

    @Email(regexp = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$", message = "email must be valid")
    @Size(max = 254, message = "email must be at most 254 characters")
    private String email;

    @TrimmedSize(min = 5, max = 1000, message = "mission must be 5 to 1000 characters after trimming")
    private String mission;

    @Size(max = 10, message = "causes must contain at most 10 tags")
    private Set<@NotBlank(message = "cause tag must not be blank")
            @TrimmedSize(min = 1, max = 40, message = "cause tag must be 1 to 40 characters after trimming") String> causes;

    @JsonIgnore
    private boolean namePresent;
    @JsonIgnore
    private boolean emailPresent;
    @JsonIgnore
    private boolean missionPresent;
    @JsonIgnore
    private boolean causesPresent;

    // Only a no-arg constructor: JSON must bind through setters so omitted fields stay "not present".
    public OrganizerProfilePatchRequest() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
        this.namePresent = true;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
        this.emailPresent = true;
    }

    public String getMission() {
        return mission;
    }

    public void setMission(String mission) {
        this.mission = mission;
        this.missionPresent = true;
    }

    public Set<String> getCauses() {
        return causes;
    }

    public void setCauses(Set<String> causes) {
        this.causes = causes;
        this.causesPresent = true;
    }

    @JsonIgnore
    public boolean isNamePresent() {
        return namePresent;
    }

    @JsonIgnore
    public boolean isEmailPresent() {
        return emailPresent;
    }

    @JsonIgnore
    public boolean isMissionPresent() {
        return missionPresent;
    }

    @JsonIgnore
    public boolean isCausesPresent() {
        return causesPresent;
    }

    @Override
    public Set<String> explicitNullFields() {
        Set<String> fields = new LinkedHashSet<>();
        if (namePresent && name == null) {
            fields.add("name");
        }
        if (emailPresent && email == null) {
            fields.add("email");
        }
        if (missionPresent && mission == null) {
            fields.add("mission");
        }
        if (causesPresent && causes == null) {
            fields.add("causes");
        }
        return fields;
    }
}
