package com.applicationdesk.api;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * End to end through HTTP, Spring, JPA (H2 + Flyway) and the offline demo model: the whole user journey of the spec.
 */
@SpringBootTest(properties = {"app.ai.provider=demo", "app.ai.claude-code.auto-connect=never"})
@AutoConfigureMockMvc
class ApiFlowTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper mapper;

    @Test
    @DisplayName("profile → knowledge base → generate → score → improve → fit → reply → chat → history → traces")
    void wholeJourney() throws Exception {
        mvc.perform(post("/api/ai/connect").contentType(MediaType.APPLICATION_JSON).content("{\"provider\":\"DEMO\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.connected").value(true));

        String profile = """
                {"cv":{"name":"Alex Example","title":"Senior Java Developer","contacts":[{"label":"Email","value":"alex@example.com"},{"label":"Phone","value":"+46 70 000 00 00"},{"label":"Location","value":"Stockholm, Sweden"}],
                "summary":"Backend engineer with Java, Spring Boot, Kafka and AWS.","experience":[{"role":"Senior Java Developer","company":"Example Consulting AB","dates":"2018 – Present","location":"Stockholm","blurb":"","bullets":["Tuned Kafka consumers, 40% faster."]}],
                "projects":[{"name":"Payments pipeline","client":"","tech":"Kafka","bullets":["35,000 events a day."]}],"skills":[{"category":"Programming","items":"Java, SQL"}],
                "certifications":[],"education":[],"languages":[{"name":"English","level":"Fluent"}]},"notes":"Based in Stockholm."}""";
        mvc.perform(put("/api/profile").contentType(MediaType.APPLICATION_JSON).content(profile))
                .andExpect(status().isOk()).andExpect(jsonPath("$.cv.name").value("Alex Example"));

        mvc.perform(post("/api/projects").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"{\\\"projects\\\":[{\\\"id\\\":\\\"gw\\\",\\\"title\\\":\\\"Screening Gateway API\\\",\\\"oneLiner\\\":\\\"Spring Boot facade with a mainframe budget\\\"}]}\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$[0].id").value("pf-gw"));
        mvc.perform(get("/api/knowledge/search").param("q", "mainframe facade"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].ref").value("pf-gw"));

        String created = mvc.perform(post("/api/applications").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"posting\":\"Acme is hiring a Lead Java Developer in Oslo. Java, Spring Boot, Kafka, AWS, SQL. Lead a small team.\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cv.experience[0].company").value("Example Consulting AB"))
                .andExpect(jsonPath("$.cvScore").value(notNullValue()))
                .andExpect(jsonPath("$.promptVersions.cv").value("cv.tailor@1"))
                .andReturn().getResponse().getContentAsString();
        String id = mapper.readTree(created).get("id").asText();

        mvc.perform(get("/api/applications/" + id + "/cv/ats")).andExpect(status().isOk()).andExpect(jsonPath("$.overallScore").value(greaterThan(0)));
        mvc.perform(post("/api/applications/" + id + "/cv/improve")).andExpect(status().isOk()).andExpect(jsonPath("$.label").value("Improve score automatically"));
        mvc.perform(post("/api/applications/" + id + "/cv/undo")).andExpect(status().isOk()).andExpect(jsonPath("$.canUndoCv").value(false));
        mvc.perform(post("/api/applications/" + id + "/fit")).andExpect(status().isOk()).andExpect(jsonPath("$.fit.verdict").value("GOOD"));
        mvc.perform(post("/api/applications/" + id + "/messages/incoming").contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\":\"Is relocation to Oslo possible?\",\"name\":\"Robin\"}")).andExpect(status().isOk()).andExpect(jsonPath("$.messages", hasSize(1)));
        mvc.perform(post("/api/applications/" + id + "/messages/suggestion").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.reply").value(containsString("Demo model")));
        mvc.perform(post("/api/applications/" + id + "/chat").contentType(MediaType.APPLICATION_JSON).content("{\"question\":\"What will they ask?\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/history/chat").contentType(MediaType.APPLICATION_JSON).content("{\"question\":\"Who asked about relocation?\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/applications/" + id + "/cv/export").param("format", "txt")).andExpect(status().isOk()).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().string(containsString("ALEX EXAMPLE")));
        mvc.perform(get("/api/applications/" + id + "/letter/export")).andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().string("Content-Type", "application/pdf"));
        mvc.perform(get("/api/profile/cv/export").param("format", "docx")).andExpect(status().isOk());

        mvc.perform(get("/api/evaluation/retrieval").param("k", "3")).andExpect(status().isOk())
                .andExpect(jsonPath("$[1].strategy").value(containsString("hybrid"))).andExpect(jsonPath("$[1].overall.recall").value(greaterThan(0.85)));

        JsonNode traces = mapper.readTree(mvc.perform(get("/api/ai/traces").param("limit", "50")).andReturn().getResponse().getContentAsString());
        org.junit.jupiter.api.Assertions.assertTrue(traces.size() >= 7, "every model call is traced");
    }

    @Test
    @DisplayName("browser app at / with the service marker; its storage, identity and model relay work over HTTP")
    void browserAppBridge() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().string(containsString("<meta name=\"appdesk-server\" content=\"1\">")))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().string(containsString("installServiceBridge")));
        mvc.perform(get("/console.html")).andExpect(status().isOk());
        mvc.perform(get("/api/me")).andExpect(status().isOk()).andExpect(jsonPath("$.id").value("local-user")).andExpect(jsonPath("$.authMode").value("local"));

        mvc.perform(put("/api/documents/prefs").contentType(MediaType.APPLICATION_JSON).content("{\"theme\":\"ocean\"}")).andExpect(status().isNoContent());
        mvc.perform(get("/api/documents")).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id=='prefs')].data.theme").value(org.hamcrest.Matchers.hasItem("ocean")));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/documents/prefs")).andExpect(status().isNoContent());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/documents/prefs")).andExpect(status().isNotFound());
        mvc.perform(put("/api/documents/bad").contentType(MediaType.APPLICATION_JSON).content("[1]")).andExpect(status().isBadRequest());

        // Storage (F-STORE-02): tests run on the in-memory database; switching is allowed in local mode
        mvc.perform(get("/api/storage")).andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value("memory")).andExpect(jsonPath("$.changeable").value(true));
        mvc.perform(put("/api/storage").contentType(MediaType.APPLICATION_JSON).content("{\"mode\":\"memory\",\"restart\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.selected").value("memory")).andExpect(jsonPath("$.restartRequired").value(false));
        mvc.perform(put("/api/storage").contentType(MediaType.APPLICATION_JSON).content("{\"mode\":\"floppy\",\"restart\":false}"))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/ai/connect").contentType(MediaType.APPLICATION_JSON).content("{\"provider\":\"DEMO\"}")).andExpect(status().isOk());
        mvc.perform(post("/api/ai/complete").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"promptId\":\"reply.draft\",\"json\":false,\"input\":[{\"role\":\"user\",\"content\":\"Write a short thank-you reply.\"}]}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.text").value(notNullValue()));
        mvc.perform(post("/api/ai/complete").contentType(MediaType.APPLICATION_JSON).content("{\"input\":[{\"role\":\"system\",\"content\":\"x\"}]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("errors are problem details: validation 400, unknown id 404")
    void errors() throws Exception {
        mvc.perform(post("/api/applications").contentType(MediaType.APPLICATION_JSON).content("{\"posting\":\" \"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.title").value("Bad Request"));
        mvc.perform(get("/api/applications/job-nope")).andExpect(status().isNotFound()).andExpect(jsonPath("$.detail").value(containsString("not found")));
    }
}
