package edu.sst.volunteershifthub.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "organizer_profiles")
public class OrganizerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false, length = 2000)
    private String mission;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "organizer_profile_causes",
            joinColumns = @JoinColumn(name = "profile_id")
    )
    @Column(name = "cause", nullable = false)
    private Set<String> causes = new LinkedHashSet<>();

    public OrganizerProfile() {
    }

    public OrganizerProfile(String name, String email, String mission, Set<String> causes) {
        this.name = name;
        this.email = email;
        this.mission = mission;
        this.causes = causes == null ? new LinkedHashSet<>() : new LinkedHashSet<>(causes);
    }

    public Long getId() {
        return id;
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
        this.causes = causes == null ? new LinkedHashSet<>() : new LinkedHashSet<>(causes);
    }
}
