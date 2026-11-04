package com.tacticalarena.engine.validation;

import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.PublicMatchView;

/** Only deliberately public fields. Never serialize MatchState itself into a network payload. */
public final class PublicProjection {
    private PublicProjection() {
    }

    public static PublicMatchView of(MatchState s) {
        return new PublicMatchView(s.engineVersion(), s.balanceVersion(), s.roundIndex(), s.simulatedSecond(),
                s.phase(), s.score(), s.ball(), s.possessionTeamId(),
                s.players().stream().map(p -> new PublicMatchView.PublicPlayer(p.id(), p.name(), p.teamId(),
                        p.position(), p.role(), p.zone(), p.x(), p.y(), p.energy(), p.isGoalkeeper(),
                        p.attributes(), p.naturalPosition(), p.slot())).toList(),
                s.benches());
    }
}
