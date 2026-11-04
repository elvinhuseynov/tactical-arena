package com.tacticalarena.api.matches;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MatchController.class)
@Import(MatchService.class)
class MatchControllerTest {
    private static final String SETUP = """
            {"seed": 42,
             "blue": {"squad": "POSSESSION", "formation": "4-3-3", "controller": "MANUAL",
                      "tactics": {"buildUp": "DIRECT", "defensivePosture": "HIGH", "attackFocus": "LEFT",
                                  "defensiveWidth": "NARROW", "afterRegain": "COUNTER"},
                      "targeted": {"kind": "MARK_PLAYER", "playerId": "RED-COUNTER-10"}},
             "red": {"squad": "COUNTER", "formation": "4-4-2", "controller": "COUNTER"}}
            """;

    /** Keys that only exist on private shapes; none may appear anywhere in the replay. */
    private static final List<String> PRIVATE_KEYS = List.of("activeOrders", "rngState", "privateAudit", "decisions",
            "ordersUsed", "tactics", "targeted", "targetedOrder");

    @Autowired
    private MockMvc mvc;

    @Test
    void replayCoversTheWholeMatchWithPublicShapesOnly() throws Exception {
        String body = mvc.perform(post("/api/matches").contentType(MediaType.APPLICATION_JSON).content(SETUP))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rounds.length()").value(10))
                .andExpect(jsonPath("$.kickoff.players.length()").value(22))
                .andExpect(jsonPath("$.rounds[9].after.phase").value("FULL_TIME"))
                .andExpect(jsonPath("$.rounds[0].broadcast.playerIds.length()").value(22))
                .andExpect(jsonPath("$.rounds[0].broadcast.frames[0].xy.length()").value(44))
                .andReturn().getResponse().getContentAsString();
        for (String key : PRIVATE_KEYS) assertThat(body).doesNotContain("\"" + key + "\"");
    }

    @Test
    void revealReplaysTheSameMatch() throws Exception {
        String replay = mvc.perform(post("/api/matches").contentType(MediaType.APPLICATION_JSON).content(SETUP))
                .andReturn().getResponse().getContentAsString();
        mvc.perform(post("/api/matches/reveal").contentType(MediaType.APPLICATION_JSON).content(SETUP))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plans.blue.length()").value(10))
                .andExpect(jsonPath("$.plans.blue[9].tactics.buildUp").value("DIRECT"))
                .andExpect(jsonPath("$.plans.blue[0].targeted.kind").value("MARK_PLAYER"))
                .andExpect(jsonPath("$.finalScore.blue").value(scoreIn(replay, "blue")))
                .andExpect(jsonPath("$.finalScore.red").value(scoreIn(replay, "red")));
    }

    @Test
    void rejectsIllegalTargetedOrder() throws Exception {
        String ownPlayer = SETUP.replace("RED-COUNTER-10", "BLUE-POSSESSION-10");
        mvc.perform(post("/api/matches").contentType(MediaType.APPLICATION_JSON).content(ownPlayer))
                .andExpect(status().isBadRequest());
    }

    private static String playBody(int rounds) {
        String order = """
                {"formation": "4-3-3", "tactics": {"buildUp": "MIXED", "defensivePosture": "MID", "attackFocus": "BALANCED",
                 "defensiveWidth": "BALANCED", "afterRegain": "SECURE"}, "targeted": {"kind": "NONE", "playerId": null}}""";
        return "{\"setup\": " + SETUP + ", \"orders\": [" + String.join(",", java.util.Collections.nCopies(rounds, order)) + "]}";
    }

    @Test
    void playReturnsOnlyTheLatestRoundWithPublicShapes() throws Exception {
        String body = mvc.perform(post("/api/matches/play").contentType(MediaType.APPLICATION_JSON).content(playBody(3)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roundIndex").value(2))
                .andExpect(jsonPath("$.round.summary.fromSecond").value(1080))
                .andExpect(jsonPath("$.round.broadcast.playerIds.length()").value(22))
                .andReturn().getResponse().getContentAsString();
        for (String key : PRIVATE_KEYS) assertThat(body).doesNotContain("\"" + key + "\"");
    }

    @Test
    void playRevealOnlyAtFullTimeAndOnlyAgainstABot() throws Exception {
        mvc.perform(post("/api/matches/play/reveal").contentType(MediaType.APPLICATION_JSON).content(playBody(9)))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/matches/play/reveal").contentType(MediaType.APPLICATION_JSON).content(playBody(10)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plans.red.length()").value(10));
        String bothHuman = playBody(1).replace("\"controller\": \"COUNTER\"", "\"controller\": \"MANUAL\"");
        mvc.perform(post("/api/matches/play").contentType(MediaType.APPLICATION_JSON).content(bothHuman))
                .andExpect(status().isBadRequest());
    }

    private static int scoreIn(String replay, String team) {
        int after = replay.lastIndexOf("\"after\"");
        int score = replay.indexOf("\"score\"", after);
        int key = replay.indexOf("\"" + team + "\":", score) + team.length() + 3;
        int end = key;
        while (Character.isDigit(replay.charAt(end))) end++;
        return Integer.parseInt(replay.substring(key, end));
    }

    private static String withBlueLineup(String lineup) {
        return SETUP.replace("\"targeted\": {\"kind\": \"MARK_PLAYER\", \"playerId\": \"RED-COUNTER-10\"}},",
                "\"targeted\": {\"kind\": \"MARK_PLAYER\", \"playerId\": \"RED-COUNTER-10\"}, \"lineup\": " + lineup + "},");
    }

    @Test
    void aLineupSwapIsPlayedAndShownPublicly() throws Exception {
        // 4-3-3 slots: 1 GK, 2-5 back four, 6-8 midfield, 9 W, 10 ST, 11 W. Swap the striker into the left-back slot.
        String lineup = "[\"BLUE-POSSESSION-1\", \"BLUE-POSSESSION-10\", \"BLUE-POSSESSION-3\", \"BLUE-POSSESSION-4\", \"BLUE-POSSESSION-5\","
                + " \"BLUE-POSSESSION-6\", \"BLUE-POSSESSION-7\", \"BLUE-POSSESSION-8\", \"BLUE-POSSESSION-9\", \"BLUE-POSSESSION-2\", \"BLUE-POSSESSION-11\"]";
        mvc.perform(post("/api/matches").contentType(MediaType.APPLICATION_JSON).content(withBlueLineup(lineup)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kickoff.players[1].id").value("BLUE-POSSESSION-10"))
                .andExpect(jsonPath("$.kickoff.players[1].naturalPosition").value("ST"))
                .andExpect(jsonPath("$.kickoff.players[1].position").value(not("ST")));
    }

    @Test
    void anInvalidLineupIsRefusedWithAReason() throws Exception {
        mvc.perform(post("/api/matches").contentType(MediaType.APPLICATION_JSON).content(withBlueLineup("[\"BLUE-POSSESSION-1\"]")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("BLUE lineup must name all 11 players"));
    }

    @Test
    void theCounterBotSubstitutesAndEachSubstitutionIsSeenWhenItIsMade() throws Exception {
        tools.jackson.databind.ObjectMapper json = new tools.jackson.databind.ObjectMapper();
        tools.jackson.databind.JsonNode replay = json.readTree(mvc.perform(post("/api/matches").contentType(MediaType.APPLICATION_JSON)
                .content(SETUP)).andReturn().getResponse().getContentAsString());
        tools.jackson.databind.JsonNode reveal = json.readTree(mvc.perform(post("/api/matches/reveal").contentType(MediaType.APPLICATION_JSON)
                .content(SETUP)).andReturn().getResponse().getContentAsString());
        int announced = 0;
        int planned = 0;
        for (int r = 0; r < 10; r++) {
            int inRound = 0;
            for (tools.jackson.databind.JsonNode e : replay.get("rounds").get(r).get("events")) {
                if (e.get("type").asText().equals("SUBSTITUTION")) {
                    assertThat(e.get("teamId").asText()).isEqualTo("RED");
                    inRound++;
                }
            }
            int sealed = reveal.get("plans").get("red").get(r).get("substitutions").size();
            assertThat(inRound).as("round %d", r + 1).isEqualTo(sealed);
            announced += inRound;
            planned += sealed;
        }
        assertThat(replay.get("rounds").get(0).get("events").toString()).doesNotContain("SUBSTITUTION");
        assertThat(announced).isEqualTo(planned).isPositive().isLessThanOrEqualTo(5);
        assertThat(replay.get("rounds").get(9).get("after").get("benches").get("red").get("used").asInt()).isEqualTo(planned);
    }
}
