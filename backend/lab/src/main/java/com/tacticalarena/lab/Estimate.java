package com.tacticalarena.lab;

import java.util.Locale;

/** Sample mean with a normal-approximation 95% interval over independent units. */
public record Estimate(double mean, double low, double high, int n) {
    public static Estimate of(double[] units) {
        int n = units.length;
        if (n == 0) return new Estimate(Double.NaN, Double.NaN, Double.NaN, 0);
        double sum = 0;
        for (double u : units) sum += u;
        double mean = sum / n;
        if (n == 1) return new Estimate(mean, Double.NaN, Double.NaN, 1);
        double ss = 0;
        for (double u : units) ss += (u - mean) * (u - mean);
        double half = 1.96 * Math.sqrt(ss / (n - 1) / n);
        return new Estimate(mean, mean - half, mean + half, n);
    }

    /** True when the interval excludes {@code value}. */
    public boolean excludes(double value) {
        return low > value || high < value;
    }

    public String format(int decimals) {
        String f = "%." + decimals + "f";
        return String.format(Locale.ROOT, f + " [" + f + ", " + f + "]", mean, low, high);
    }

    public String json() {
        return String.format(Locale.ROOT, "{\"mean\": %.5f, \"low\": %.5f, \"high\": %.5f, \"n\": %d}", mean, low, high, n);
    }
}
