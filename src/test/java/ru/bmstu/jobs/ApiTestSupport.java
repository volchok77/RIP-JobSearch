package ru.bmstu.jobs;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
abstract class ApiTestSupport {
    @Autowired MockMvc api;
    @Autowired ObjectMapper json;

    static final String COMPANY = """
        {"name":"Orbit","description":"Software","website":"https://example.org"}
        """;

    String vacancy(long company, String state) {
        return """
            {"title":"Java Developer","description":"Backend","requirements":"Spring",
             "companyId":%d,"salary":120000,"status":"%s"}
            """.formatted(company, state);
    }

    long create(String path, String body) throws Exception {
        byte[] response = api.perform(post("/api/" + path).contentType("application/json").content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsByteArray();
        return json.readTree(response).required("id").asLong();
    }

}
