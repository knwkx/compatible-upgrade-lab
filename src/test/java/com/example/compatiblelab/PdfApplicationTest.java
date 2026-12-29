package com.example.compatiblelab;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PdfApplicationTest {
    @Autowired private MockMvc mvc;

    @Test void servesPdfSummary() throws Exception {
        mvc.perform(get("/api/pdf/summary")).andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Upgrade compatibility sample"))
                .andExpect(jsonPath("$.pages").value(1));
    }

    @Test void servesHomePage() throws Exception {
        mvc.perform(get("/index.html")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Compatible Upgrade Lab")));
    }
}
