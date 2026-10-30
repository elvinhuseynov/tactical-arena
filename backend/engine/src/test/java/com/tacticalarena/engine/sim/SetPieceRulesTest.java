package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.data.Archetype;
import com.tacticalarena.engine.data.Squads;
import com.tacticalarena.engine.data.Squads.FixtureOptions;
import com.tacticalarena.engine.model.EventType;
import com.tacticalarena.engine.model.FormationId;
import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.MatchEvent;
import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.OutfieldAttributes;
import com.tacticalarena.engine.model.PlayerState;
import com.tacticalarena.engine.model.ReplayFrame;
import com.tacticalarena.engine.model.RoundResult;
import com.tacticalarena.engine.model.TargetedOrder;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.pitch.Pitch;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * D-077: laws at restarts, space around the ball carrier, and man-marking that keeps the back line intact. D-081:
 * heading decides set-piece duels.
 */
class SetPieceRulesTest {
    private static List<RoundResult> matches() {
        return LongStream.rangeClosed(1, 8).boxed().flatMap(seed -> Matches.fullMatch(seed).stream()).toList();
    }

    /**
     * The last keyframe before play moves on from this event: a player tiring during a goal kick's wait is a FATIGUE
     * event that re-tags the next keyframe, so those frames still belong to the restart.
     */
    private static ReplayFrame lastFrameOf(RoundResult r, String eventId) {
        java.util.Set<String> fatigue = new java.util.HashSet<>();
        for (MatchEvent e : r.events()) if (e.type() == EventType.FATIGUE) fatigue.add(e.id());
        ReplayFrame found = null;
        for (ReplayFrame f : r.replay()) {
            if (f.eventId().equals(eventId)) found = f;
            else if (found != null && fatigue.contains(f.eventId())) found = f;
            else if (found != null) break;
        }
        return found;
    }

    private static boolean opponentOf(ReplayFrame.PlayerPosition p, TeamId team) {
        return !p.id().startsWith(team.name());
    }

    @Test
    void opponentsKeepTheirDistanceWhenAFreeKickCornerOrThrowInIsTaken() {
        int checked = 0;
        for (RoundResult r : matches()) {
            for (MatchEvent e : r.events()) {
                if (e.type() != EventType.RESTART) continue;
                String kind = String.valueOf(e.evidence().get("restart"));
                double required = switch (kind) {
                    case "FREE_KICK", "CORNER" -> 9.15;
                    case "THROW_IN" -> 2.0;
                    default -> -1;
                };
                if (required < 0) continue;
                ReplayFrame taken = lastFrameOf(r, e.id());
                for (ReplayFrame.PlayerPosition p : taken.players()) {
                    if (!opponentOf(p, e.teamId())) continue;
                    double metres = Pitch.meters(p.x(), p.y(), e.from().x(), e.from().y());
                    assertTrue(metres >= required - 0.5, p.id() + " " + metres + " m from the ball at " + kind + " " + e.id());
                }
                checked++;
            }
        }
        assertTrue(checked > 50, "too few restarts checked: " + checked);
    }

    @Test
    void attackersWaitOutsideThePenaltyAreaUntilAGoalKickIsTaken() {
        int checked = 0;
        double boxDepth = Pitch.unitsX(16.5);
        double boxHalfWidth = 20.16 / Pitch.WIDTH_M * Pitch.SIZE;
        for (RoundResult r : matches()) {
            for (MatchEvent e : r.events()) {
                if (e.type() != EventType.RESTART || !"GOAL_KICK".equals(e.evidence().get("restart"))) continue;
                if (e.second() >= r.publicSummary().toSecond() - 30) continue;
                ReplayFrame taken = lastFrameOf(r, e.id());
                TeamId keeper = e.teamId();
                for (ReplayFrame.PlayerPosition p : taken.players()) {
                    if (!opponentOf(p, keeper)) continue;
                    boolean inBox = Pitch.rel(keeper, p.x()) < boxDepth && Math.abs(Pitch.rel(keeper, p.y()) - 5000) <= boxHalfWidth;
                    assertTrue(!inBox, p.id() + " in the box when the goal kick " + e.id() + " is taken");
                }
                checked++;
            }
        }
        assertTrue(checked > 20, "too few goal kicks checked: " + checked);
    }

    @Test
    void opponentsDoNotStandOnTheBallCarrierInOpenPlay() {
        int frames = 0;
        int crowded = 0;
        for (RoundResult r : matches()) {
            Map<String, MatchEvent> byId = new java.util.HashMap<>();
            for (MatchEvent e : r.events()) byId.put(e.id(), e);
            for (ReplayFrame f : r.replay()) {
                MatchEvent e = byId.get(f.eventId());
                // Only steps that ended with the same side on the ball (a completed pass or carry).
                if (e == null || f.possessionTeamId() == null || !Boolean.TRUE.equals(e.evidence().get("completed"))) continue;
                if (e.type() != EventType.PASS && e.type() != EventType.DRIBBLE) continue;
                frames++;
                for (ReplayFrame.PlayerPosition p : f.players()) {
                    if (p.id().startsWith(f.possessionTeamId().name())) continue;
                    if (Pitch.meters(p.x(), p.y(), f.ball().x(), f.ball().y()) < 0.95) {
                        crowded++;
                        break;
                    }
                }
            }
        }
        assertTrue(frames > 1000 && crowded == 0, crowded + " of " + frames + " frames had an opponent on the carrier");
    }

    @Test
    void markingAStrikerKeepsTheBackLineIntact() {
        double free = 0;
        double marked = 0;
        for (long seed = 1; seed <= 12; seed++) {
            MatchState fixture = Squads.createFixture(new FixtureOptions(Archetype.BALANCED, Archetype.BALANCED,
                    FormationId.F_4_3_3, FormationId.F_4_4_2, seed));
            ManagerOrders blue = fixture.activeOrders().blue();
            free += backLineDepth(Matches.play(fixture, Map.of(), MatchState.ROUNDS));
            marked += backLineDepth(Matches.play(fixture, Map.of(TeamId.BLUE, new ManagerOrders(blue.formation(),
                    blue.tactics(), new TargetedOrder.MarkPlayer("RED-BALANCED-10"))), MatchState.ROUNDS));
        }
        assertTrue(Math.abs(marked - free) / 12 < 1.0, "back line moved from " + free / 12 + " m to " + marked / 12 + " m");
    }

    /** Mean depth (m from goal) of BLUE's deepest back-four player while RED has the ball. */
    private static double backLineDepth(List<RoundResult> rounds) {
        double sum = 0;
        int n = 0;
        for (RoundResult r : rounds) {
            for (ReplayFrame f : r.replay()) {
                if (f.possessionTeamId() != TeamId.RED) continue;
                double deepest = Double.MAX_VALUE;
                for (ReplayFrame.PlayerPosition p : f.players()) {
                    int slot = Integer.parseInt(p.id().substring(p.id().lastIndexOf('-') + 1));
                    if (p.id().startsWith("BLUE") && slot >= 2 && slot <= 5) deepest = Math.min(deepest, p.x());
                }
                sum += deepest * Pitch.LENGTH_M / Pitch.SIZE;
                n++;
            }
        }
        return sum / n;
    }

    @Test
    void betterHeadersWinMoreSetPieceDuels() {
        // Same squads and seeds; only BLUE's heading is raised by 20, so any gap in deliveries won is heading's doing.
        // +20 heading is +0.4 logit in the duel (SetPieces.duelSkill), about +7 points at a ~25% win rate; 60 matches
        // give roughly 250 deliveries a side, enough to see a 4-point gap reliably.
        int[] won = new int[2];
        int[] taken = new int[2];
        for (long seed = 1; seed <= 60; seed++) {
            MatchState base = Matches.mirroredFixture(seed);
            List<PlayerState> players = base.players().stream().map(p -> p.teamId() == TeamId.BLUE
                    && p.attributes() instanceof OutfieldAttributes a ? new PlayerState(p.id(), p.name(), p.teamId(),
                    p.position(), p.slot(), p.role(), p.zone(), p.x(), p.y(), p.energy(), new OutfieldAttributes(a.pace(),
                    a.passing(), a.ballControl(), a.finishing(), a.defending(), a.stamina(), Math.min(100, a.heading() + 20)))
                    : p).toList();
            MatchState start = new MatchState(base.engineVersion(), base.balanceVersion(), 0, 0, base.score(), base.ball(),
                    base.possessionTeamId(), players, base.activeOrders(), base.firstHalfKickoff(), base.rngState());
            for (RoundResult r : Matches.play(start, Map.of(), MatchState.ROUNDS)) {
                for (MatchEvent e : r.events()) {
                    if (e.type() != EventType.PASS || e.evidence().get("setPiece") == null) continue;
                    int side = e.teamId().ordinal();
                    taken[side]++;
                    if (Boolean.TRUE.equals(e.evidence().get("completed"))) won[side]++;
                }
            }
        }
        double blue = (double) won[TeamId.BLUE.ordinal()] / taken[TeamId.BLUE.ordinal()];
        double red = (double) won[TeamId.RED.ordinal()] / taken[TeamId.RED.ordinal()];
        assertTrue(taken[0] > 150 && taken[1] > 150, "too few deliveries");
        assertTrue(blue > red + 0.04, "BLUE (heading +20) won " + blue + " of deliveries, RED " + red);
    }

    @Test
    void aRestartStillBeingSetUpWhenTheRoundEndsIsTakenInTheNextRound() {
        // D-084: the next round resumes it with the same taker at the same spot, instead of taking it where he stood.
        int carried = 0;
        for (long seed = 1; seed <= 24; seed++) {
            List<RoundResult> rounds = Matches.fullMatch(seed);
            for (int k = 0; k + 1 < rounds.size(); k++) {
                var pending = rounds.get(k).nextState().pendingRestart();
                if (pending == null || rounds.get(k).nextState().simulatedSecond() == MatchState.HALF_TIME_SECONDS) continue;
                carried++;
                String expected = pending.restart().equals("OFFSIDE") ? "OFFSIDE_FREE_KICK" : pending.restart();
                MatchEvent first = rounds.get(k + 1).events().stream().filter(e -> e.type() == EventType.RESTART)
                        .findFirst().orElseThrow();
                assertTrue(first.evidence().get("restart").equals(expected), "round " + (k + 1) + " of seed " + seed
                        + " carried a " + expected + " but first restarted with " + first.evidence().get("restart"));
                if (!expected.equals("CORNER")) {
                    assertTrue(first.actorId().equals(pending.takerId()), "a different player took the carried restart");
                }
            }
        }
        assertTrue(carried > 5, "too few restarts carried across rounds: " + carried);
    }
}
