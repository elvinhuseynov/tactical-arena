package com.tacticalarena.engine.policy;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.model.Bench;
import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.Position;
import com.tacticalarena.engine.model.PublicMatchView.PublicPlayer;
import com.tacticalarena.engine.model.Substitution;
import com.tacticalarena.engine.tactics.OrderValidator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * A bot that also substitutes (D-095): it plays {@code inner}'s plan and replaces its most tired players, like a manager
 * watching the energy bars. It reads only what any manager sees: its own players' energy and positions, its own bench
 * and the substitutions it has made. Deterministic.
 */
public final class SubstitutingPolicy implements Policy {
    /**
     * @param tiredEnergy energy (share of a full tank) below which a player is replaced from half-time on
     * @param tiredEarly  the same before half-time, when only a player who is nearly spent comes off
     * @param perWindow   most substitutions made at one round break
     */
    public record Rules(double tiredEnergy, double tiredEarly, int perWindow) {
        public static final Rules DEFAULT = new Rules(0.55, 0.35, 2);
    }

    private final Policy inner;
    private final Rules rules;
    private final EngineBalanceConfig.Substitutions limits;

    public SubstitutingPolicy(Policy inner, Rules rules, EngineBalanceConfig.Substitutions limits) {
        this.inner = inner;
        this.rules = rules;
        this.limits = limits;
    }

    public SubstitutingPolicy(Policy inner) {
        this(inner, Rules.DEFAULT, EngineBalanceConfig.defaults().substitutions());
    }

    @Override
    public String name() {
        return inner.name();
    }

    @Override
    public ManagerOrders decide(PolicyContext context) {
        ManagerOrders plan = inner.decide(context);
        List<Substitution> subs = choose(context);
        return subs.isEmpty() ? plan
                : new ManagerOrders(plan.formation(), plan.tactics(), plan.targetedOrder(), subs, plan.lineup());
    }

    private List<Substitution> choose(PolicyContext context) {
        int round = context.view().roundIndex();
        Bench bench = context.view().benches().get(context.team());
        int left = limits.max() - bench.used();
        boolean halfTime = round == OrderValidator.HALF_TIME_ROUND;
        if (round == 0 || left <= 0 || (!halfTime && bench.windows() >= limits.windows())) return List.of();
        double threshold = 10000 * (round >= OrderValidator.HALF_TIME_ROUND ? rules.tiredEnergy() : rules.tiredEarly());
        List<PublicPlayer> tired = context.view().players().stream()
                .filter(p -> p.teamId() == context.team() && p.energy() < threshold)
                .sorted(Comparator.comparingInt(PublicPlayer::energy).thenComparing(PublicPlayer::id))
                .toList();
        List<Bench.Player> available = new ArrayList<>(bench.players());
        List<Substitution> out = new ArrayList<>();
        for (PublicPlayer p : tired) {
            if (out.size() >= Math.min(left, rules.perWindow())) break;
            Optional<Bench.Player> sub = replacement(p, available);
            if (sub.isEmpty()) continue;
            available.remove(sub.get());
            out.add(new Substitution(p.id(), sub.get().id()));
        }
        return List.copyOf(out);
    }

    /** The bench player of the same position, else of the same unit (defence, midfield, attack); keeper for keeper. */
    private static Optional<Bench.Player> replacement(PublicPlayer p, List<Bench.Player> bench) {
        if (p.goalkeeper()) return bench.stream().filter(Bench.Player::isGoalkeeper).findFirst();
        Optional<Bench.Player> same = bench.stream().filter(b -> b.position() == p.position()).findFirst();
        if (same.isPresent()) return same;
        return bench.stream().filter(b -> !b.isGoalkeeper() && unit(b.position()) == unit(p.position())).findFirst();
    }

    private static int unit(Position p) {
        return switch (p) {
            case GK -> 0;
            case CB, FB, WB -> 1;
            case DM, CM, AM -> 2;
            case W, ST -> 3;
        };
    }
}
