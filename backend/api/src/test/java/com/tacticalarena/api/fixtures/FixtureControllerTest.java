package com.tacticalarena.api.fixtures;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FixtureController.class)
class FixtureControllerTest {
    @Autowired
    private MockMvc mvc;

    @Test
    void demoFixtureIsPublicOnly() throws Exception {
        mvc.perform(get("/api/fixtures/demo").param("blueFormation", "4-2-3-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.players.length()").value(22))
                .andExpect(jsonPath("$.score.blue").value(0))
                .andExpect(jsonPath("$.phase").value("FIRST_HALF"))
                .andExpect(jsonPath("$.activeOrders").doesNotExist())
                .andExpect(jsonPath("$.rngState").doesNotExist())
                .andExpect(jsonPath("$.players[0].goalkeeper").value(true));
    }

    @Test
    void rejectsUnknownFormation() throws Exception {
        mvc.perform(get("/api/fixtures/demo").param("redFormation", "3-5-2"))
                .andExpect(status().isBadRequest());
    }
}
