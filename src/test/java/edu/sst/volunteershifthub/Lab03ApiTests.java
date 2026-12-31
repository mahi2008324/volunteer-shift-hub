package edu.sst.volunteershifthub;

import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.entity.VolunteerShift;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Set;

import static org.hamcrest.Matchers.anEmptyMap;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class Lab03ApiTests {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private OrganizerProfileRepository profiles;
    @Autowired
    private VolunteerShiftRepository shifts;

    private Long profileId;
    private Long shiftId;

    @BeforeEach
    void setUp() {
        shifts.deleteAll();
        profiles.deleteAll();
        OrganizerProfile owner = profiles.save(new OrganizerProfile(
                "River Team", "river@example.test", "Cleans the river", Set.of("cleanup", "water")));
        profileId = owner.getId();
        profiles.save(new OrganizerProfile("Pantry", "pantry@example.test", "Feeds people", Set.of("Cleanup")));
        profiles.save(new OrganizerProfile("Library", "library@example.test", "Lends books", Set.of("books")));
        shiftId = shifts.save(new VolunteerShift("Shift A", "East entrance", Set.of("cleanup", "outdoors"), owner)).getId();
        shifts.save(new VolunteerShift("Shift B", "West entrance", Set.of("CLEANUP"), owner));
        shifts.save(new VolunteerShift("Shift C", "North entrance", Set.of("cleanup"), owner));
    }

    @Test
    void allFiveCollectionRoutesArePaged() throws Exception {
        String[] urls = {"/api/profiles", "/api/profiles/search?tag=cleanup", "/api/listings",
                "/api/listings/search?tag=cleanup", "/api/listings/by-owner/" + profileId};
        int[] totals = {3, 2, 3, 3, 3};
        for (int i = 0; i < urls.length; i++) {
            mockMvc.perform(get(urls[i]))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(totals[i])))
                    .andExpect(jsonPath("$.page").value(0))
                    .andExpect(jsonPath("$.size").value(10))
                    .andExpect(jsonPath("$.totalElements").value(totals[i]))
                    .andExpect(jsonPath("$.totalPages").value(1))
                    .andExpect(jsonPath("$.first").value(true))
                    .andExpect(jsonPath("$.last").value(true));
            for (String page : new String[]{"50", "2147483647"}) {
                mockMvc.perform(get(urls[i]).param("page", page).param("size", "2"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.content", hasSize(0)))
                        .andExpect(jsonPath("$.page").value(Integer.parseInt(page)))
                        .andExpect(jsonPath("$.totalElements").value(totals[i]))
                        .andExpect(jsonPath("$.totalPages").value((totals[i] + 1) / 2))
                        .andExpect(jsonPath("$.first").value(false))
                        .andExpect(jsonPath("$.last").value(true));
            }
            for (String bad : new String[]{"page=-1", "page=x", "size=0", "size=101"}) {
                String url = urls[i] + (urls[i].contains("?") ? "&" : "?") + bad;
                expectError(mockMvc.perform(get(url)), 400)
                        .andExpect(jsonPath("$.errors." + bad.substring(0, 4)).isNotEmpty());
            }
        }
    }

    @Test
    void secondPageContinuesInIdOrder() throws Exception {
        mockMvc.perform(get("/api/listings/search?tag=cleanup&page=0&size=2"))
                .andExpect(jsonPath("$.content[0].title").value("Shift A"))
                .andExpect(jsonPath("$.content[1].title").value("Shift B"))
                .andExpect(jsonPath("$.last").value(false));
        mockMvc.perform(get("/api/listings/search?tag=cleanup&page=1&size=2"))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].title").value("Shift C"))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void noMatchesIsFirstAndLast() throws Exception {
        mockMvc.perform(get("/api/profiles/search?tag=nothing&page=3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void invalidBodiesReportFieldsAndChangeNothing() throws Exception {
        String badProfile = """
                {"name":" a ","email":"bad","mission":"abc","causes":[" "]}""";
        for (ResultActions result : new ResultActions[]{
                send(HttpMethod.POST, "/api/profiles", badProfile),
                send(HttpMethod.PUT, "/api/profiles/" + profileId, badProfile),
                send(HttpMethod.PATCH, "/api/profiles/" + profileId, badProfile)}) {
            expectError(result, 400)
                    .andExpect(jsonPath("$.errors.name").isNotEmpty())
                    .andExpect(jsonPath("$.errors.email").isNotEmpty())
                    .andExpect(jsonPath("$.errors.mission").isNotEmpty())
                    .andExpect(jsonPath("$.errors.causes").isNotEmpty());
        }
        String badShift = """
                {"title":"","description":"abc","tags":["%s"],"ownerId":0}""".formatted("x".repeat(41));
        for (ResultActions result : new ResultActions[]{
                send(HttpMethod.POST, "/api/listings", badShift),
                send(HttpMethod.PUT, "/api/listings/" + shiftId, badShift),
                send(HttpMethod.PATCH, "/api/listings/" + shiftId, badShift)}) {
            expectError(result, 400)
                    .andExpect(jsonPath("$.errors.title").isNotEmpty())
                    .andExpect(jsonPath("$.errors.description").isNotEmpty())
                    .andExpect(jsonPath("$.errors.tags").isNotEmpty())
                    .andExpect(jsonPath("$.errors.ownerId").isNotEmpty());
        }
        assertEquals(3, profiles.count());
        assertEquals(3, shifts.count());
        assertEquals("River Team", profiles.findById(profileId).orElseThrow().getName());
        assertEquals("Shift A", shifts.findById(shiftId).orElseThrow().getTitle());
    }

    @Test
    void createAndReplaceRequireEveryField() throws Exception {
        for (ResultActions result : new ResultActions[]{
                send(HttpMethod.POST, "/api/profiles", "{}"),
                send(HttpMethod.PUT, "/api/profiles/" + profileId, "{}"),
                send(HttpMethod.POST, "/api/listings", "{}"),
                send(HttpMethod.PUT, "/api/listings/" + shiftId, "{}")}) {
            expectError(result, 400).andExpect(jsonPath("$.errors.length()").value(4));
        }
    }

    @Test
    void patchRejectsNullAllowsEmptyBodyAndClearsTags() throws Exception {
        for (String field : new String[]{"name", "email", "mission", "causes"}) {
            expectError(send(HttpMethod.PATCH, "/api/profiles/" + profileId, "{\"" + field + "\":null}"), 400)
                    .andExpect(jsonPath("$.errors." + field).value(field + " must not be null"));
        }
        for (String field : new String[]{"title", "description", "tags", "ownerId"}) {
            expectError(send(HttpMethod.PATCH, "/api/listings/" + shiftId, "{\"" + field + "\":null}"), 400)
                    .andExpect(jsonPath("$.errors." + field).value(field + " must not be null"));
        }
        send(HttpMethod.PATCH, "/api/listings/" + shiftId, "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Shift A"))
                .andExpect(jsonPath("$.tags", hasSize(2)));
        send(HttpMethod.PATCH, "/api/listings/" + shiftId, "{\"tags\":[]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Shift A"))
                .andExpect(jsonPath("$.tags", hasSize(0)));
        send(HttpMethod.PATCH, "/api/profiles/" + profileId, "{\"causes\":[]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("River Team"))
                .andExpect(jsonPath("$.causes", hasSize(0)));
    }

    @Test
    void duplicateEmailConflictsAndRollsBack() throws Exception {
        expectError(send(HttpMethod.PATCH, "/api/profiles/" + profileId,
                "{\"name\":\"Changed\",\"email\":\"PANTRY@example.test\"}"), 409)
                .andExpect(jsonPath("$.errors", anEmptyMap()));
        assertEquals("River Team", profiles.findById(profileId).orElseThrow().getName());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/profiles/0", "/api/profiles/-1", "/api/profiles/abc", "/api/listings/0",
            "/api/listings/by-owner/0", "/api/listings/by-owner/abc", "/api/profiles/search",
            "/api/listings/search", "/api/listings/search?tag=%20",
            "/api/profiles/search?tag=aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"})
    void invalidParametersReturn400(String url) throws Exception {
        expectError(mockMvc.perform(get(java.net.URI.create(url))), 400)
                .andExpect(jsonPath("$.errors.length()").value(1));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/profiles/99999", "/api/listings/99999", "/api/listings/by-owner/99999", "/nope"})
    void missingResourcesReturn404(String url) throws Exception {
        expectError(mockMvc.perform(get(url)), 404)
                .andExpect(jsonPath("$.path").value(url))
                .andExpect(jsonPath("$.errors", anEmptyMap()));
    }

    @Test
    void malformedAndUnsupportedRequestsKeepTheirStatus() throws Exception {
        expectError(send(HttpMethod.POST, "/api/profiles", "{bad"), 400).andExpect(jsonPath("$.errors", anEmptyMap()));
        expectError(send(HttpMethod.POST, "/api/profiles", ""), 400);
        expectError(send(HttpMethod.PATCH, "/api/listings/" + shiftId, "{\"ownerId\":1.5}"), 400);
        expectError(mockMvc.perform(delete("/api/profiles")), 405).andExpect(header().exists("Allow"));
        expectError(mockMvc.perform(post("/api/profiles").contentType(MediaType.TEXT_PLAIN).content("x")), 415);
        expectError(mockMvc.perform(get("/api/profiles").accept(MediaType.APPLICATION_XML)), 406);
    }

    private ResultActions send(HttpMethod method, String url, String json) throws Exception {
        return mockMvc.perform(request(method, url).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions expectError(ResultActions result, int status) throws Exception {
        return result.andExpect(status().is(status))
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path").isNotEmpty())
                .andExpect(jsonPath("$.errors").exists());
    }
}
