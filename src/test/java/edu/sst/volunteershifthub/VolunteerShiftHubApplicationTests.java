package edu.sst.volunteershifthub;

import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class VolunteerShiftHubApplicationTests {

    private static final Pattern ID_PATTERN = Pattern.compile("\"id\"\\s*:\\s*(\\d+)");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrganizerProfileRepository organizerProfileRepository;

    @Autowired
    private VolunteerShiftRepository volunteerShiftRepository;

    @BeforeEach
    void setUp() {
        volunteerShiftRepository.deleteAll();
        organizerProfileRepository.deleteAll();
    }

    @Test
    void sampleWalkthroughAndTagSearchWork() throws Exception {
        Long profileId = createProfile("""
                {
                  "name": "River Cleanup Collective",
                  "email": "river-team@example.test",
                  "mission": "Organizes riverside cleanups",
                  "causes": ["environment"]
                }
                """);

        Long shiftId = createShift("""
                {
                  "title": "Riverside sorting shift",
                  "description": "Saturday 09:00 at the east entrance",
                  "tags": ["cleanup"],
                  "ownerId": %d
                }
                """.formatted(profileId));

        // Find organizer by mixed-case exact tag
        mockMvc.perform(get("/api/profiles/search").param("tag", "EnViRoNmEnT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(profileId))
                .andExpect(jsonPath("$[0].name").value("River Cleanup Collective"));

        // Partial tag does not match
        mockMvc.perform(get("/api/profiles/search").param("tag", "env"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Find shift by mixed-case exact tag
        mockMvc.perform(get("/api/listings/search").param("tag", "CLEANUP"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(shiftId))
                .andExpect(jsonPath("$[0].ownerId").value(profileId));

        // Retrieve listings through owner
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Riverside sorting shift"));
    }

    @Test
    void profilePutPatchAndDuplicateEmailRules() throws Exception {
        Long firstId = createProfile("""
                {
                  "name": "River Cleanup Collective",
                  "email": "river-team@example.test",
                  "mission": "Organizes riverside cleanups",
                  "causes": ["environment"]
                }
                """);

        createProfile("""
                {
                  "name": "City Food Pantry",
                  "email": "pantry@example.test",
                  "mission": "Distributes weekly food boxes",
                  "causes": ["hunger"]
                }
                """);

        // Duplicate email (case-insensitive) -> 409
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Duplicate Team",
                                  "email": "RIVER-TEAM@EXAMPLE.TEST",
                                  "mission": "Duplicate",
                                  "causes": ["environment"]
                                }
                                """))
                .andExpect(status().isConflict());

        // PATCH updates only supplied field, explicit null leaves others untouched
        mockMvc.perform(patch("/api/profiles/{id}", firstId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": null,
                                  "email": null,
                                  "mission": "Updated riverside cleanup mission",
                                  "causes": null
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(firstId))
                .andExpect(jsonPath("$.name").value("River Cleanup Collective"))
                .andExpect(jsonPath("$.email").value("river-team@example.test"))
                .andExpect(jsonPath("$.mission").value("Updated riverside cleanup mission"))
                .andExpect(jsonPath("$.causes", containsInAnyOrder("environment")));

        // PUT replaces full editable state and preserves generated ID
        mockMvc.perform(put("/api/profiles/{id}", firstId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "River Guardians",
                                  "email": "river-team@example.test",
                                  "mission": "Protects local waterways",
                                  "causes": ["environment", "water"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(firstId))
                .andExpect(jsonPath("$.name").value("River Guardians"))
                .andExpect(jsonPath("$.causes", containsInAnyOrder("environment", "water")));

        // PUT colliding with another profile's email -> 409
        mockMvc.perform(put("/api/profiles/{id}", firstId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "River Guardians",
                                  "email": "PANTRY@example.test",
                                  "mission": "Protects local waterways",
                                  "causes": ["environment"]
                                }
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void shiftPutPatchAndErrorResponses() throws Exception {
        Long ownerId = createProfile("""
                {
                  "name": "River Cleanup Collective",
                  "email": "river-team@example.test",
                  "mission": "Organizes riverside cleanups",
                  "causes": ["environment"]
                }
                """);

        Long shiftId = createShift("""
                {
                  "title": "Riverside sorting shift",
                  "description": "Saturday 09:00 at the east entrance",
                  "tags": ["cleanup"],
                  "ownerId": %d
                }
                """.formatted(ownerId));

        // PATCH updates only title
        mockMvc.perform(patch("/api/listings/{id}", shiftId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "East gate sorting shift",
                                  "description": null,
                                  "tags": null,
                                  "ownerId": null
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(shiftId))
                .andExpect(jsonPath("$.title").value("East gate sorting shift"))
                .andExpect(jsonPath("$.description").value("Saturday 09:00 at the east entrance"))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("cleanup")))
                .andExpect(jsonPath("$.ownerId").value(ownerId));

        // PUT replaces full editable state
        mockMvc.perform(put("/api/listings/{id}", shiftId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Riverbank cleanup shift",
                                  "description": "Sunday 08:30 at the north pier",
                                  "tags": ["cleanup", "outdoors"],
                                  "ownerId": %d
                                }
                                """.formatted(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(shiftId))
                .andExpect(jsonPath("$.title").value("Riverbank cleanup shift"))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("cleanup", "outdoors")));

        // Unknown record and unknown owner -> 404
        mockMvc.perform(get("/api/profiles/99999"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/listings/99999"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/listings/by-owner/99999"))
                .andExpect(status().isNotFound());

        // Invalid input -> 400
        mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/search").param("tag", "   "))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "",
                                  "email": "not-an-email",
                                  "mission": "",
                                  "causes": [" "]
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    private Long createProfile(String json) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn();
        return extractId(result.getResponse().getContentAsString());
    }

    private Long createShift(String json) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn();
        return extractId(result.getResponse().getContentAsString());
    }

    private Long extractId(String body) {
        Matcher matcher = ID_PATTERN.matcher(body);
        if (!matcher.find()) {
            throw new IllegalStateException("Response did not contain id: " + body);
        }
        return Long.parseLong(matcher.group(1));
    }
}
