package com.expensetracker.networth;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Builds each holding's dated cash flows for XIRR:
 * <ul>
 *   <li>money put in before Arth tracked it, on the "investing since" date you gave (spread monthly up to the first
 *       tracked SIP when the holding has one, since SIP money goes in month by month);</li>
 *   <li>every SIP or contribution Arth applied, on its date;</li>
 *   <li>today's value.</li>
 * </ul>
 * Purchases you entered yourself are exact, but only trusted as the whole story when they (plus tracked SIPs) cover
 * at least 98% of the amount on record; any mismatch or inferred date is marked estimated. Sale proceeds are not
 * cost basis, so sale histories are marked estimated rather than inventing a balancing purchase. Holdings without
 * a start date or purchases get no XIRR.
 */
@Component
public class XirrService {

    public record HoldingFlows(List<Xirr.Flow> flows, boolean estimated) {
    }

    /** One recorded purchase/sale. {@code sip} lots are instalments Arth applied; the rest you entered yourself. */
    record Lot(LocalDate date, BigDecimal amount, boolean buy, boolean sip) {
        BigDecimal signed() {
            return buy ? amount.negate() : amount;
        }
    }

    private static final BigDecimal COVERAGE = new BigDecimal("0.98");
    private static final BigDecimal DUPLICATE_TOLERANCE = BigDecimal.ONE;

    private final NamedParameterJdbcTemplate jdbc;

    public XirrService(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Flows per holding id, only for holdings where XIRR can be worked out. */
    public Map<UUID, HoldingFlows> flows(List<Holding> holdings, Map<UUID, BigDecimal> values, LocalDate today) {
        Map<UUID, HoldingFlows> out = new HashMap<>();
        if (holdings.isEmpty()) return out;
        List<UUID> ids = holdings.stream().map(Holding::getId).toList();
        Map<UUID, List<Lot>> lots = new HashMap<>();
        jdbc.query("""
                SELECT holding_id, trade_date, amount, kind, source FROM holding_lots WHERE holding_id IN (:ids) ORDER BY trade_date
                """, new MapSqlParameterSource("ids", ids), rs -> {
            lots.computeIfAbsent(rs.getObject(1, UUID.class), k -> new ArrayList<>())
                    .add(new Lot(rs.getObject(2, LocalDate.class), rs.getBigDecimal(3),
                            "BUY".equals(rs.getString(4)), "SIP".equals(rs.getString(5))));
        });
        Map<UUID, Boolean> hasSip = new HashMap<>();
        jdbc.query("SELECT holding_id FROM investment_plans WHERE kind = 'SIP' AND holding_id IN (:ids)",
                new MapSqlParameterSource("ids", ids), rs -> {
                    hasSip.put(rs.getObject(1, UUID.class), true);
                });
        for (Holding h : holdings) {
            HoldingFlows hf = buildHoldingFlows(h, Boolean.TRUE.equals(hasSip.get(h.getId())),
                    lots.getOrDefault(h.getId(), List.of()), values.get(h.getId()), today);
            if (hf != null) out.put(h.getId(), hf);
        }
        return out;
    }

    static boolean hasUsableMarketValue(Holding h) {
        return h.getValuationMethod() != ValuationMethod.MARKET_PRICE
                || (h.getUnits() != null && h.getCurrentPrice() != null);
    }

    static HoldingFlows buildHoldingFlows(Holding h, boolean hasSipPlan, List<Lot> lots, BigDecimal value, LocalDate today) {
        // An invested-cost fallback is not a market value and must not create a 0% return.
        if (!hasUsableMarketValue(h)) return null;
        HoldingFlows flows = buildFlows(h.getInvestedAmount(), h.getStartDate(), hasSipPlan, lots, value, today);
        if (flows == null) return null;
        boolean estimatedValue = Valuation.value(h.valuationInputs(), today).estimated();
        return new HoldingFlows(flows.flows(), flows.estimated() || estimatedValue);
    }

    /**
     * One holding's flows, or null when XIRR can't be worked out (no value today, or nothing dated to go on).
     * Pure, so the coverage/dedupe rules are unit-testable without a database.
     */
    static HoldingFlows buildFlows(BigDecimal investedAmount, LocalDate startDate, boolean hasSipPlan,
                                   List<Lot> lots, BigDecimal value, LocalDate today) {
        if (value == null || value.signum() <= 0) return null;
        List<Lot> recorded = dedupe(lots);
        List<Lot> manual = recorded.stream().filter(l -> !l.sip()).toList();
        List<Lot> sip = recorded.stream().filter(Lot::sip).toList();
        BigDecimal sipTotal = net(sip);
        List<Xirr.Flow> flows = new ArrayList<>();
        boolean estimated = recorded.size() != lots.size(); // duplicate matching is heuristic
        boolean hasSale = recorded.stream().anyMatch(l -> !l.buy());

        if (hasSale) {
            // Sale proceeds are not the cost of units sold. Comparing buys minus proceeds with
            // remaining cost basis invents cash flows; use recorded flows and flag uncertainty.
            recorded.forEach(l -> flows.add(new Xirr.Flow(l.date(), l.signed())));
            estimated = true;
        } else if (!manual.isEmpty()) {
            BigDecimal covered = net(recorded); // manual purchases plus tracked SIPs, net of sales
            boolean exact = investedAmount == null || investedAmount.signum() <= 0
                    || covered.compareTo(investedAmount.multiply(COVERAGE)) >= 0;
            if (!exact) {
                // only part of the history was entered: the rest still went in, on/around the start date
                LocalDate since = startDate != null && !startDate.isAfter(today) ? startDate
                        : recorded.stream().map(Lot::date).min(LocalDate::compareTo).orElse(today);
                addBeforeTracking(flows, since, investedAmount.subtract(covered), firstDate(sip), hasSipPlan || !sip.isEmpty(), today);
                estimated = true;
            }
            if (investedAmount == null || covered.compareTo(investedAmount) != 0) estimated = true;
            recorded.forEach(l -> flows.add(new Xirr.Flow(l.date(), l.signed())));
        } else {
            if (investedAmount == null || startDate == null || startDate.isAfter(today)) return null;
            BigDecimal before = investedAmount.subtract(sipTotal);
            if (before.signum() > 0) {
                addBeforeTracking(flows, startDate, before, firstDate(sip), hasSipPlan, today);
                estimated = true; // the dates of this pre-tracking money are not known
            } else if (before.signum() < 0) {
                estimated = true; // tracked SIPs already exceed the amount put in on record: one of them is stale
            }
            sip.forEach(l -> flows.add(new Xirr.Flow(l.date(), l.signed())));
        }
        flows.add(new Xirr.Flow(today, value));
        return new HoldingFlows(flows, estimated);
    }

    /**
     * A manual purchase that matches a SIP instalment Arth already shows (same date, amount within ₹1) is the same
     * money entered twice; the SIP entry wins. Each instalment absorbs at most one manual copy.
     */
    private static List<Lot> dedupe(List<Lot> lots) {
        List<Lot> sipBuys = new ArrayList<>(lots.stream().filter(l -> l.sip() && l.buy()).toList());
        List<Lot> out = new ArrayList<>();
        for (Lot l : lots) {
            if (!l.sip() && l.buy()) {
                Lot match = sipBuys.stream()
                        .filter(s -> s.date().equals(l.date()) && s.amount().subtract(l.amount()).abs().compareTo(DUPLICATE_TOLERANCE) <= 0)
                        .findFirst().orElse(null);
                if (match != null) {
                    sipBuys.remove(match);
                    continue;
                }
            }
            out.add(l);
        }
        return out;
    }

    private static BigDecimal net(List<Lot> lots) {
        return lots.stream().map(l -> l.buy() ? l.amount() : l.amount().negate()).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static LocalDate firstDate(List<Lot> lots) {
        return lots.stream().map(Lot::date).min(LocalDate::compareTo).orElse(null);
    }

    /**
     * Money put in before tracking, as one flow on the start date — or, for a SIP holding, spread monthly up to the
     * month before the first tracked instalment, since that is how it went in. Returns true when it was spread
     * (an estimate); a single flow on the date you gave is taken at face value.
     */
    private static boolean addBeforeTracking(List<Xirr.Flow> flows, LocalDate start, BigDecimal amount,
                                             LocalDate firstTracked, boolean sip, LocalDate today) {
        LocalDate spreadUntil = firstTracked != null ? firstTracked.minusMonths(1) : today;
        long months = ChronoUnit.MONTHS.between(start, spreadUntil) + 1;
        if (sip && months > 1) {
            // Round down the regular instalments and put the exact remainder in the last one.
            // Rounding each independently can create or lose money across the estimated flows.
            BigDecimal each = amount.divide(BigDecimal.valueOf(months), 2, RoundingMode.DOWN);
            BigDecimal remaining = amount;
            for (long m = 0; m < months; m++) {
                BigDecimal part = m == months - 1 ? remaining : each;
                flows.add(new Xirr.Flow(start.plusMonths(m), part.negate()));
                remaining = remaining.subtract(part);
            }
            return true;
        }
        flows.add(new Xirr.Flow(start, amount.negate()));
        return false;
    }
}
