package com.tacticalarena.engine.rng;

/**
 * Deterministic Mulberry32 generator with serializable unsigned 32-bit state. Bit-identical to the retired
 * Week 1 TypeScript implementation (verified by golden vectors). Not cryptographically secure.
 */
public final class Mulberry32 {
    private static final double TWO_POW_32 = 4294967296.0;

    private Mulberry32() {
    }

    public record Result(double value, long state) {
    }

    public static Result next(long state) {
        int next = (int) state + 0x6D2B79F5;
        int t = next;
        t = (t ^ (t >>> 15)) * (t | 1);
        t ^= t + (t ^ (t >>> 7)) * (t | 61);
        return new Result(Integer.toUnsignedLong(t ^ (t >>> 14)) / TWO_POW_32, Integer.toUnsignedLong(next));
    }

    public static double[] sequence(long seed, int count) {
        if (count < 0) throw new IllegalArgumentException("count must be non-negative");
        double[] values = new double[count];
        long state = seed & 0xFFFFFFFFL;
        for (int i = 0; i < count; i++) {
            Result r = next(state);
            values[i] = r.value();
            state = r.state();
        }
        return values;
    }
}
