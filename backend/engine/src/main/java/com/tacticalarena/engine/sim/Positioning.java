package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.Position;
import com.tacticalarena.engine.model.TargetedOrder;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.model.TeamTactics;
import com.tacticalarena.engine.pitch.FormationSlot;
import com.tacticalarena.engine.pitch.Formations;
import com.tacticalarena.engine.pitch.Pitch;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * TA-008: tactical orders change where footballers want to be; physical ability limits how fast they get there.
 * All target maths happens in the team's own frame and is converted back to absolute coordinates.
 */
final class Positioning {
    private static final int MIN = 100;
    private static final int MAX = Pitch.SIZE - 100;

    private Positioning() {
    }

    /** Second-last defender of {@code defending}, expressed in the attacking team's frame. */
    static double offsideLine(Sim sim, TeamId defending) {
        List<Double> xs = new ArrayList<>();
        for (Body b : sim.team(defending)) xs.add(b.relX());
        xs.sort(Comparator.naturalOrder());
        return Pitch.SIZE - xs.get(1);
    }

    static void assignTargets(Sim sim) {
        if (sim.kickoffSetup != null) {
            for (Body b : sim.bodies) {
                double[] anchor = kickoffAnchor(sim, b, sim.kickoffSetup);
                b.targetX = anchor[0];
                b.targetY = anchor[1];
                b.sprinting = false;
            }
        } else if (sim.setPieceSetup != null) {
            assignSetPiece(sim, sim.setPieceSetup);
        } else {
            for (TeamId team : TeamId.values()) assignTeam(sim, team);
            spaceTeammates(sim);
        }
        Body taker = sim.restartTaker;
        if (taker != null) {
            taker.targetX = sim.restartSpotX;
            taker.targetY = sim.restartSpotY;
        }
        enforceRestartExclusion(sim);
    }

    /**
     * Laws at restarts (D-077): while a free kick, corner or throw-in waits, the opponents' targets are pushed out to
     * the required distance from the ball; while a goal kick waits, out of the kicking side's penalty area.
     */
    private static void enforceRestartExclusion(Sim sim) {
        TeamId kicking = sim.exclusionTeam;
        if (kicking == null) return;
        for (Body b : sim.team(kicking.opponent())) {
            if (sim.exclusionPenaltyArea) {
                double edge = Pitch.unitsX(16.5) + sim.config.restarts().penaltyAreaMarginUnits();
                boolean inside = Pitch.rel(kicking, b.targetX) < edge
                        && Math.abs(Pitch.rel(kicking, b.targetY) - 5000) <= 20.16 / Pitch.WIDTH_M * Pitch.SIZE;
                if (inside) b.targetX = Pitch.rel(kicking, edge);
                continue;
            }
            double r = sim.exclusionMeters;
            double dxm = (b.targetX - sim.exclusionX) * Pitch.LENGTH_M / Pitch.SIZE;
            double dym = (b.targetY - sim.exclusionY) * Pitch.WIDTH_M / Pitch.SIZE;
            double d = Math.hypot(dxm, dym);
            if (d >= r) continue;
            // Someone already inside the circle backs off from where he stands instead of walking through the ball.
            double hx = (b.x - sim.exclusionX) * Pitch.LENGTH_M / Pitch.SIZE;
            double hy = (b.y - sim.exclusionY) * Pitch.WIDTH_M / Pitch.SIZE;
            double here = Math.hypot(hx, hy);
            if (here < r && here > 1e-6) {
                dxm = hx;
                dym = hy;
                d = here;
            }
            if (d < 1e-6) {
                // Standing on the ball: step back toward the own goal.
                dxm = Pitch.rel(b.team, 0) < Pitch.SIZE / 2.0 ? -1 : 1;
                dym = 0;
                d = 1;
            }
            b.targetX = Pitch.clamp(sim.exclusionX + dxm / d * r * Pitch.SIZE / Pitch.LENGTH_M, 0, Pitch.SIZE);
            b.targetY = Pitch.clamp(sim.exclusionY + dym / d * r * Pitch.SIZE / Pitch.WIDTH_M, 0, Pitch.SIZE);
        }
    }

    /**
     * Open-play spacing (D-080): two outfield teammates whose targets are closer than {@code minTeammateGapMeters}
     * are pushed apart, one fixed-order pass. The carrier and anchored players (the engaging presser, a man-marker)
     * keep their targets; of two free players the later one in squad order moves.
     */
    private static void spaceTeammates(Sim sim) {
        double gap = sim.config.movement().minTeammateGapMeters();
        for (TeamId team : TeamId.values()) {
            List<Body> mates = sim.team(team).stream().filter(b -> !b.keeper()).toList();
            for (int i = 0; i < mates.size(); i++) {
                for (int j = i + 1; j < mates.size(); j++) {
                    Body a = mates.get(i);
                    Body b = mates.get(j);
                    boolean bFixed = b == sim.holder || b.anchored;
                    if ((a == sim.holder || a.anchored) && bFixed) continue;
                    Body mover = bFixed ? a : b;
                    Body other = mover == a ? b : a;
                    pushApart(mover, other, gap);
                }
            }
        }
        // A forward waiting on the line stands on a defender's shoulder, not on him: sideways only, so the
        // offside picture is unchanged.
        TeamId attack = sim.possession;
        if (attack == null) return;
        double shoulder = sim.config.pressing().shoulderGapMeters();
        for (Body a : sim.team(attack)) {
            if (a.keeper() || a == sim.holder) continue;
            for (Body d : sim.team(attack.opponent())) {
                if (!d.keeper()) stepToShoulder(a, d, shoulder);
            }
        }
    }

    /** Moves {@code a}'s target sideways until it is at least {@code gap} metres from {@code d}'s target. */
    private static void stepToShoulder(Body a, Body d, double gap) {
        double dxm = (a.targetX - d.targetX) * Pitch.LENGTH_M / Pitch.SIZE;
        double dym = (a.targetY - d.targetY) * Pitch.WIDTH_M / Pitch.SIZE;
        if (Math.abs(dxm) >= gap || Math.hypot(dxm, dym) >= gap) return;
        double side = Math.abs(dym) > 1e-6 ? Math.signum(dym) : d.targetY <= 5000 ? 1 : -1;
        double lateral = StrictMath.sqrt(gap * gap - dxm * dxm);
        a.targetY = Pitch.clamp(d.targetY + side * lateral * Pitch.SIZE / Pitch.WIDTH_M, MIN, MAX);
    }

    /** Moves {@code mover}'s target radially out to {@code gap} metres from {@code other}'s target if closer. */
    private static void pushApart(Body mover, Body other, double gap) {
        double dxm = (mover.targetX - other.targetX) * Pitch.LENGTH_M / Pitch.SIZE;
        double dym = (mover.targetY - other.targetY) * Pitch.WIDTH_M / Pitch.SIZE;
        double d = Math.hypot(dxm, dym);
        if (d >= gap) return;
        if (d < 1e-6) {
            // Same spot: step from where he stands, or sideways toward the middle of the pitch.
            dxm = (mover.x - other.targetX) * Pitch.LENGTH_M / Pitch.SIZE;
            dym = (mover.y - other.targetY) * Pitch.WIDTH_M / Pitch.SIZE;
            d = Math.hypot(dxm, dym);
            if (d < 1e-6) {
                dxm = 0;
                dym = other.targetY <= 5000 ? 1 : -1;
                d = 1;
            }
        }
        mover.targetX = Pitch.clamp(other.targetX + dxm / d * gap * Pitch.SIZE / Pitch.LENGTH_M, MIN, MAX);
        mover.targetY = Pitch.clamp(other.targetY + dym / d * gap * Pitch.SIZE / Pitch.WIDTH_M, MIN, MAX);
    }

    /** Kickoff shape: formation anchors kept in the own half (kicking side may stand closer to the centre). */
    static double[] kickoffAnchor(Sim sim, Body b, TeamId kicking) {
        FormationSlot s = Formations.slots(sim.orders.get(b.team).formation()).get(b.base.slot());
        double maxX = b.team == kicking ? 4700 : 4100;
        return new double[]{Pitch.rel(b.team, Math.min(s.x(), maxX)), Pitch.rel(b.team, s.y())};
    }

    /**
     * Corner or crossed free kick: attackers walk into the box, centre-backs included (they are the best headers,
     * D-081), and the full-backs or wing-backs stay back, each on the inside of the other's flank (D-092: by the side
     * his slot is on, as slot numbers did for a back four); defenders fill their own box.
     */
    private static void assignSetPiece(Sim sim, TeamId attack) {
        List<FormationSlot> slots = Formations.slots(sim.orders.get(attack).formation());
        double[] boxY = {3800, 6200, 4600, 5400, 5000, 4200, 5800, 3400, 6600};
        int a = 0;
        for (Body b : sim.team(attack)) {
            b.sprinting = false;
            if (b == sim.holder) {
                b.targetX = b.x;
                b.targetY = b.y;
                continue;
            }
            double rx;
            double ry;
            if (b.keeper()) {
                rx = Formations.GOALKEEPER_X + 2000;
                ry = 5000;
            } else if (b.position() == Position.FB || b.position() == Position.WB) {
                rx = 5200;
                ry = slots.get(b.base.slot()).y() < 5000 ? 6000 : 4000;
            } else {
                rx = 9000 + (a % 3) * 200;
                ry = boxY[a % boxY.length];
                a++;
            }
            b.targetX = Pitch.rel(attack, rx);
            b.targetY = Pitch.rel(attack, ry);
        }
        TeamId defending = attack.opponent();
        int d = 0;
        for (Body b : sim.team(defending)) {
            b.sprinting = false;
            double rx = b.keeper() ? 300 : d == 0 ? 1700 : 500 + (d % 3) * 350;
            double ry = b.keeper() ? 5000 : boxY[d % boxY.length];
            if (!b.keeper()) d++;
            b.targetX = Pitch.rel(defending, rx);
            b.targetY = Pitch.rel(defending, ry);
        }
    }

    private static void assignTeam(Sim sim, TeamId team) {
        EngineBalanceConfig.Movement m = sim.config.movement();
        ManagerOrders orders = sim.orders.get(team);
        TeamTactics tactics = orders.tactics();
        List<FormationSlot> slots = Formations.slots(orders.formation());
        boolean inPossession = sim.possession == team;
        double ballRx = Pitch.rel(team, sim.ballX);
        double ballRy = Pitch.rel(team, sim.ballY);
        double line = offsideLine(sim, team.opponent());
        double posture = switch (tactics.defensivePosture()) {
            case LOW -> m.postureShiftLow();
            case MID -> 0;
            case HIGH -> m.postureShiftHigh();
        };
        double forwardFollow = switch (tactics.defensivePosture()) {
            case LOW -> m.forwardFollowLow();
            case MID -> m.forwardFollowMid();
            case HIGH -> m.forwardFollowHigh();
        };
        double width = switch (tactics.defensiveWidth()) {
            case NARROW -> m.widthNarrow();
            case BALANCED -> m.widthBalanced();
            case WIDE -> m.widthWide();
        };
        double runnerOffset = switch (tactics.buildUp()) {
            case SHORT -> m.runnerLineOffsetShort();
            case MIXED -> m.runnerLineOffsetMixed();
            case DIRECT -> m.runnerLineOffsetDirect();
        };
        boolean inRegainWindow = inPossession && sim.inRegainMode(team);
        EngineBalanceConfig.RegainOrders ro = sim.config.regainOrders();
        boolean conditional = ro.conditional() != 0;
        Set<Body> committers = inRegainWindow && tactics.afterRegain() == TeamTactics.AfterRegain.COUNTER
                ? counterCommitters(sim, team, ballRx) : Set.of();
        boolean opponentUnsettled = conditional && inRegainWindow && sim.unsettled(team.opponent());
        Body lateRunner = !inPossession || ballRx < 7400 ? null : nearest(sim.team(team).stream()
                .filter(b -> b != sim.holder && (b.position() == Position.CM || b.position() == Position.AM)).toList(),
                sim.ballX, sim.ballY);
        boolean wideFinalThird = inPossession && ballRx >= 7400 && Math.abs(ballRy - 5000) > 1500;
        double farSign = ballRy < 5000 ? 1 : -1;
        Body farPostRunner = null;
        Body edgeArrival = null;
        if (wideFinalThird) {
            for (Body b : sim.team(team)) {
                if (b == sim.holder || b.position() != Position.W) continue;
                if (farPostRunner == null || farSign * b.relY() > farSign * farPostRunner.relY()) farPostRunner = b;
            }
        }
        if (lateRunner != null) {
            edgeArrival = nearest(sim.team(team).stream().filter(b -> b != sim.holder && b != lateRunner
                    && (b.position() == Position.CM || b.position() == Position.AM)).toList(), sim.ballX, sim.ballY);
        }
        Body targetDefender = orders.targetedOrder() instanceof TargetedOrder.TargetDefender td
                ? sim.body(td.targetOpponentPlayerId()) : null;

        for (Body b : sim.team(team)) {
            b.sprinting = false;
            b.anchored = false;
            b.pressing = false;
            if (b == sim.holder) {
                b.targetX = b.x;
                b.targetY = b.y;
                continue;
            }
            FormationSlot slot = slots.get(b.base.slot());
            double rx;
            double ry;
            if (b.keeper()) {
                rx = Pitch.clamp(Formations.GOALKEEPER_X + 0.08 * (ballRx - 5000), 300, 1600);
                ry = Pitch.clamp(5000 + 0.2 * (ballRy - 5000), 3800, 6200);
            } else {
                if (inPossession) {
                    rx = slot.x() + posture * m.postureInPossession() + m.ballFollowX() * (ballRx - 5000);
                    ry = slot.y();
                    Position pos = b.position();
                    if (pos == Position.ST) {
                        ry = 5000 + (ry - 5000) * (1 - m.strikerCentralPull());
                        Body marker = nearest(sim.team(team.opponent()).stream().filter(o -> !o.keeper()).toList(), b.x, b.y);
                        if (Pitch.meters(marker.x, marker.y, b.x, b.y) <= m.markedDriftMeters()) {
                            double away = Pitch.rel(team, b.y) >= Pitch.rel(team, marker.y) ? 1 : -1;
                            ry += away * m.markedDriftUnits();
                        }
                    } else if (!pos.isDefender()) {
                        ry = applyFocus(m, tactics.attackFocus(), ry);
                    }
                    if ((pos == Position.CM || pos == Position.AM) && ballRx > Pitch.SIZE / 2.0) {
                        rx = Math.max(rx, ballRx - m.supportRunGap());
                    }
                    if (b == lateRunner) {
                        rx = m.lateRunMaxX();
                        ry = 5000 + (ry - 5000) * 0.5;
                    }
                    if (pos == Position.W && ballRx >= 7400) ry = ry + (5000 - ry) * m.wingerInsidePull();
                    if (inRegainWindow) {
                        boolean central = pos == Position.CM || pos == Position.DM;
                        if (tactics.afterRegain() == TeamTactics.AfterRegain.COUNTER) {
                            if (committers.contains(b)) rx += m.counterCommitUnits();
                        } else if (pos.isDefender()) {
                            rx = Math.min(rx, m.restDefenceMaxX());
                        } else if (central && !opponentUnsettled) {
                            rx = Math.min(rx, m.restMidfieldMaxX());
                        }
                    }
                    if (pos.isRunner()) {
                        rx = line + runnerOffset;
                        if (targetDefender != null) ry += 0.5 * (Pitch.rel(team, targetDefender.y) - ry);
                    }
                    if (b == farPostRunner) {
                        rx = Math.max(rx, m.farPostRelX());
                        ry = 5000 + farSign * m.farPostOffsetY();
                    } else if (b == edgeArrival) {
                        rx = m.edgeArrivalRelX();
                        ry = 5000 + (slot.y() - 5000) * 0.3;
                    }
                    rx = Math.min(rx, Math.max(line - 50, ballRx));
                } else {
                    double compact = switch (tactics.defensivePosture()) {
                        case LOW -> m.compactLow();
                        case MID -> m.compactMid();
                        case HIGH -> m.compactHigh();
                    };
                    double outX = slot.x() + (slot.outX() - slot.x()) * sim.config.shape().wingBackDrop();
                    double lineX = Formations.DEFENSIVE_LINE_X + (outX - Formations.DEFENSIVE_LINE_X) * compact;
                    double follow = m.ballFollowOutOfPossession() * (ballRx - 5000);
                    if (follow > 0) follow *= forwardFollow;
                    double holdLine = Math.min(m.holdLineDepth(), ballRx - m.holdLineBallGap());
                    rx = Math.max(lineX + m.blockShiftOutOfPossession() + posture + follow,
                            Math.max(m.minDefensiveDepth(), holdLine));
                    if (b.position() == Position.ST) rx = Math.max(rx, m.outletMinX());
                    double squeeze = 1 - m.ownThirdSqueeze() * Pitch.clamp((3000 - ballRx) / 3000, 0, 1);
                    ry = 5000 + (slot.y() - 5000) * width * squeeze + m.ballSideShiftY() * (ballRy - 5000);
                }
            }
            b.targetX = Pitch.rel(team, Pitch.clamp(rx, MIN, MAX));
            b.targetY = Pitch.rel(team, Pitch.clamp(ry, MIN, MAX));
        }
        if (!inPossession) {
            assignDefensiveDuties(sim, team, tactics, orders.targetedOrder(), ballRx);
            recoveryRuns(sim, team, ballRx);
        }
    }

    /**
     * COUNTER's full-backs, wing-backs and central midfielders who push forward in the regain window. With D-088 the most advanced
     * go first, and no one who would leave fewer than {@code restDefenceMin} teammates goal-side of the ball.
     */
    private static Set<Body> counterCommitters(Sim sim, TeamId team, double ballRx) {
        List<Body> candidates = sim.team(team).stream().filter(b -> b != sim.holder && (b.position() == Position.FB
                || b.position() == Position.WB || b.position() == Position.CM || b.position() == Position.DM)).toList();
        if (sim.config.regainOrders().conditional() == 0) return new HashSet<>(candidates);
        int rest = sim.goalSideCount(team, ballRx, sim.holder);
        Set<Body> chosen = new HashSet<>();
        for (Body b : candidates.stream().sorted(Comparator.comparingDouble((Body c) -> -c.relX())).toList()) {
            boolean goalSide = b.relX() < ballRx;
            if (goalSide && rest - 1 < sim.config.regainOrders().restDefenceMin()) continue;
            if (goalSide) rest--;
            chosen.add(b);
        }
        return chosen;
    }

    /**
     * D-086: after losing the ball, players with ground to make up sprint back when the situation is urgent enough for
     * their role; the others jog (movementEfficiency). Pressers and markers already sprint.
     */
    private static void recoveryRuns(Sim sim, TeamId team, double ballRx) {
        EngineBalanceConfig.Recovery r = sim.config.recovery();
        if (r.windowSeconds() <= 0 || sim.secondsSinceRegain(team.opponent()) > r.windowSeconds()) return;
        double depth = 1 - ballRx / Pitch.SIZE;
        double shortOfCover = Pitch.clamp((r.cover() - sim.goalSideCount(team, ballRx, null)) / r.cover(), 0, 1);
        double situation = 0.5 * depth + 0.5 * shortOfCover;
        for (Body b : sim.team(team)) {
            if (b.keeper() || b.sprinting || b.energy / 10000.0 < r.minEnergy()) continue;
            double back = (b.relX() - Pitch.rel(team, b.targetX)) * Pitch.LENGTH_M / Pitch.SIZE;
            if (back < r.minMeters()) continue;
            double role = switch (b.position()) {
                case CB, FB, WB -> r.roleDefender();
                case DM -> r.roleHolding();
                case CM -> r.roleMidfield();
                default -> r.roleAttacker();
            };
            double urgency = role * (0.5 + b.defending() / 200.0) * b.fitness() * situation;
            if (urgency >= r.threshold()) b.sprinting = true;
        }
    }

    private static double applyFocus(EngineBalanceConfig.Movement m, TeamTactics.AttackFocus focus, double ry) {
        return switch (focus) {
            case LEFT -> ry - m.focusShiftY();
            case RIGHT -> ry + m.focusShiftY();
            case CENTER -> 5000 + (ry - 5000) * m.centerFocusSqueeze();
            case BALANCED -> ry;
        };
    }

    /** Marking assignment and ball pressure: who closes down depends on posture and where the ball is. */
    private static void assignDefensiveDuties(Sim sim, TeamId team, TeamTactics tactics, TargetedOrder targeted,
                                              double ballRx) {
        EngineBalanceConfig.Pressing p = sim.config.pressing();
        boolean ownHalf = ballRx < 5000;
        boolean ownThird = ballRx < p.ownThirdDepth();
        int pressers = switch (tactics.defensivePosture()) {
            case LOW -> ownHalf ? p.lowOwnHalf() : p.lowOppHalf();
            case MID -> ownHalf ? p.midOwnHalf() : p.midOppHalf();
            case HIGH -> ownHalf ? p.highOwnHalf() : p.highOppHalf();
        };
        if (ownThird) pressers = Math.max(pressers, p.ownThirdPressers());
        List<Body> outfield = new ArrayList<>(sim.team(team).stream().filter(b -> !b.keeper()).toList());
        double markGap = Pitch.unitsX(p.markGapMeters());
        Body marked = null;
        if (targeted instanceof TargetedOrder.MarkPlayer mark) {
            // One fixed defender follows his man only in the own half and within a leash of his zone (D-077), so the
            // order cannot drag a centre-back across the pitch and break the line.
            Body target = sim.body(mark.targetOpponentPlayerId());
            Body marker = sim.markerFor(team, target);
            boolean inOwnHalf = Pitch.rel(team, target.x) < Pitch.SIZE / 2.0;
            boolean onLeash = Pitch.meters(target.x, target.y, marker.targetX, marker.targetY) <= p.markLeashMeters();
            if (target != sim.holder && inOwnHalf && onLeash) {
                outfield.remove(marker);
                goalSideOf(team, marker, target, markGap);
                marker.anchored = true;
                // He never drops behind the rest of his back line: following a striker into an offside position
                // would hold everyone onside and pull the line deep.
                double line = Double.MAX_VALUE;
                for (Body d : outfield) {
                    if (d.position().isDefender()) line = Math.min(line, Pitch.rel(team, d.targetX));
                }
                if (line != Double.MAX_VALUE && Pitch.rel(team, marker.targetX) < line) marker.targetX = Pitch.rel(team, line);
                marked = target;
            }
        }
        // Press roles (D-080): engage, double up (own third) or block a pass, cover behind; never one spot.
        List<Body> receivers = sim.team(team.opponent()).stream()
                .filter(a -> !a.keeper() && a != sim.holder
                        && Pitch.meters(a.x, a.y, sim.ballX, sim.ballY) <= sim.config.passing().maxMeters())
                .sorted(Comparator.comparingDouble(a -> Pitch.rel(team, a.x)))
                .toList();
        for (int i = 0; i < pressers && !outfield.isEmpty(); i++) {
            Body presser = nearest(outfield, sim.ballX, sim.ballY);
            outfield.remove(presser);
            int lane = i == 1 ? 0 : i - 2;
            double[] spot;
            if (i == 0) spot = towardOwnGoal(sim, team, p.standOffMeters());
            else if (i == 1 && ownThird) spot = insideOfBall(sim, team, presser, p.doubleMeters());
            else if (i == 2 || lane >= receivers.size()) spot = towardOwnGoal(sim, team, p.coverDepthMeters());
            else {
                Body r = receivers.get(lane);
                spot = new double[]{sim.ballX + (r.x - sim.ballX) * p.laneBlockShare(),
                        sim.ballY + (r.y - sim.ballY) * p.laneBlockShare()};
            }
            presser.targetX = Pitch.clamp(spot[0], MIN, MAX);
            presser.targetY = Pitch.clamp(spot[1], MIN, MAX);
            presser.sprinting = true;
            presser.anchored = i == 0;
            presser.pressing = true;
        }
        // Engage receivers: in the own third free outfielders mark goal-side; elsewhere they lean toward the nearest
        // attacker in their zone, so a denser block covers more receivers.
        double radius = ownThird ? p.ownThirdMarkingMeters() : p.zonalMarkMeters();
        double pull = ownThird ? 1.0 : p.zonalMarkPull();
        Body markedMan = marked;
        List<Body> attackers = new ArrayList<>(sim.team(team.opponent()).stream()
                .filter(a -> !a.keeper() && a != sim.holder && a != markedMan).toList());
        for (Body d : outfield) {
            // Outside the own third the back line holds its line: only attackers in front of a zone are engaged.
            Body a = nearest(attackers.stream().filter(x -> ownThird
                    || Pitch.rel(team, x.x) > Pitch.rel(team, d.targetX) + 200).toList(), d.targetX, d.targetY);
            if (a == null || Pitch.meters(a.x, a.y, d.targetX, d.targetY) > radius) {
                if (!ownThird && d.position() == Position.CB) trackAlongLine(team, d, attackers, p);
                continue;
            }
            attackers.remove(a);
            double zoneX = d.targetX;
            double zoneY = d.targetY;
            goalSideOf(team, d, a, markGap);
            d.targetX = zoneX + (d.targetX - zoneX) * pull;
            d.targetY = zoneY + (d.targetY - zoneY) * pull;
            d.sprinting = ownThird;
        }
    }

    /**
     * A centre-back stays on his line but slides sideways toward a level attacker nearby (D-066), stopping
     * {@code shoulderGapMeters} inside his shoulder, toward the goal centre, instead of standing on him (D-080).
     */
    private static void trackAlongLine(TeamId team, Body d, List<Body> attackers, EngineBalanceConfig.Pressing p) {
        double lineRelX = Pitch.rel(team, d.targetX);
        Body level = nearest(attackers.stream().filter(x -> Math.abs(Pitch.rel(team, x.x) - lineRelX) <= 800).toList(),
                d.targetX, d.targetY);
        if (level == null || Pitch.meters(level.x, level.y, d.targetX, d.targetY) > p.lineTrackMeters()) return;
        attackers.remove(level);
        double inside = level.y < 5000 ? 1 : -1;
        d.targetY = Pitch.clamp(level.y + inside * p.shoulderGapMeters() * Pitch.SIZE / Pitch.WIDTH_M, MIN, MAX);
    }

    /**
     * The point {@code meters} from the ball at right angles to its line to {@code team}'s own goal centre, on the
     * side of the middle of the pitch (or the presser's side when the ball is central): closing the inside cut.
     */
    private static double[] insideOfBall(Sim sim, TeamId team, Body presser, double meters) {
        double dxm = (Pitch.rel(team, 0) - sim.ballX) * Pitch.LENGTH_M / Pitch.SIZE;
        double dym = (5000 - sim.ballY) * Pitch.WIDTH_M / Pitch.SIZE;
        double d = Math.hypot(dxm, dym);
        if (d < 1e-6) return new double[]{sim.ballX, sim.ballY};
        double px = -dym / d;
        double py = dxm / d;
        double side = Math.abs(sim.ballY - 5000) > 1e-6 ? (5000 - sim.ballY) * py : (presser.y - sim.ballY) * py
                + (presser.x - sim.ballX) * px;
        if (side < 0) {
            px = -px;
            py = -py;
        }
        return new double[]{sim.ballX + px * meters * Pitch.SIZE / Pitch.LENGTH_M,
                sim.ballY + py * meters * Pitch.SIZE / Pitch.WIDTH_M};
    }

    /** The point {@code meters} from the ball on the line to {@code team}'s own goal centre (absolute frame). */
    private static double[] towardOwnGoal(Sim sim, TeamId team, double meters) {
        double goalX = Pitch.rel(team, 0);
        double dxm = (goalX - sim.ballX) * Pitch.LENGTH_M / Pitch.SIZE;
        double dym = (5000 - sim.ballY) * Pitch.WIDTH_M / Pitch.SIZE;
        double d = Math.hypot(dxm, dym);
        double f = d < 1e-6 ? 0 : Math.min(meters, d) / d;
        return new double[]{sim.ballX + (goalX - sim.ballX) * f, sim.ballY + (5000 - sim.ballY) * f};
    }

    private static void goalSideOf(TeamId team, Body defender, Body attacker, double gapUnits) {
        defender.targetX = Pitch.clamp(Pitch.rel(team, Pitch.rel(team, attacker.x) - gapUnits), MIN, MAX);
        defender.targetY = attacker.y;
        defender.sprinting = true;
    }

    static Body nearest(List<Body> bodies, double x, double y) {
        Body best = null;
        double bestD = Double.MAX_VALUE;
        for (Body b : bodies) {
            double d = Pitch.meters(b.x, b.y, x, y);
            if (d < bestD) {
                bestD = d;
                best = b;
            }
        }
        return best;
    }

    /**
     * Nobody stands on the ball carrier (D-077): right after an action resolves, an opponent closer than
     * {@code minCarrierGapMeters} (typically the tackler who just lost the ball, or a defender the carrier ran onto)
     * steps out to that distance, at most one metre. Pressers' targets already stand off by {@code standOffMeters}.
     */
    static void standOffCarrier(Sim sim) {
        Body h = sim.holder;
        if (h == null) return;
        for (Body b : sim.team(h.team.opponent())) keepOff(b, h, sim.config.movement().minCarrierGapMeters());
    }

    /**
     * After a completed pass or carry, pressers now more than {@code bypassMeters} on the wrong side of the ball (further
     * from their own goal) have been played past: they react late on their next move (D-083).
     */
    static void markBypassed(Sim sim) {
        if (sim.holder == null) return;
        double gap = Pitch.unitsX(sim.config.pressing().bypassMeters());
        for (Body b : sim.team(sim.holder.team.opponent())) {
            if (b.pressing && Pitch.rel(b.team, b.x) > Pitch.rel(b.team, sim.ballX) + gap) b.bypassed = true;
        }
    }

    /** Moves {@code b} radially out to {@code gap} metres from the carrier if he is closer (moves at most that far). */
    private static void keepOff(Body b, Body carrier, double gap) {
        double ax = (b.x - carrier.x) * Pitch.LENGTH_M / Pitch.SIZE;
        double ay = (b.y - carrier.y) * Pitch.WIDTH_M / Pitch.SIZE;
        double d = Math.hypot(ax, ay);
        if (d >= gap) return;
        if (d < 1e-6) {
            ax = Pitch.rel(b.team, 0) < Pitch.SIZE / 2.0 ? -1 : 1;
            ay = 0;
            d = 1;
        }
        b.x = Pitch.clamp(carrier.x + ax / d * gap * Pitch.SIZE / Pitch.LENGTH_M, 0, Pitch.SIZE);
        b.y = Pitch.clamp(carrier.y + ay / d * gap * Pitch.SIZE / Pitch.WIDTH_M, 0, Pitch.SIZE);
    }

    /**
     * Moves every non-holder toward its target, limited by speed × time, and drains everyone's energy.
     *
     * @param justLostBall side that lost possession during this step, which reacts late; null if none
     */
    static void move(Sim sim, double seconds, TeamId justLostBall) {
        EngineBalanceConfig.Movement m = sim.config.movement();
        for (Body b : sim.bodies) {
            double meters = 0;
            boolean mayMove = sim.restartTaker != null && sim.onlyTakerMoves ? b == sim.restartTaker
                    : b != sim.holder || b == sim.restartTaker;
            if (mayMove) {
                double distance = Pitch.meters(b.x, b.y, b.targetX, b.targetY);
                // Only players caught ahead of the ball react late; those already goal-side recover at once (D-058).
                boolean caughtAhead = b.team == justLostBall && Pitch.rel(b.team, b.x) > Pitch.rel(b.team, sim.ballX);
                // A presser the ball has just gone past is turned the wrong way and reacts as late (D-083).
                double moving = caughtAhead || b.bypassed ? Math.max(0, seconds - m.transitionDelaySeconds()) : seconds;
                b.bypassed = false;
                double reach = b.topSpeed() * moving * (b.sprinting ? 1.0 : m.movementEfficiency());
                double f = distance <= reach || distance == 0 ? 1 : reach / distance;
                b.x += (b.targetX - b.x) * f;
                b.y += (b.targetY - b.y) * f;
                meters = f * distance;
                if (sim.exclusionTeam == null && sim.restartTaker == null && sim.holder != null && b.team != sim.holder.team) {
                    keepOff(b, sim.holder, m.minCarrierGapMeters());
                }
                b.motionDelay = seconds - moving;
                b.motionSpeed = b.topSpeed() * (b.sprinting ? 1.0 : m.movementEfficiency());
            } else {
                b.motionDelay = 0;
                b.motionSpeed = 0;
            }
            Stamina.drain(sim.config.stamina(), b, seconds, meters);
        }
    }
}
