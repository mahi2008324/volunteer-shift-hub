package edu.sst.volunteershifthub.dto;

import java.util.Set;

/**
 * Partial update request for an organizer profile.
 * Omitted or explicit null fields are left unchanged.
 */
public class OrganizerProfilePatchRequest {

    private String name;
    private String email;
    private String mission;
    private Set<String> causes;

    public OrganizerProfilePatchRequest() {
    }

    public OrganizerProfilePatchRequest(String name, String email, String mission, Set<String> causes) {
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
