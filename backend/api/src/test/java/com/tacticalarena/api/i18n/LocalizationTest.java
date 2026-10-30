package com.tacticalarena.api.i18n;

import com.jayway.jsonpath.JsonPath;
import com.tacticalarena.api.fixtures.FixtureController;
import com.tacticalarena.api.matches.MatchController;
import com.tacticalarena.api.matches.MatchService;
import com.tacticalarena.api.tactics.TacticsController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({MatchController.class, FixtureController.class, TacticsController.class})
@Import(MatchService.class)
class LocalizationTest {
    @Autowired MockMvc mvc;
    private static final String SETUP = """
        {"seed":42,"blue":{"squad":"BALANCED","formation":"4-3-3","controller":"MANUAL"},
         "red":{"squad":"BALANCED","formation":"4-4-2","controller":"PASSIVE"}}
        """;

    @Test void negotiatesRegionalWeightedAndUnsupportedLanguages() {
        assertThat(ApiMessages.locale("az-AZ, en;q=0.7").getLanguage()).isEqualTo("az");
        assertThat(ApiMessages.locale("de, tr-TR;q=0.9, ru;q=0.8").getLanguage()).isEqualTo("tr");
        assertThat(ApiMessages.locale("ru-RU").getLanguage()).isEqualTo("ru");
        assertThat(ApiMessages.locale("fr")).isEqualTo(Locale.ENGLISH);
        assertThat(ApiMessages.locale("invalid;!")).isEqualTo(Locale.ENGLISH);
    }

    @Test void localizesValidationForEveryControllerAndMalformedInput() throws Exception {
        for (String language : List.of("az", "tr", "ru")) {
            mvc.perform(post("/api/matches").header("Accept-Language", language)
                    .contentType(MediaType.APPLICATION_JSON).content("{\"seed\":42}"))
                .andExpect(status().isBadRequest()).andExpect(header().string("Content-Language", language))
                .andExpect(jsonPath("$.detail").value(ApiMessages.text("error.2", Locale.forLanguageTag(language))))
                .andExpect(jsonPath("$.messageKey").value("Both sides are required"));
            mvc.perform(get("/api/fixtures/demo").param("blueFormation", "bad").header("Accept-Language", language))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.messageKey").value("Invalid formation {0}"))
                .andExpect(jsonPath("$.messageValues[0]").value("bad"));
            mvc.perform(post("/api/tactics/preview").header("Accept-Language", language)
                    .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value(ApiMessages.text("error.16", Locale.forLanguageTag(language))));
            mvc.perform(post("/api/matches").header("Accept-Language", language)
                    .contentType(MediaType.APPLICATION_JSON).content("{broken"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.messageKey").value("Invalid request. Check the supplied values."));
        }
    }

    @Test void localizesRoutingAndContentTypeErrors() throws Exception {
        mvc.perform(get("/api/matches").header("Accept-Language", "ru"))
            .andExpect(status().isMethodNotAllowed()).andExpect(header().exists("Allow"))
            .andExpect(jsonPath("$.detail").value("Этот метод запроса не поддерживается."));
        mvc.perform(get("/api/does-not-exist").header("Accept-Language", "az"))
            .andExpect(status().isNotFound()).andExpect(jsonPath("$.detail").value("İstənilən resurs tapılmadı."));
        mvc.perform(post("/api/matches").header("Accept-Language", "tr").contentType(MediaType.TEXT_PLAIN).content("test"))
            .andExpect(status().isUnsupportedMediaType()).andExpect(jsonPath("$.messageKey").value("This content type is not supported. Send JSON."));
    }

    @Test void localizedReplayChangesOnlyPresentationAndKeepsMessageDescriptors() throws Exception {
        String baseline = replay("en");
        for (String language : List.of("az", "tr", "ru")) {
            String localized = replay(language);
            for (String path : List.of("$.kickoff", "$.rounds[*].events", "$.rounds[*].broadcast", "$.rounds[*].after")) {
                Object expected = JsonPath.read(baseline, path);
                assertThat((Object) JsonPath.read(localized, path)).as(path).isEqualTo(expected);
            }
            List<String> keys = JsonPath.read(localized, "$.rounds[*].summary.keyEvents[*].explanationMessages[*].key");
            assertThat(keys).isNotEmpty().doesNotContain("Invalid request. Check the supplied values.");
            assertThat(localized).isNotEqualTo(baseline);
        }
        mvc.perform(get("/api/fixtures/demo").header("Accept-Language", "de"))
            .andExpect(status().isOk()).andExpect(header().string("Content-Language", "en"));
    }
    private String replay(String language) throws Exception {
        return mvc.perform(post("/api/matches").header("Accept-Language", language)
                .contentType(MediaType.APPLICATION_JSON).content(SETUP))
            .andExpect(status().isOk()).andExpect(header().string("Content-Language", language))
            .andExpect(header().string("Vary", "Accept-Language"))
            .andReturn().getResponse().getContentAsString();
    }
}
