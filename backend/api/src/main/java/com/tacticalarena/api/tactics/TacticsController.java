package com.tacticalarena.api.tactics;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.data.Archetype;
import com.tacticalarena.engine.model.FormationId;
import com.tacticalarena.engine.model.TeamTactics;
import com.tacticalarena.engine.sim.ShapePreview;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Planning aid (D-090): the engine's target positions for your own orders in a sample situation. It takes only the
 * caller's own orders and simulates nothing, so it reveals nothing about any opponent.
 */
@RestController
@RequestMapping("/api/tactics")
public class TacticsController {

    public record PreviewRequest(Archetype squad, String formation, TeamTactics tactics, ShapePreview.Scenario scenario) {
    }

    @PostMapping("/preview")
    public ShapePreview.Result preview(@RequestBody PreviewRequest request) {
        if (request.squad() == null || request.formation() == null || request.tactics() == null || request.scenario() == null) {
            throw new IllegalArgumentException("squad, formation, tactics and scenario are required");
        }
        return ShapePreview.preview(request.squad(), FormationId.fromLabel(request.formation()), request.tactics(), request.scenario(),
                EngineBalanceConfig.defaults());
    }

}
