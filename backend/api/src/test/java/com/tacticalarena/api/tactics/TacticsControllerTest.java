package com.tacticalarena.api.tactics;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TacticsController.class)
class TacticsControllerTest {
    @Autowired
    private MockMvc mvc;

    @Test
    void returnsTheEngineTargetsOfAll22PlayersForASampleSituation() throws Exception {
        mvc.perform(post("/api/tactics/preview").contentType(MediaType.APPLICATION_JSON).content("""
                        {"squad": "BALANCED", "formation": "4-2-3-1", "scenario": "DEFENDING",
                         "tactics": {"buildUp": "SHORT", "defensivePosture": "HIGH", "attackFocus": "LEFT",
                                     "defensiveWidth": "NARROW", "afterRegain": "SECURE"}}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scenario").value("DEFENDING"))
                .andExpect(jsonPath("$.players.length()").value(22));
    }

    @Test
    void refusesAnIncompleteRequest() throws Exception {
        mvc.perform(post("/api/tactics/preview").contentType(MediaType.APPLICATION_JSON).content("{\"squad\": \"BALANCED\"}"))
                .andExpect(status().isBadRequest());
    }
}
