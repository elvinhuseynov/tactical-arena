package com.tacticalarena.engine.config;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Every adjustable gameplay coefficient. Values are UNVALIDATED prototype guesses; change them only by
 * bumping {@link #version()}. Coefficients act on context (distance, pressure, skill, fatigue), never on
 * tactic labels directly (D-006).
 */
public record EngineBalanceConfig(
        String version,
        Movement movement,
        Pressing pressing,
        Choice choice,
        Passing passing,
        Carrying carrying,
        Shooting shooting,
        Stamina stamina,
        Offside offside,
        Timing timing,
        KeeperProxies keeperProxies,
        Outlets outlets,
        SetPieces setPieces,
        Restarts restarts,
        Crossing crossing,
        Transitions transitions,
        Recovery recovery,
        Exposure exposure,
        RegainOrders regainOrders,
        Substitutions substitutions,
        Shape shape) {

    /**
     * Formation shape (D-092). {@code wingBackDrop}: how far a wing-back moves from his anchor with the ball toward his
     * anchor without it (1 = all the way, so a back three becomes a back five; 0 = he keeps his in-possession depth).
     */
    public record Shape(double wingBackDrop) {
    }

    /**
     * Substitution rules (D-094): at most {@code max} per side and match, made at no more than {@code windows} round
     * breaks; half-time does not count as a window. A substitute takes the slot of the player he replaces with a full
     * tank and his own ratings.
     */
    public record Substitutions(int max, int windows) {
    }

    /**
     * @param postureShift      team-frame x shift of the outfield block for LOW / HIGH posture (MID = 0)
     * @param ballFollowX       how far the block slides longitudinally toward the ball (0..1)
     * @param ballSideShiftY    how far the block slides laterally toward the ball side (0..1)
     * @param widthNarrow       out-of-possession lateral spread multiplier for NARROW / BALANCED / WIDE
     * @param focusShiftY       lateral pull of off-ball attackers toward the attacking-focus side
     * @param centerFocusSqueeze lateral spread multiplier of attackers under CENTER focus
     * @param runnerLineOffset  runners' target relative to the opponent line for SHORT / MIXED / DIRECT
     * @param speedBaseMps      running speed floor, plus {@code speedPaceMps × pace/100}
     * @param movementEfficiency fraction of top speed sustained while repositioning
     * @param strikerCentralPull how far strikers converge on the centre when their team has the ball (role tendency)
     * @param postureInPossession share of the posture shift kept while in possession (posture is a defensive setting)
     * @param blockShiftOutOfPossession base forward shift of the defending block before posture (MID line ≈ 28 m)
     * @param ballFollowOutOfPossession how strongly the defending block slides with the ball (replaces ballFollowX)
     * @param minDefensiveDepth  out of possession, outfield players never target closer than this to their own goal
     * @param supportRunGap      in the attacking half, CM/AM support runs arrive this far behind the ball
     * @param wingerInsidePull   with the ball in the final third, how far wingers move toward the box (role tendency)
     * @param ownThirdSqueeze    extra lateral compression of the defending block as the ball nears its own goal
     * @param compactLow         out of possession, the gap from the defensive line to each line ahead of it is
     *                           scaled by this (LOW / MID / HIGH): deeper blocks are also more compact
     * @param transitionDelaySeconds reaction time of the side that has just lost the ball before it re-organises
     * @param counterCommitUnits in the regain window, COUNTER pushes full-backs and central midfielders this far forward
     * @param restDefenceMaxX    in the regain window, SECURE keeps defenders at most this far up (rest defence)...
     * @param restMidfieldMaxX   ...and central/holding midfielders at most this far up
     * @param outletMinX         out of possession, strikers never drop deeper than this (the team's outlet)
     * @param lateRunMaxX        with the ball in the final third, the nearest CM/AM runs into the box up to this depth
     * @param forwardFollowLow   share of the ball-follow applied when the ball is in the opponent's half, by posture
     *                           (LOW / MID / HIGH): only pressing teams push the whole block up
     * @param holdLineDepth      out of possession, outfielders hold at least this far from goal (≈ penalty spot) ...
     * @param holdLineBallGap    ... unless the ball is within this distance of that depth, then they drop with it
     * @param collectSeconds     how far (in seconds of top speed) a player may move to win or collect a loose ball
     *                           within an action; beyond that the ball travels to meet him (D-064)
     * @param farPostRelX        with the ball wide in the final third, the far-side winger attacks the far post at this
     *                           depth and {@code farPostOffsetY} from the centre (D-065)
     * @param edgeArrivalRelX    ... and the second-nearest CM/AM arrives centrally at this depth (edge of the box)
     * @param markedDriftMeters  a striker with an opponent this close drifts {@code markedDriftUnits} sideways, away
     *                           from him, dragging the marker and opening the centre for runners (D-070). The drift
     *                           is 0 since balance-0.6.3: it reacted instantly, so no marker could ever stay with
     *                           him and man-marking did nothing (D-081)
     * @param minCarrierGapMeters right after an action, an opponent closer than this to the ball carrier steps out to
     *                           it (D-077)
     * @param minTeammateGapMeters in open play, two outfield teammates' targets closer than this are pushed apart; the
     *                           carrier, the engaging presser and a man-marker keep theirs (D-080)
     */
    public record Movement(int postureShiftLow, int postureShiftHigh, double ballFollowX, double ballSideShiftY,
                           double widthNarrow, double widthBalanced, double widthWide, int focusShiftY,
                           double centerFocusSqueeze, int runnerLineOffsetShort, int runnerLineOffsetMixed,
                           int runnerLineOffsetDirect, double speedBaseMps, double speedPaceMps,
                           double movementEfficiency, double strikerCentralPull, double postureInPossession,
                           int blockShiftOutOfPossession, double ballFollowOutOfPossession, int minDefensiveDepth,
                           int supportRunGap, double wingerInsidePull, double ownThirdSqueeze,
                           double compactLow, double compactMid, double compactHigh, double transitionDelaySeconds,
                           int counterCommitUnits, int restDefenceMaxX, int restMidfieldMaxX, int outletMinX,
                           int lateRunMaxX, double forwardFollowLow, double forwardFollowMid, double forwardFollowHigh,
                           int holdLineDepth, int holdLineBallGap, double collectSeconds, int farPostRelX,
                           int farPostOffsetY, int edgeArrivalRelX, double markedDriftMeters, int markedDriftUnits,
                           double minCarrierGapMeters, double minTeammateGapMeters) {
    }

    /**
     * Number of players who close down the ball, by posture, depending on which half the ball is in. With the ball
     * inside {@code ownThirdDepth} of their own goal at least {@code ownThirdPressers} engage it, and other
     * outfielders mark goal-side of any attacker within {@code ownThirdMarkingMeters}. Elsewhere, free defenders shift
     * {@code zonalMarkPull} of the way toward goal-side of the nearest attacker within {@code zonalMarkMeters}; free
     * centre-backs track a level attacker within {@code lineTrackMeters} sideways while holding their line, standing
     * {@code shoulderGapMeters} inside his shoulder (toward the goal centre) rather than on him (D-066, D-080).
     * Pressers have roles (D-080): the nearest engages {@code standOffMeters} from the ball on its line to his own goal
     * centre. A defender within {@code engagedMeters} of a player presses him fully; beyond that his pressure falls
     * linearly to zero at {@code radiusMeters} (D-080). A presser the ball has gone past by more than
     * {@code bypassMeters} reacts {@code Movement.transitionDelaySeconds} late, as if his side had lost the ball (D-083).
     * In the own third the second doubles up {@code doubleMeters} from the ball across that line on the inside
     * (toward the middle of the pitch); elsewhere he blocks the pass to the carrier's most advanced teammate,
     * {@code laneBlockShare} of the way from the ball. The third covers {@code coverDepthMeters} from the ball on the
     * line to goal; any further presser blocks the next most advanced receiver. Markers stand {@code markGapMeters}
     * goal-side of their man. A man-marking order is carried out by one fixed defender, and only
     * while his man is in the defending half within {@code markLeashMeters} of that defender's zone; otherwise he
     * holds his zone and the line stays intact (D-077).
     */
    public record Pressing(int lowOwnHalf, int lowOppHalf, int midOwnHalf, int midOppHalf, int highOwnHalf,
                           int highOppHalf, double radiusMeters, int ownThirdDepth, int ownThirdPressers,
                           double ownThirdMarkingMeters, double zonalMarkMeters, double zonalMarkPull,
                           double lineTrackMeters, double shoulderGapMeters, double standOffMeters,
                           double markGapMeters, double markLeashMeters, double doubleMeters,
                           double coverDepthMeters, double laneBlockShare, double engagedMeters,
                           double bypassMeters) {
    }

    /**
     * Softmax utility weights for choosing an intention. They shape what a player <em>tries</em>; success is
     * resolved separately. {@code lossCost} × (1 − success) × closeness of the likely loss point to the player's own
     * goal (within {@code lossCostDepth}) makes risky play near the own goal unattractive.
     */
    public record Choice(double temperature, double progressPer10m, double safety, double danger,
                         double lengthPenaltyPer10m, double preferredLengthShortM, double preferredLengthMixedM,
                         double preferredLengthDirectM, double focusLane, double regainWindowSeconds,
                         double counterProgressBoost, double secureSafetyBoost, double shotBias, double shotWeight,
                         double targetDefender, double clearanceBias, double lossCost, int lossCostDepth) {
    }

    /**
     * Pass completion: logistic over skill, pressure, length, lane blocking, receiver control and pressure.
     * Loose and contested balls go to whoever arrives first, softened by {@code contestPerSecond}.
     * Through balls are only an option when at least {@code throughMinSpace} units lie behind the line. Receiver
     * pressure counts only above {@code receiverPressureFree} (about one tight marker), so density, not a single
     * marker, makes entries fail (D-066). A LONG or SWITCH pass whose receiver has a defender within
     * {@code aerialRadiusMeters} is an aerial duel: logistic({@code aerialBias} + SetPieces.duelSkill × (receiver
     * heading − defender heading) / 20, D-081); a lost duel leaves a contested second ball (D-069).
     */
    public record Passing(double maxMeters, double bias, double skill, double pressure, double lengthPer10m,
                          double laneBlocked, double laneOpenMeters, double receiverControl,
                          double receiverPressure, double longMinMeters, int progressiveMinDx, int switchMinDy,
                          double throughDepthShare, int throughDepthMax, double throughRace,
                          double interceptReachMeters, double contestPerSecond, int throughMinSpace,
                          double receiverPressureFree, double aerialRadiusMeters, double aerialBias) {
    }

    public record Carrying(int advanceUnits, int retainUnits, double bias, double control, double paceEdge,
                           double pressure) {
    }

    /**
     * Chance quality = logistic over distance, lateral angle, pressure, defenders blocking the shooting lane
     * (outfielders within {@code blockRadiusMeters} of the shooter–goal line), finishing and goalkeeper.
     */
    public record Shooting(double maxMeters, int minRelX, double bias, double distancePerM,
                           double lateralPer10m, double pressure, double finishing, double keeper,
                           double onTargetShare, double holdBias, double holdHandling, double blockRadiusMeters,
                           double blockerPenalty) {
    }

    /**
     * Energy units out of 10000. Fatigue only reduces physical execution below {@code fatigueOnset}.
     * Metres covered while sprinting (pressing, marking) cost {@code sprintFactor} times as much.
     */
    public record Stamina(double drainPerSecond, double drainPerMeter, double sprintFactor, double staminaScaleBase,
                          double staminaScaleSlope, double keeperDrainFactor, double fatigueOnset,
                          double fatigueMaxPenalty, int tiringThreshold) {
    }

    /**
     * Coarse offside approximation (D-028): line = second-last defender; runs carry timing jitter. Runners up to
     * {@code runCheckUnits} beyond the line can still be played in behind (they check their run).
     */
    public record Offside(int toleranceUnits, int runTimingJitterUnits, int runCheckUnits) {
    }

    /** Simulated seconds consumed by each action or restart. */
    public record Timing(int shortPass, int progressivePass, int longPass, int switchPass, int throughBall,
                         int clearance, int carryAdvance, int carryRetain, int shot, int goalRestart,
                         int goalKick, int keeperHold, int offsideRestart, int throwIn) {
    }

    /**
     * Ways out of pressure (D-052): long clearances aim at a forward within {@code outletMaxMeters}, chosen by depth plus
     * {@code spaceValuePerMeter} units per metre of space from his nearest opponent (up to 10 m, D-067),
     * whose duel adds {@code duelSkill} × (ball control − marker's defending)/20; clearing into touch succeeds with
     * logistic({@code touchBias} − {@code touchPressure} × pressure) and gives the opponent a throw-in.
     */
    public record Outlets(double outletMaxMeters, double duelSkill, double touchBias, double touchPressure,
                          double touchUtility, double spaceValuePerMeter) {
    }

    /** Goalkeepers have no outfield ratings; these stand in when a keeper must run, shoot or pace. */
    public record KeeperProxies(int pace, int finishing, int stamina) {
    }

    /**
     * Set pieces (D-059). Corners come from deflected misses and parried saves; a delivery is an aerial duel between
     * the attacking side's best header in the box and the defending side's best header in the box (heading, D-081),
     * logistic({@code deliveryBias} + {@code duelSkill} × heading gap / 20); a won duel is a header (chance quality from
     * the header's heading rating − {@code headerPenalty} logit,
     * assuming {@code boxPressure} and {@code boxBlockers}). A share of tackles are fouls: free kick, or a penalty
     * inside the area (defenders foul {@code boxFoulFactor} as often there). Central free kicks within range may be shot
     * over a wall ({@code wallPenalty} logit). Duellists move at most {@code Movement.collectSeconds} toward the ball;
     * each metre the attacker arrives later than the defender costs {@code arrivalGapPerMeter} logit.
     */
    public record SetPieces(double cornerFromBlockedMiss, double cornerFromParry, int cornerSeconds,
                            double deliveryBias, double duelSkill, double headerPenalty, double boxPressure,
                            int boxBlockers, double foulShare, int freeKickSeconds, int freeKickMinRelX,
                            int freeKickMaxLateral, double directFreeKickShare, double wallPenalty,
                            double penaltyBias, int penaltySeconds, double boxFoulFactor, double arrivalGapPerMeter) {
    }

    /**
     * Laws of the game at restarts (D-077): opponents keep {@code freeKickDistanceMeters} from the ball at free kicks
     * and corners and {@code throwInDistanceMeters} at throw-ins; at a goal kick they wait outside the penalty area
     * (plus {@code penaltyAreaMarginUnits}) until it is taken. The referee waits up to {@code maxWaitSeconds} beyond the
     * set-up time for players still walking out of the zone.
     */
    public record Restarts(double freeKickDistanceMeters, double throwInDistanceMeters, int penaltyAreaMarginUnits,
                           int maxWaitSeconds) {
    }

    /**
     * Open-play crosses and cut-backs (D-082). A holder wide of the penalty area at {@code minRelX} or deeper may cross
     * to the near post, the penalty spot or the far post, attacked by the onside teammate who gets there first.
     * Delivery accuracy is logistic({@code accuracyBias} + {@code skill} × passing skill − {@code pressure} × his
     * pressure − {@code lengthPer10m} per 10 m); the target then duels the defender who gets there first in the air
     * (logistic({@code duelBias} + SetPieces.duelSkill × heading gap / 20 − SetPieces.arrivalGapPerMeter × how much later
     * he arrives)). A won duel is a header (chance quality from heading, at least the set-piece box pressure and blockers,
     * − SetPieces.headerPenalty). An inaccurate cross goes to the defence; a lost duel leaves a second ball at the edge of
     * the box that neither duellist can reach. {@code choiceBias} is the cross's utility offset. A holder at
     * {@code cutBackMinRelX} or deeper, wide of the centre, may cut the ball back along the ground to a teammate
     * arriving behind him near the box, who shoots first time; only defenders level or in front of him press him.
     * {@code lookahead} (D-097): a pass is valued by the larger of the shot quality at the receiver's spot and
     * {@code lookahead} × the best delivery he would have from there (a cross: accuracy × aerial duel × header quality;
     * a cut-back: pass success × the arriving teammate's shot quality), so a wide reception near the box is worth what it
     * sets up, not only its metres. It changes what players try, never whether it succeeds; 0 switches it off.
     */
    public record Crossing(int minRelX, double accuracyBias, double skill, double pressure, double lengthPer10m,
                           double duelBias, double choiceBias, int cutBackMinRelX, double lookahead) {
    }

    /**
     * Local numerical superiority (D-085). Pressure from an opponent counts in full when he is goal-side of the spot and
     * × {@code chaseWeight} when the play has already gone past him, linear across ±{@code sideMeters}; a chaser's share
     * is also scaled by his pace × fitness over the attacker's, within {@code chasePaceMin}–{@code chasePaceMax}.
     * Around a receiver, a through-ball target or a carrier's destination, outfielders within {@code localRadiusMeters}
     * are counted: attackers (the player on the ball, plus teammates he has an open lane to, openness ≥
     * {@code supportLaneOpen}) weighted by fitness × (0.5 + ball control / 200), against defenders weighted by fitness
     * × (0.5 + defending / 200) × the same goal-side share. {@code perPlayer} × the difference, capped at ±{@code cap},
     * is added to that action's success logit, so equal numbers change nothing. In its first {@code secureEscapeSeconds}
     * after winning the ball, a SECURE side adds {@code secureEscape} × (pressure on the ball − pressure where the
     * action takes it) to an action's utility, so it first plays out of pressure, then keeps the ball. Success still
     * comes from the models. {@code chaseWeight} 1, {@code perPlayer} 0 and {@code secureEscape} 0 switch it all off.
     */
    public record Transitions(double chaseWeight, double sideMeters, double chasePaceMin, double chasePaceMax,
                              double localRadiusMeters, double supportLaneOpen, double perPlayer, double cap,
                              double secureEscape, double secureEscapeSeconds) {
    }

    /**
     * Recovery runs after losing the ball (D-086). For {@code windowSeconds} after his side loses the ball, an outfielder
     * who must run at least {@code minMeters} back toward his defensive position sprints when his urgency reaches
     * {@code threshold}: role weight ({@code roleDefender} CB/FB, {@code roleHolding} DM, {@code roleMidfield} CM,
     * {@code roleAttacker} AM/W/ST) × discipline (0.5 + defending / 200) × fitness × the mean of how deep the ball is
     * (1 − its distance from his goal / pitch length) and how short his side is of {@code cover} outfielders goal-side of
     * the ball. Below {@code minEnergy} (share of a full tank) he jogs. Sprinting costs stamina as pressing does. The
     * reaction delay after a loss is unchanged, so a failed attack stays exposed for a moment. {@code windowSeconds} 0
     * switches it off.
     */
    public record Recovery(double windowSeconds, double threshold, double cover, double minMeters, double minEnergy,
                           double roleDefender, double roleHolding, double roleMidfield, double roleAttacker) {
    }

    /**
     * What a loss leaves behind and what a gain opens up (D-087). Exposure at a likely loss point is how short the
     * decision-maker's side is of {@code coverNeeded} outfielders goal-side of it; the loss cost's danger becomes
     * 1 − (1 − depth)(1 − {@code lossWeight} × exposure), so exposure adds nothing where depth already says the loss is
     * as dangerous as it gets. A forward action ending short of {@code opportunityMaxRelX} (where chance quality takes
     * over) gains {@code opportunity} × forwardness (metres gained / 10, at most 1) × the mean of the local numbers edge
     * there (as D-085, positive part, ÷ cap) and how short the opponent is of {@code coverNeeded} goal-side of it. Success
     * probabilities are untouched. {@code lossWeight} 0 and {@code opportunity} 0 switch it off.
     */
    public record Exposure(double coverNeeded, double lossWeight, double opportunity, int opportunityMaxRelX) {
    }

    /**
     * After-regain orders as conditional preferences (D-088). With {@code conditional} 1: COUNTER's fast-attack mode lasts
     * while the regain window is open and the opponent is unsettled (fewer than {@code settledCover} outfielders goal-side
     * of the ball); its full-backs and central midfielders push forward only while at least {@code restDefenceMin}
     * teammates stay goal-side of the ball. SECURE keeps its window, but an option whose opportunity (D-087 signal) reaches
     * {@code secureOpportunity} is valued without the safety boost, and its central midfielders are not held back while
     * the opponent is unsettled. SECURE's pressure escape (Transitions.secureEscape) rewards only options whose success
     * is within {@code escapeMargin} of the safest option. {@code conditional} 0 keeps the D-085 behaviour.
     */
    public record RegainOrders(double conditional, double settledCover, int restDefenceMin, double secureOpportunity,
                               double escapeMargin) {
    }

    /**
     * Balance-0.8.0 (D-096, candidate "P3 alone"): the D-088 regain orders and SECURE's bounded escape are on; the D-085
     * overload ({@code chaseWeight} 1, {@code perPlayer} 0), D-086 recovery runs ({@code windowSeconds} 0) and D-087
     * exposure ({@code lossWeight} 0, {@code opportunity} 0) are off. Their code stays and tests switch them on.
     * Balance-0.8.1 (D-097) adds the delivery lookahead ({@code crossing.lookahead} 0.5).
     */
    public static EngineBalanceConfig defaults() {
        return new EngineBalanceConfig(
                "balance-0.8.1-unvalidated",
                new Movement(-900, 900, 0.35, 0.25, 0.65, 0.8, 0.95, 1100, 0.75, -900, -400, -120, 4.0, 3.5, 0.55, 0.7, 0.3, 900, 0.5, 600, 800, 0.4, 0.5, 0.34, 0.8, 0.95, 2.0, 2400, 3000, 4500, 4600, 8800, 0.0, 0.4, 1.0, 2050, 500, 2.0, 9200, 1200, 7900, 3.5, 0, 1.0, 2.0),
                new Pressing(1, 0, 2, 1, 2, 2, 8.0, 2800, 3, 15.0, 10.0, 0.6, 12.0, 1.5, 1.5, 2.1, 25.0, 3.0, 5.0, 0.4, 3.0, 5.0),
                new Choice(0.55, 0.5, 1.4, 2.0, 0.8, 10, 16, 28, 0.4, 12, 0.43, 0.2, -1.2, 8.0, 0.35, -1.0, 3.0, 3500),
                new Passing(50, 4.25, 0.6, 0.6, 0.8, 0.9, 4.0, 0.3, 10.5, 30, 800, 4000, 0.6, 1500, 0.08, 7.0, 0.8, 2200, 0.15, 3.5, 0.4),
                new Carrying(900, -400, 0.6, 0.5, 0.4, 1.1),
                new Shooting(30, 7000, 2.12, 0.15, 0.5, 0.4, 0.35, 0.3, 0.4, 0.8, 0.4, 2.0, 0.4),
                new Stamina(0.45, 0.22, 6.0, 1.3, 0.6, 0.3, 0.75, 0.3, 4000),
                new Offside(100, 260, 100),
                new Timing(3, 4, 5, 5, 5, 4, 4, 3, 3, 60, 25, 7, 15, 12),
                new KeeperProxies(50, 20, 70),
                new Outlets(60, 0.4, 2.0, 0.5, -0.3, 400),
                new SetPieces(0.6, 0.5, 25, -1.0, 0.4, 1.2, 1.5, 2, 0.14, 15, 7300, 2500, 0.5, 1.5, 1.0, 40, 0.6, 0.3),
                new Restarts(9.15, 2.0, 100, 10),
                new Crossing(7400, 1.5, 0.6, 0.6, 0.3, 0.0, 1.8, 8600, 0.5),
                new Transitions(1.0, 2.0, 0.6, 1.4, 15.0, 0.5, 0.0, 3.0, 1.0, 4.0),
                new Recovery(0, 0.25, 8, 5, 0.25, 1.0, 0.9, 0.7, 0.3),
                new Exposure(8, 0.0, 0.0, 7000),
                new RegainOrders(1, 8, 4, 0.4, 0.05),
                new Substitutions(5, 3),
                new Shape(1.0));
    }

    /** SHA-256 over the canonical record rendering; attached to every round audit (spec §1.8). */
    public String hash() {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
