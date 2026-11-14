package com.tacticalarena.api.deploy;

import com.tacticalarena.api.fixtures.FixtureController;
import com.tacticalarena.api.matches.MatchService;
import com.tacticalarena.api.rooms.RoomService;
import com.tacticalarena.api.rooms.RoomSide;
import com.tacticalarena.engine.data.Archetype;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** What a hosted beta relies on: nothing cacheable, no cross-origin access unless listed, bounded rooms, no LAN leak. */
class HostingConfigTest {
    @Nested
    @WebMvcTest(FixtureController.class)
    class Defaults {
        @Autowired
        private MockMvc mvc;

        @Test
        void apiResponsesAreNeverStoredAndOtherOriginsGetNoCorsHeaders() throws Exception {
            mvc.perform(get("/api/fixtures/demo").header("Origin", "https://elsewhere.example"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Cache-Control", "no-store"))
                    .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
        }
    }

    @Nested
    @WebMvcTest(value = FixtureController.class, properties = "tactical-arena.cors.allowed-origins=https://beta.example")
    class ListedOrigin {
        @Autowired
        private MockMvc mvc;

        @Test
        void aListedOriginMayCallTheApiAndOthersStillMayNot() throws Exception {
            mvc.perform(get("/api/fixtures/demo").header("Origin", "https://beta.example"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Access-Control-Allow-Origin", "https://beta.example"));
            mvc.perform(get("/api/fixtures/demo").header("Origin", "https://elsewhere.example"))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void aHostedServerCapsOpenRoomsAndReportsNoPrivateAddresses() {
        RoomService rooms = new RoomService(new MatchService(), 1, Duration.ofHours(1), false);
        RoomSide side = new RoomSide("Elvin", Archetype.BALANCED, "4-3-3", null);
        rooms.create(side);
        assertThatThrownBy(() -> rooms.create(side)).hasMessageContaining("too many open rooms");
        assertThat(rooms.lanAddresses()).isEmpty();
    }
}
