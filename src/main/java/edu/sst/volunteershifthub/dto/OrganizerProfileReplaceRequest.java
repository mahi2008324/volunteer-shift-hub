package edu.sst.volunteershifthub.dto;

import edu.sst.volunteershifthub.validation.TrimmedSize;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

public class OrganizerProfileReplaceRequest {

    @NotBlank(message = "name is required")
    @TrimmedSize(min = 2, max = 100, message = "name must be 2 to 100 characters after trimming")
    private String name;

    @NotBlank(message = "email is required")
    @Email(regexp = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$", message = "email must be valid")
    @Size(max = 254, message = "email must be at most 254 characters")
    private String email;

    @NotBlank(message = "mission is required")
    @TrimmedSize(min = 5, max = 1000, message = "mission must be 5 to 1000 characters after trimming")
    private String mission;

    @NotNull(message = "causes is required")
    @Size(max = 10, message = "causes must contain at most 10 tags")
    private Set<@NotBlank(message = "cause tag must not be blank")
            @TrimmedSize(min = 1, max = 40, message = "cause tag must be 1 to 40 characters after trimming") String> causes;

    public OrganizerProfileReplaceRequest() {
    }

    public OrganizerProfileReplaceRequest(String name, String email, String mission, Set<String> causes) {
        this.name = name;
        this.email = email;
        this.mission = mission;
        this.causes = causes;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMission() {
        return mission;
    }

    public void setMission(String mission) {
        this.mission = mission;
    }

    public Set<String> getCauses() {
        return causes;
    }

    public void setCauses(Set<String> causes) {
        this.causes = causes;
    }
}
