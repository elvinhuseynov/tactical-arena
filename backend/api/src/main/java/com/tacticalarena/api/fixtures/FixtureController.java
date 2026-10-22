package com.tacticalarena.api.fixtures;

import com.tacticalarena.engine.data.Archetype;
import com.tacticalarena.engine.data.Squads;
import com.tacticalarena.engine.data.Squads.FixtureOptions;
import com.tacticalarena.engine.model.FormationId;
import com.tacticalarena.engine.model.PublicMatchView;
import com.tacticalarena.engine.validation.PublicProjection;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Read-only fixture preview for the web skeleton. Returns only the public projection, never MatchState. */
@RestController
@RequestMapping("/api/fixtures")
public class FixtureController {

    @GetMapping("/demo")
    public PublicMatchView demo(
            @RequestParam(defaultValue = "POSSESSION") Archetype blueSquad,
            @RequestParam(defaultValue = "COUNTER") Archetype redSquad,
            @RequestParam(defaultValue = "4-3-3") String blueFormation,
            @RequestParam(defaultValue = "4-4-2") String redFormation) {
        FixtureOptions options = new FixtureOptions(blueSquad, redSquad, FormationId.fromLabel(blueFormation),
                FormationId.fromLabel(redFormation), FixtureOptions.defaults().seed());
        return PublicProjection.of(Squads.createFixture(options));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail invalidFixture(IllegalArgumentException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }
}
