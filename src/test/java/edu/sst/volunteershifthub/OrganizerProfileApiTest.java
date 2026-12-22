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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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
class OrganizerProfileApiTest {

    private static final String RIVER = """
            {"organizationName": "River Cleanup Collective", "email": "river-team@example.test",
             "mission": "Organizes riverside cleanups", "causes": ["environment"]}""";

    private static final String FOOD = """
            {"organizationName": "Food Bank", "email": "food@example.test",
             "mission": "Shares food", "causes": ["hunger", "community"]}""";

    @Autowired
    private MockMvc mvc;

    @Test
    void createsRetrievesAndListsProfiles() throws Exception {
        int id = create(RIVER);
        create(FOOD);

        mvc.perform(get("/api/profiles/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.organizationName").value("River Cleanup Collective"))
                .andExpect(jsonPath("$.email").value("river-team@example.test"))
                .andExpect(jsonPath("$.mission").value("Organizes riverside cleanups"))
                .andExpect(jsonPath("$.causes", contains("environment")));
        mvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void emptyListIsAnEmptyArray() throws Exception {
        mvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void replaceUpdatesEveryFieldAndKeepsTheId() throws Exception {
        int id = create(RIVER);

        mvc.perform(put("/api/profiles/{id}", id).contentType(MediaType.APPLICATION_JSON).content("""
                        {"id": 9999, "organizationName": "New name", "email": "new@example.test",
                         "mission": "New mission", "causes": ["water"]}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.organizationName").value("New name"))
                .andExpect(jsonPath("$.email").value("new@example.test"))
                .andExpect(jsonPath("$.mission").value("New mission"))
                .andExpect(jsonPath("$.causes", contains("water")));
    }

    @Test
    void replaceRequiresTheFullState() throws Exception {
        int id = create(RIVER);
        mvc.perform(put("/api/profiles/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mission\": \"Only one field\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void patchChangesOnlySuppliedNonNullFields() throws Exception {
        int id = create(RIVER);

        patchProfile(id, "{\"mission\": \"Cleaner rivers\", \"email\": null, \"causes\": null}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mission").value("Cleaner rivers"))
                .andExpect(jsonPath("$.organizationName").value("River Cleanup Collective"))
                .andExpect(jsonPath("$.email").value("river-team@example.test"))
                .andExpect(jsonPath("$.causes", contains("environment")));
        patchProfile(id, "{\"causes\": []}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mission").value("Cleaner rivers"))
                .andExpect(jsonPath("$.causes", hasSize(0)));
    }

    @Test
    void searchMatchesCompleteTagsInAnyCase() throws Exception {
        int id = create(RIVER.replace("[\"environment\"]", "[\"Environment\", \"ENVIRONMENT\", \"water\"]"));
        create(FOOD);

        search("eNvIrOnMeNt").andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].id").value(id));
        search("environ").andExpect(jsonPath("$", hasSize(0)));
        search("environmen%").andExpect(jsonPath("$", hasSize(0)));
        search("unknown").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void duplicateEmailIsAConflictOnEveryWrite() throws Exception {
        create(RIVER);
        int foodId = create(FOOD);
        String duplicate = FOOD.replace("food@example.test", "RIVER-TEAM@example.test");

        mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content(duplicate))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/profiles/{id}", foodId).contentType(MediaType.APPLICATION_JSON).content(duplicate))
                .andExpect(status().isConflict());
        patchProfile(foodId, "{\"email\": \"River-Team@Example.Test\"}").andExpect(status().isConflict());
    }

    @Test
    void profileCanKeepItsOwnEmail() throws Exception {
        int id = create(RIVER);
        mvc.perform(put("/api/profiles/{id}", id).contentType(MediaType.APPLICATION_JSON).content(RIVER))
                .andExpect(status().isOk());
        patchProfile(id, "{\"email\": \"RIVER-TEAM@example.test\"}").andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "not json",
            "{\"organizationName\": \" \", \"email\": \"a@example.test\", \"mission\": \"m\", \"causes\": []}",
            "{\"organizationName\": \"n\", \"email\": \"not-an-email\", \"mission\": \"m\", \"causes\": []}",
            "{\"organizationName\": \"n\", \"email\": \"a@example.test\", \"mission\": \"m\", \"causes\": [\" \"]}",
            "{\"organizationName\": \"n\", \"email\": \"a@example.test\", \"mission\": \"m\", \"causes\": [null]}",
            "{\"organizationName\": \"n\", \"email\": \"a@example.test\", \"mission\": \"m\"}"
    })
    void invalidCreateIsABadRequest(String body) throws Exception {
        mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidPatchIdOrTagIsABadRequest() throws Exception {
        int id = create(RIVER);
        patchProfile(id, "{\"organizationName\": \"  \"}").andExpect(status().isBadRequest());
        patchProfile(id, "{\"email\": \"\"}").andExpect(status().isBadRequest());
        mvc.perform(get("/api/profiles/abc")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/profiles/search")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/profiles/search").param("tag", " ")).andExpect(status().isBadRequest());
    }

    @Test
    void missingProfileIsNotFound() throws Exception {
        mvc.perform(get("/api/profiles/999999")).andExpect(status().isNotFound());
        mvc.perform(put("/api/profiles/999999").contentType(MediaType.APPLICATION_JSON).content(RIVER))
                .andExpect(status().isNotFound());
        patchProfile(999999, "{}").andExpect(status().isNotFound());
    }

    private int create(String body) throws Exception {
        String response = mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    private ResultActions patchProfile(int id, String body) throws Exception {
        return mvc.perform(patch("/api/profiles/{id}", id).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions search(String tag) throws Exception {
        return mvc.perform(get("/api/profiles/search").param("tag", tag)).andExpect(status().isOk());
    }
}
