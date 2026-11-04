package com.tacticalarena.api.rooms;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.tacticalarena.api.matches.MatchService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** D-091: two managers, one match; neither ever receives the other's orders before full time. */
@WebMvcTest(RoomController.class)
@Import({MatchService.class, RoomService.class})
class RoomControllerTest {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String HOST = "{\"name\": \"Elvin\", \"squad\": \"POSSESSION\", \"formation\": \"4-3-3\"}";
    private static final String GUEST = "{\"name\": \"Aysel\", \"squad\": \"COUNTER\", \"formation\": \"4-4-2\"}";
    /** Blue's secret plan: a high press and man-marking Red's #10. */
    private static final String BLUE_ORDERS = """
            {"formation": "4-3-3", "tactics": {"buildUp": "DIRECT", "defensivePosture": "HIGH", "attackFocus": "LEFT",
             "defensiveWidth": "NARROW", "afterRegain": "COUNTER"}, "targeted": {"kind": "MARK_PLAYER", "playerId": "RED-COUNTER-10"}}
            """;
    private static final String RED_ORDERS = """
            {"formation": "4-4-2", "tactics": {"buildUp": "SHORT", "defensivePosture": "LOW", "attackFocus": "RIGHT",
             "defensiveWidth": "WIDE", "afterRegain": "SECURE"}, "targeted": {"kind": "NONE", "playerId": null}}
            """;

    @Autowired
    private MockMvc mvc;

    private JsonNode body(ResultActions r) throws Exception {
        return JSON.readTree(r.andReturn().getResponse().getContentAsString());
    }

    private JsonNode seat(String path, String side) throws Exception {
        return body(mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(side)).andExpect(status().isOk()));
    }

    private ResultActions view(String code, String token) throws Exception {
        return mvc.perform(get("/api/rooms/" + code).header(RoomController.TOKEN, token));
    }

    private ResultActions seal(String code, String token, String orders) throws Exception {
        return mvc.perform(post("/api/rooms/" + code + "/orders").header(RoomController.TOKEN, token)
                .contentType(MediaType.APPLICATION_JSON).content(orders));
    }

    @Test
    void twoManagersPlayARoundOnlyOnceBothHaveSealedAndNeitherSeesTheOtherOrders() throws Exception {
        JsonNode blue = seat("/api/rooms", HOST);
        String code = blue.get("code").asText();
        assertThat(blue.get("team").asText()).isEqualTo("BLUE");
        view(code, blue.get("token").asText()).andExpect(jsonPath("$.phase").value("WAITING_FOR_OPPONENT"));

        JsonNode red = seat("/api/rooms/" + code + "/join", GUEST);
        assertThat(red.get("team").asText()).isEqualTo("RED");
        view(code, red.get("token").asText())
                .andExpect(jsonPath("$.phase").value("ORDERS"))
                .andExpect(jsonPath("$.names.blue").value("Elvin"))
                .andExpect(jsonPath("$.kickoff.players.length()").value(22));

        seal(code, blue.get("token").asText(), BLUE_ORDERS).andExpect(status().isOk())
                .andExpect(jsonPath("$.sealed.blue").value(true)).andExpect(jsonPath("$.rounds.length()").value(0));
        String redSees = view(code, red.get("token").asText()).andExpect(jsonPath("$.sealed.blue").value(true))
                .andExpect(jsonPath("$.yourOrders.length()").value(0)).andReturn().getResponse().getContentAsString();
        assertThat(redSees).doesNotContain("MARK_PLAYER").doesNotContain("\"buildUp\":\"DIRECT\"").doesNotContain("\"defensivePosture\":\"HIGH\"");

        seal(code, red.get("token").asText(), RED_ORDERS).andExpect(status().isOk())
                .andExpect(jsonPath("$.rounds.length()").value(1)).andExpect(jsonPath("$.nextRound").value(1))
                .andExpect(jsonPath("$.sealed.blue").value(false));
        String blueSees = view(code, blue.get("token").asText()).andExpect(jsonPath("$.rounds.length()").value(1))
                .andExpect(jsonPath("$.yourOrders[0].tactics.buildUp").value("DIRECT"))
                .andReturn().getResponse().getContentAsString();
        assertThat(blueSees).doesNotContain("\"defensiveWidth\":\"WIDE\"").doesNotContain("\"buildUp\":\"SHORT\"");
    }

    @Test
    void seatsAreCheckedAndNothingIsRevealedBeforeFullTime() throws Exception {
        JsonNode blue = seat("/api/rooms", HOST);
        String code = blue.get("code").asText();
        String token = blue.get("token").asText();
        view(code, "not-a-seat").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("This seat token does not belong to room " + code));
        seal(code, token, BLUE_ORDERS).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Both managers must join before orders can be sealed"));
        JsonNode red = seat("/api/rooms/" + code + "/join", GUEST);
        mvc.perform(post("/api/rooms/" + code + "/join").contentType(MediaType.APPLICATION_JSON).content(GUEST))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value("Room " + code + " is full"));
        seal(code, token, BLUE_ORDERS).andExpect(status().isOk());
        seal(code, token, BLUE_ORDERS).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Orders for round 1 are already sealed"));
        mvc.perform(get("/api/rooms/" + code + "/reveal").header(RoomController.TOKEN, red.get("token").asText()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value("The reveal is only available at full time"));
        mvc.perform(get("/api/rooms/NOPE99").header(RoomController.TOKEN, token))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value("Room NOPE99 does not exist"));
    }

    @Test
    void aWholeMatchEndsInTheSameRevealForBothManagers() throws Exception {
        JsonNode blue = seat("/api/rooms", HOST);
        String code = blue.get("code").asText();
        JsonNode red = seat("/api/rooms/" + code + "/join", GUEST);
        int goals = 0;
        for (int round = 0; round < 10; round++) {
            seal(code, blue.get("token").asText(), BLUE_ORDERS).andExpect(status().isOk());
            JsonNode v = body(seal(code, red.get("token").asText(), RED_ORDERS).andExpect(status().isOk()));
            JsonNode g = v.get("rounds").get(round).get("summary").get("goals");
            goals += g.get("blue").asInt() + g.get("red").asInt();
        }
        view(code, blue.get("token").asText()).andExpect(jsonPath("$.phase").value("FULL_TIME"));
        seal(code, blue.get("token").asText(), BLUE_ORDERS).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("The match has finished"));
        JsonNode a = body(mvc.perform(get("/api/rooms/" + code + "/reveal").header(RoomController.TOKEN, blue.get("token").asText())));
        JsonNode b = body(mvc.perform(get("/api/rooms/" + code + "/reveal").header(RoomController.TOKEN, red.get("token").asText())));
        assertThat(a).isEqualTo(b);
        assertThat(a.get("plans").get("blue").size()).isEqualTo(10);
        assertThat(a.get("plans").get("red").get(9).get("tactics").get("defensivePosture").asText()).isEqualTo("LOW");
        assertThat(a.get("finalScore").get("blue").asInt() + a.get("finalScore").get("red").asInt()).isEqualTo(goals);
    }

    @Test
    void aSubstitutionStaysSecretUntilItsRoundIsPlayedAndIsThenSeenByBoth() throws Exception {
        JsonNode blue = seat("/api/rooms", HOST);
        String code = blue.get("code").asText();
        JsonNode red = seat("/api/rooms/" + code + "/join", GUEST);
        String blueToken = blue.get("token").asText();
        String redToken = red.get("token").asText();
        view(code, redToken).andExpect(jsonPath("$.kickoff.benches.blue.players.length()").value(7));
        String early = BLUE_ORDERS.replace("}}\n", "}, \"substitutions\": [{\"outId\": \"BLUE-POSSESSION-10\", \"inId\": \"BLUE-POSSESSION-18\"}]}\n");
        seal(code, blueToken, early).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Substitutions are made between rounds, not before kick-off"));
        seal(code, blueToken, BLUE_ORDERS).andExpect(status().isOk());
        seal(code, redToken, RED_ORDERS).andExpect(status().isOk());

        seal(code, blueToken, early).andExpect(status().isOk());
        String redSees = view(code, redToken).andReturn().getResponse().getContentAsString();
        assertThat(redSees).doesNotContain("SUBSTITUTION").doesNotContain("\"inId\"");
        seal(code, redToken, RED_ORDERS).andExpect(status().isOk());
        JsonNode after = body(view(code, redToken));
        JsonNode first = after.get("rounds").get(1).get("events").get(0);
        assertThat(first.get("type").asText()).isEqualTo("SUBSTITUTION");
        assertThat(first.get("actorId").asText()).isEqualTo("BLUE-POSSESSION-18");
        assertThat(after.get("rounds").get(1).get("after").get("benches").get("blue").get("used").asInt()).isEqualTo(1);
        seal(code, blueToken, BLUE_ORDERS.replace("}}\n", "}, \"substitutions\": [{\"outId\": \"BLUE-POSSESSION-10\", \"inId\": \"BLUE-POSSESSION-17\"}]}\n"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value("BLUE-POSSESSION-10 is not on the pitch for this side"));
    }
}
