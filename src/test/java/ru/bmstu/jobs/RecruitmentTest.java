package ru.bmstu.jobs;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RecruitmentTest extends ApiTestSupport {
    static final String CANDIDATE = """
        {"name":"Anna","email":"anna@example.org","skills":["Java"]}
        """;

    String body(long candidate, long vacancy) {
        return """
            {"candidateId":%d,"vacancyId":%d,"letter":"Hello"}
            """.formatted(candidate, vacancy);
    }

    @Test void submitAndReview() throws Exception {
        long job = create("vacancies", vacancy(create("companies", COMPANY), "ACTIVE"));
        long person = create("candidates", CANDIDATE);
        String input = body(person, job);
        long id = create("applications", input);
        api.perform(get("/api/applications/" + id)).andExpect(status().isOk());
        api.perform(post("/api/applications").contentType("application/json").content(input))
                .andExpect(status().isConflict());
        api.perform(patch("/api/applications/" + id + "/review")).andExpect(status().isOk());
        var result = api.perform(get("/api/candidates/" + person + "/applications"))
                .andExpect(status().isOk()).andReturn().getResponse();
        var history = json.readTree(result.getContentAsByteArray());
        assertEquals(1, history.size());
        assertEquals("REVIEWED", history.get(0).get("status").asText());
    }

    @Test void rejectClosedVacancy() throws Exception {
        long company = create("companies", COMPANY);
        long job = create("vacancies", vacancy(company, "ACTIVE"));
        api.perform(put("/api/vacancies/" + job).contentType("application/json")
                .content(vacancy(company, "CLOSED"))).andExpect(status().isOk());
        api.perform(post("/api/applications").contentType("application/json")
                .content(body(create("candidates", CANDIDATE), job))).andExpect(status().isConflict());
    }

    @Test void missingRecords() throws Exception {
        api.perform(post("/api/applications").contentType("application/json")
                .content(body(create("candidates", CANDIDATE), 99999))).andExpect(status().isNotFound());
        api.perform(get("/api/candidates/99999/applications")).andExpect(status().isNotFound());
    }

    @Test void invalidEmail() throws Exception {
        api.perform(post("/api/candidates").contentType("application/json")
                .content(CANDIDATE.replace("anna@example.org", "invalid"))).andExpect(status().isBadRequest());
    }
}
