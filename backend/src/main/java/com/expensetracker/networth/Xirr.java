package com.expensetracker.networth;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.TreeMap;
import java.util.List;

/**
 * XIRR: the yearly return that makes all dated cash flows add up to zero, the same measure fund houses and brokers
 * show. Money in is negative, today's value positive. Newton's method, with bisection as a fallback.
 */
public final class Xirr {

    public record Flow(LocalDate date, BigDecimal amount) {
    }

    /** Below this span an annual figure is misleading (a 2% gain in a week "is" 180% a year). */
    static final long MIN_DAYS = 30;

    /** Solver bounds, as a rate: -99.99% to 10,000% a year. A return outside them is reported as unknown. */
    private static final double LO = -0.9999;
    private static final double HI = 100;

    private Xirr() {
    }

    /** XIRR as a percentage (e.g. 12.34), or null when it cannot be determined unambiguously or meaningfully. */
    public static BigDecimal percent(List<Flow> flows) {
        if (flows == null) return null;
        // Net flows on the same day before checking sign changes. For nonconventional flows,
        // multiple mathematically valid rates may exist; don't silently choose one as the return.
        var byDate = new TreeMap<LocalDate, BigDecimal>();
        for (Flow flow : flows) byDate.merge(flow.date(), flow.amount(), BigDecimal::add);
        List<Flow> real = byDate.entrySet().stream().filter(e -> e.getValue().signum() != 0)
                .map(e -> new Flow(e.getKey(), e.getValue())).toList();
        int changes = 0, previous = 0;
        for (Flow flow : real) {
            int sign = flow.amount().signum();
            if (previous != 0 && sign != previous) changes++;
            previous = sign;
        }
        if (changes > 1) return null;
        if (real.size() < 2) return null;
        boolean in = real.stream().anyMatch(f -> f.amount().signum() < 0);
        boolean out = real.stream().anyMatch(f -> f.amount().signum() > 0);
        if (!in || !out) return null;
        LocalDate first = real.stream().map(Flow::date).min(Comparator.naturalOrder()).orElseThrow();
        LocalDate last = real.stream().map(Flow::date).max(Comparator.naturalOrder()).orElseThrow();
        long spanDays = ChronoUnit.DAYS.between(first, last);
        if (spanDays < MIN_DAYS) return null;
        int n = real.size();
        double[] t = new double[n];
        double[] a = new double[n];
        double scale = 0;
        for (int i = 0; i < n; i++) {
            t[i] = ChronoUnit.DAYS.between(first, real.get(i).date()) / 365.0;
            a[i] = real.get(i).amount().doubleValue();
            scale += Math.abs(a[i]);
        }
        Double r = newton(t, a);
        if (r == null || !solves(r, t, a, scale)) r = bisect(t, a);
        if (r == null || r.isNaN() || r.isInfinite() || r <= LO || r > HI || !solves(r, t, a, scale)) return null;
        // annualising a few months magnifies noise: beyond ±200% inside a year, say nothing rather than a huge number
        if (spanDays < 365 && Math.abs(r * 100) > 200) return null;
        return BigDecimal.valueOf(r * 100).setScale(2, RoundingMode.HALF_UP);
    }

    /** The rate really zeroes the flows (relative to the money involved), not just where a solver stopped. */
    private static boolean solves(double r, double[] t, double[] a, double scale) {
        return Math.abs(npv(r, t, a)) <= 1e-7 * scale;
    }

    private static double npv(double r, double[] t, double[] a) {
        double s = 0;
        for (int i = 0; i < t.length; i++) s += a[i] / Math.pow(1 + r, t[i]);
        return s;
    }

    private static double dnpv(double r, double[] t, double[] a) {
        double s = 0;
        for (int i = 0; i < t.length; i++) s -= t[i] * a[i] / Math.pow(1 + r, t[i] + 1);
        return s;
    }

    private static Double newton(double[] t, double[] a) {
        double r = 0.1;
        for (int i = 0; i < 100; i++) {
            double f = npv(r, t, a);
            double d = dnpv(r, t, a);
            if (d == 0 || Double.isNaN(d)) return null;
            double next = r - f / d;
            if (next <= LO || next > HI || Double.isNaN(next)) return null; // out of bounds: let bisection decide
            if (Math.abs(next - r) < 1e-12) return next;
            r = next;
        }
        return null;
    }

    private static Double bisect(double[] t, double[] a) {
        double lo = LO, hi = HI;
        double flo = npv(lo, t, a), fhi = npv(hi, t, a);
        if (Double.isNaN(flo) || Double.isNaN(fhi) || Math.signum(flo) == Math.signum(fhi)) return null;
        for (int i = 0; i < 300; i++) {
            double mid = (lo + hi) / 2, fm = npv(mid, t, a);
            if (fm == 0) return mid;
            if (Math.signum(fm) == Math.signum(flo)) {
                lo = mid;
                flo = fm;
            } else {
                hi = mid;
            }
        }
        return (lo + hi) / 2;
    }
}
