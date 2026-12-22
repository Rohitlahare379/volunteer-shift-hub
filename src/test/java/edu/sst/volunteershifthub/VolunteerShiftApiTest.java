package edu.sst.volunteershifthub;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/** Each test runs in a transaction that is rolled back afterwards. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class VolunteerShiftApiTest {

    @Autowired
    private MockMvc mvc;

    private int ownerId;
    private int otherOwnerId;

    @BeforeEach
    void createOwners() throws Exception {
        ownerId = createProfile("river-team@example.test");
        otherOwnerId = createProfile("other@example.test");
    }

    @Test
    void createsRetrievesAndListsShifts() throws Exception {
        int id = createShift(ownerId, "\"cleanup\"");

        mvc.perform(get("/api/listings/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.title").value("Riverside sorting shift"))
                .andExpect(jsonPath("$.description").value("Saturday 09:00 at the east entrance"))
                .andExpect(jsonPath("$.tags", contains("cleanup")))
                .andExpect(jsonPath("$.ownerId").value(ownerId));
        mvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void replaceUpdatesEveryFieldAndKeepsTheId() throws Exception {
        int id = createShift(ownerId, "\"cleanup\"");

        mvc.perform(put("/api/listings/{id}", id).contentType(MediaType.APPLICATION_JSON).content("""
                        {"id": 9999, "title": "New title", "description": "Sunday 10:00",
                         "tags": ["outdoor"], "ownerId": %d}""".formatted(otherOwnerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.title").value("New title"))
                .andExpect(jsonPath("$.description").value("Sunday 10:00"))
                .andExpect(jsonPath("$.tags", contains("outdoor")))
                .andExpect(jsonPath("$.ownerId").value(otherOwnerId));
    }

    @Test
    void patchChangesOnlySuppliedNonNullFields() throws Exception {
        int id = createShift(ownerId, "\"cleanup\"");

        patchShift(id, "{\"title\": \"Evening shift\", \"description\": null, \"tags\": null, \"ownerId\": null}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Evening shift"))
                .andExpect(jsonPath("$.description").value("Saturday 09:00 at the east entrance"))
                .andExpect(jsonPath("$.tags", contains("cleanup")))
                .andExpect(jsonPath("$.ownerId").value(ownerId));
        patchShift(id, "{\"ownerId\": " + otherOwnerId + "}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Evening shift"))
                .andExpect(jsonPath("$.ownerId").value(otherOwnerId));
    }

    @Test
    void searchMatchesCompleteTagsInAnyCase() throws Exception {
        int id = createShift(ownerId, "\"Cleanup\", \"CLEANUP\", \"river\"");

        search("cLeAnUp").andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].id").value(id));
        search("clean").andExpect(jsonPath("$", hasSize(0)));
        search("unknown").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void findsShiftsByOwner() throws Exception {
        int first = createShift(ownerId, "\"cleanup\"");
        int second = createShift(ownerId, "\"river\"");

        mvc.perform(get("/api/listings/by-owner/{ownerId}", ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", contains(first, second)));
        mvc.perform(get("/api/listings/by-owner/{ownerId}", otherOwnerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/listings/by-owner/999999")).andExpect(status().isNotFound());
    }

    @Test
    void unknownOwnerIsNotFoundOnEveryWrite() throws Exception {
        int id = createShift(ownerId, "\"cleanup\"");

        mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON).content(shift(999999, "")))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/listings/{id}", id).contentType(MediaType.APPLICATION_JSON).content(shift(999999, "")))
                .andExpect(status().isNotFound());
        patchShift(id, "{\"ownerId\": 999999}").andExpect(status().isNotFound());
    }

    @Test
    void missingShiftIsNotFound() throws Exception {
        mvc.perform(get("/api/listings/999999")).andExpect(status().isNotFound());
        mvc.perform(put("/api/listings/999999").contentType(MediaType.APPLICATION_JSON).content(shift(ownerId, "")))
                .andExpect(status().isNotFound());
        patchShift(999999, "{}").andExpect(status().isNotFound());
    }

    @Test
    void invalidInputIsABadRequest() throws Exception {
        int id = createShift(ownerId, "\"cleanup\"");

        mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"t\", \"description\": \"d\", \"tags\": []}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/listings/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Only one field\"}"))
                .andExpect(status().isBadRequest());
        patchShift(id, "{\"title\": \"\"}").andExpect(status().isBadRequest());
        mvc.perform(get("/api/listings/abc")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/listings/by-owner/abc")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/listings/search").param("tag", "")).andExpect(status().isBadRequest());
    }

    private int createProfile(String email) throws Exception {
        return postForId("/api/profiles", """
                {"organizationName": "River Cleanup Collective", "email": "%s",
                 "mission": "Organizes riverside cleanups", "causes": ["environment"]}""".formatted(email));
    }

    private int createShift(int owner, String tags) throws Exception {
        return postForId("/api/listings", shift(owner, tags));
    }

    private String shift(int owner, String tags) {
        return """
                {"title": "Riverside sorting shift", "description": "Saturday 09:00 at the east entrance",
                 "tags": [%s], "ownerId": %d}""".formatted(tags, owner);
    }

    private int postForId(String path, String body) throws Exception {
        String response = mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    private ResultActions patchShift(int id, String body) throws Exception {
        return mvc.perform(patch("/api/listings/{id}", id).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions search(String tag) throws Exception {
        return mvc.perform(get("/api/listings/search").param("tag", tag)).andExpect(status().isOk());
    }
}
