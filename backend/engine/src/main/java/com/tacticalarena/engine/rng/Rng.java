package com.tacticalarena.engine.rng;

/** Mutable cursor over a Mulberry32 stream, local to one round. The final state is written back to MatchState. */
public final class Rng {
    private long state;

    public Rng(long state) {
        this.state = state & 0xFFFFFFFFL;
    }

    public double next() {
        Mulberry32.Result r = Mulberry32.next(state);
        state = r.state();
        return r.value();
    }

    /** Uniform in [-range, +range]. */
    public double symmetric(double range) {
        return (next() * 2 - 1) * range;
    }

    public long state() {
        return state;
    }
}
