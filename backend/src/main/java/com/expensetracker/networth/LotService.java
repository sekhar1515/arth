package com.expensetracker.networth;

import com.expensetracker.common.ApiException;
import com.expensetracker.common.TimeConfig;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Purchase history of a holding: each buy (and sell) on its own date and price. Used for exact XIRR and to show how
 * the money put in at each stage has done: per purchase (gain and its own yearly return) and per year of buying.
 */
@Service
public class LotService {

    public enum Kind { BUY, SELL }

    public record LotRequest(LocalDate date, Kind kind, BigDecimal amount, BigDecimal units, BigDecimal price, String note) {
    }

    public record AddRequest(List<LotRequest> lots, boolean setTotals) {
    }

    /**
     * One purchase or sale, with how a purchase has done since (when its units are known). Sales are taken off the
     * oldest purchases first (FIFO): {@code valueToday}/{@code gain}/{@code yearlyReturn} cover only the
     * {@code remainingUnits} still held, and {@code realisedGain} is what selling the rest (or, on a sale row, that
     * sale) actually made. Null when units aren't known well enough to work it out.
     */
    public record LotView(UUID id, LocalDate date, Kind kind, BigDecimal amount, BigDecimal units, BigDecimal price, String source, String note,
                          BigDecimal valueToday, BigDecimal gain, BigDecimal gainPct, BigDecimal yearlyReturn,
                          BigDecimal remainingUnits, BigDecimal realisedGain) {
    }

    /** Money put in during one calendar year and still held (sales off oldest first), and what it's worth today. */
    public record YearView(int year, BigDecimal invested, BigDecimal valueToday, BigDecimal gain, BigDecimal yearlyReturn, int purchases) {
    }

    public record LotsView(UUID holdingId, String holdingName, BigDecimal currentPrice, LocalDate priceDate, List<LotView> lots, List<YearView> years,
                           BigDecimal xirr, boolean xirrEstimated, BigDecimal boughtTotal, BigDecimal investedOnRecord, String coverageNote) {
    }

    private final NamedParameterJdbcTemplate jdbc;
    private final HoldingRepository holdings;
    private final Clock clock;

    public LotService(NamedParameterJdbcTemplate jdbc, HoldingRepository holdings, Clock clock) {
        this.jdbc = jdbc;
        this.holdings = holdings;
        this.clock = clock;
    }

    record Row(UUID id, LocalDate date, Kind kind, BigDecimal amount, BigDecimal units, BigDecimal price, String source, String note) {
        /** Units bought or sold: as entered, or worked out from amount ÷ price. */
        BigDecimal unitsKnown() {
            if (units != null) return units;
            if (price != null && price.signum() > 0) return amount.divide(price, 6, RoundingMode.HALF_UP);
            return null;
        }
    }

    private List<Row> rows(UUID userId, UUID holdingId) {
        return jdbc.query("""
                SELECT id, trade_date, kind, amount, units, price, source, note FROM holding_lots
                WHERE user_id = :u AND holding_id = :h ORDER BY trade_date, created_at
                """, new MapSqlParameterSource().addValue("u", userId).addValue("h", holdingId),
                (rs, i) -> new Row(rs.getObject(1, UUID.class), rs.getObject(2, LocalDate.class), Kind.valueOf(rs.getString(3)), rs.getBigDecimal(4),
                        rs.getBigDecimal(5), rs.getBigDecimal(6), rs.getString(7), rs.getString(8)));
    }

    @Transactional(readOnly = true)
    public LotsView view(UUID userId, UUID holdingId) {
        Holding h = holdings.findByIdAndUserId(holdingId, userId).orElseThrow(() -> ApiException.notFound("Investment"));
        LocalDate today = TimeConfig.today(clock);
        BigDecimal price = h.getValuationMethod() == ValuationMethod.MARKET_PRICE ? h.getCurrentPrice() : null;
        List<Row> rows = rows(userId, holdingId);
        boolean hasSales = rows.stream().anyMatch(r -> r.kind() == Kind.SELL);
        boolean fifoReliable = true;
        if (hasSales) {
            try { totalsFromRows(rows); } catch (ApiException e) { fifoReliable = false; }
        }
        // FIFO: each sale eats into the oldest purchases still held, so sold units stop showing as still owned.
        // remaining[i] = units of buy i left (null when its units are unknown); realised[i] = gain banked from
        // buy i's sold units, or from sale i itself (null when units are unknown or a sale outruns the purchases).
        BigDecimal[] remaining = new BigDecimal[rows.size()];
        BigDecimal[] realised = new BigDecimal[rows.size()];
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            if (!fifoReliable) continue;
            if (r.kind() == Kind.BUY) {
                remaining[i] = r.unitsKnown();
                realised[i] = r.unitsKnown() == null ? null : BigDecimal.ZERO;
                continue;
            }
            BigDecimal soldUnits = r.unitsKnown();
            if (soldUnits == null || soldUnits.signum() <= 0) continue;
            BigDecimal left = soldUnits, cost = BigDecimal.ZERO;
            for (int j = 0; j < i && left.signum() > 0; j++) {
                if (remaining[j] == null || remaining[j].signum() <= 0) continue;
                BigDecimal alloc = remaining[j].min(left);
                BigDecimal allocCost = rows.get(j).amount().multiply(alloc).divide(rows.get(j).unitsKnown(), 10, RoundingMode.HALF_UP);
                BigDecimal allocProceeds = r.amount().multiply(alloc).divide(soldUnits, 10, RoundingMode.HALF_UP);
                realised[j] = realised[j].add(allocProceeds.subtract(allocCost));
                cost = cost.add(allocCost);
                remaining[j] = remaining[j].subtract(alloc);
                left = left.subtract(alloc);
            }
            if (left.signum() == 0) realised[i] = r.amount().subtract(cost);
        }
        List<LotView> lots = new ArrayList<>();
        Map<Integer, List<Integer>> byYear = new TreeMap<>();
        BigDecimal bought = BigDecimal.ZERO;
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            BigDecimal value = null, gain = null, gainPct = null, yearly = null;
            BigDecimal u = r.unitsKnown();
            if (r.kind() == Kind.BUY) {
                bought = bought.add(r.amount());
                if (fifoReliable) byYear.computeIfAbsent(r.date().getYear(), k -> new ArrayList<>()).add(i);
                if (u != null && price != null && remaining[i] != null) {
                    BigDecimal remainingCost = remainingCost(r, remaining[i]);
                    value = remaining[i].multiply(price).setScale(2, RoundingMode.HALF_UP);
                    gain = value.subtract(remainingCost);
                    gainPct = remainingCost.signum() > 0
                            ? gain.multiply(BigDecimal.valueOf(100)).divide(remainingCost, 2, RoundingMode.HALF_UP) : null;
                    yearly = cagr(remainingCost, value, r.date(), today);
                }
            }
            lots.add(new LotView(r.id(), r.date(), r.kind(), r.amount(), u, r.price() != null ? r.price()
                    : u != null ? r.amount().divide(u, 4, RoundingMode.HALF_UP) : null, r.source(), r.note(), value, gain, gainPct, yearly,
                    r.kind() == Kind.BUY ? remaining[i] : null,
                    realised[i] == null ? null : realised[i].setScale(2, RoundingMode.HALF_UP)));
        }
        List<YearView> years = new ArrayList<>();
        byYear.forEach((year, list) -> {
            // only the money still in from that year: sold units (FIFO, above) are off both sides
            BigDecimal invested = list.stream().map(i -> remainingCost(rows.get(i), remaining[i]))
                    .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
            boolean allUnits = price != null && list.stream().allMatch(i -> rows.get(i).unitsKnown() != null);
            BigDecimal value = allUnits ? list.stream().map(i -> remaining[i].multiply(price))
                    .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP) : null;
            BigDecimal yearly = null;
            if (value != null && value.signum() > 0) {
                List<Xirr.Flow> flows = new ArrayList<>();
                list.forEach(i -> {
                    BigDecimal cost = remainingCost(rows.get(i), remaining[i]);
                    if (cost.signum() > 0) flows.add(new Xirr.Flow(rows.get(i).date(), cost.negate()));
                });
                flows.add(new Xirr.Flow(today, value));
                yearly = Xirr.percent(flows);
            }
            years.add(new YearView(year, invested, value, value == null ? null : value.subtract(invested), yearly, list.size()));
        });
        String coverage = null;
        if (!fifoReliable) {
            coverage = "Sales cannot be matched reliably to purchases: check for missing units, prices or earlier purchases. Lot gains are unavailable.";
        } else if (hasSales) {
            coverage = "This return uses recorded cash flows; sale proceeds do not establish the remaining cost basis. Check that the full history is recorded.";
        } else if (!rows.isEmpty() && h.getInvestedAmount() == null) {
            coverage = "The amount invested is unknown, so the completeness of these purchases cannot be checked.";
        } else if (!rows.isEmpty() && bought.compareTo(h.getInvestedAmount()) != 0) {
            coverage = "Recorded purchases total " + com.expensetracker.analytics.InrFormat.format(bought)
                    + "; the amount invested on record is " + com.expensetracker.analytics.InrFormat.format(h.getInvestedAmount())
                    + ". Check the full history before relying on this return.";
        }
        BigDecimal xirr = null;
        var valuation = Valuation.value(h.valuationInputs(), today);
        if (!rows.isEmpty() && XirrService.hasUsableMarketValue(h)) {
            BigDecimal valueNow = valuation.value();
            List<Xirr.Flow> flows = new ArrayList<>();
            rows.forEach(r -> flows.add(new Xirr.Flow(r.date(), r.kind() == Kind.BUY ? r.amount().negate() : r.amount())));
            if (valueNow.signum() > 0) flows.add(new Xirr.Flow(today, valueNow));
            xirr = Xirr.percent(flows);
        }
        boolean xirrEstimated = xirr != null && (coverage != null || valuation.estimated());
        return new LotsView(h.getId(), h.getName(), price, h.getPriceAsOf() == null ? null : h.getPriceAsOf().atZone(TimeConfig.IST).toLocalDate(),
                lots, years, xirr, xirrEstimated, bought, h.getInvestedAmount(), coverage);
    }

    /** Cost of the units of a purchase still held; the whole amount when its units (so any sale of it) are unknown. */
    private static BigDecimal remainingCost(Row r, BigDecimal remainingUnits) {
        BigDecimal u = r.unitsKnown();
        if (u == null || remainingUnits == null) return r.amount();
        return r.amount().multiply(remainingUnits).divide(u, 2, RoundingMode.HALF_UP);
    }

    /** The return per year that turns {@code paid} on {@code from} into {@code now} today. Null under a month. */
    static BigDecimal cagr(BigDecimal paid, BigDecimal now, LocalDate from, LocalDate today) {
        long days = ChronoUnit.DAYS.between(from, today);
        if (days < Xirr.MIN_DAYS || paid.signum() <= 0 || now.signum() <= 0) return null;
        double r = Math.pow(now.doubleValue() / paid.doubleValue(), 365.0 / days) - 1;
        if (days < 365 && Math.abs(r * 100) > 200) return null; // same guard as Xirr: don't annualise noise
        return BigDecimal.valueOf(r * 100).setScale(2, RoundingMode.HALF_UP);
    }

    @Transactional
    public LotsView add(UUID userId, UUID holdingId, AddRequest req) {
        Holding h = holdings.findByIdAndUserId(holdingId, userId).orElseThrow(() -> ApiException.notFound("Investment"));
        if (req.lots() == null || req.lots().isEmpty()) throw ApiException.badRequest("Add at least one purchase");
        LocalDate today = TimeConfig.today(clock);
        for (LotRequest l : req.lots()) {
            if (l.date() == null) throw ApiException.badRequest("Each purchase needs a date");
            if (l.date().isAfter(today)) throw ApiException.badRequest("A purchase date can't be in the future");
            BigDecimal amount = l.amount();
            if ((amount == null || amount.signum() <= 0) && l.units() != null && l.price() != null) amount = l.units().multiply(l.price());
            if (amount == null || amount.signum() <= 0) throw ApiException.badRequest("Enter the amount (or units and price) for each purchase");
            if (l.units() != null && l.units().signum() <= 0) throw ApiException.badRequest("Units must be more than zero");
            if (l.price() != null && l.price().signum() <= 0) throw ApiException.badRequest("Price must be more than zero");
            jdbc.update("""
                    INSERT INTO holding_lots (id, user_id, holding_id, trade_date, kind, amount, units, price, source, note)
                    VALUES (:id, :u, :h, :d, :k, :a, :units, :price, 'MANUAL', :note)
                    """, new MapSqlParameterSource().addValue("id", UUID.randomUUID()).addValue("u", userId).addValue("h", holdingId)
                    .addValue("d", l.date()).addValue("k", (l.kind() == null ? Kind.BUY : l.kind()).name())
                    .addValue("a", amount.setScale(2, RoundingMode.HALF_UP)).addValue("units", l.units()).addValue("price", l.price())
                    .addValue("note", l.note() == null || l.note().isBlank() ? null : l.note().trim().substring(0, Math.min(200, l.note().trim().length()))));
        }
        if (req.setTotals()) setTotals(userId, h);
        return view(userId, holdingId);
    }

    record HoldingTotals(BigDecimal units, BigDecimal cost, LocalDate startDate) {}
    private record OpenLot(BigDecimal units, BigDecimal cost) {}

    /** Use the same FIFO treatment as the per-purchase gain view. */
    static HoldingTotals totalsFromRows(List<Row> rows) {
        if (rows.isEmpty()) return null;
        boolean hasSale = rows.stream().anyMatch(r -> r.kind() == Kind.SELL);
        boolean unitsKnown = rows.stream().allMatch(r -> r.unitsKnown() != null && r.unitsKnown().signum() > 0);
        if (!unitsKnown) {
            if (hasSale) throw ApiException.badRequest("Units or a unit price are required for every purchase and sale before updating totals.");
            BigDecimal cost = rows.stream().map(Row::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
            return new HoldingTotals(null, cost.setScale(2, RoundingMode.HALF_UP), rows.get(0).date());
        }
        List<OpenLot> open = new ArrayList<>();
        for (Row row : rows) {
            BigDecimal units = row.unitsKnown();
            if (row.kind() == Kind.BUY) {
                open.add(new OpenLot(units, row.amount()));
                continue;
            }
            BigDecimal toSell = units;
            for (int i = 0; i < open.size() && toSell.signum() > 0; i++) {
                OpenLot lot = open.get(i);
                if (lot.units().signum() == 0) continue;
                BigDecimal taken = lot.units().min(toSell);
                BigDecimal remaining = lot.units().subtract(taken);
                BigDecimal remainingCost = lot.cost().multiply(remaining).divide(lot.units(), 12, RoundingMode.HALF_UP);
                open.set(i, new OpenLot(remaining, remainingCost));
                toSell = toSell.subtract(taken);
            }
            if (toSell.signum() > 0) throw ApiException.badRequest("A sale exceeds the units bought before that date. Add the missing purchases first.");
        }
        BigDecimal remainingUnits = open.stream().map(OpenLot::units).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal remainingCost = open.stream().map(lot -> lot.cost().setScale(2, RoundingMode.HALF_UP)).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new HoldingTotals(remainingUnits.setScale(6, RoundingMode.HALF_UP), remainingCost.setScale(2, RoundingMode.HALF_UP), rows.get(0).date());
    }

    /** "These are all my purchases": derive the remaining units and FIFO cost from the history. */
    private void setTotals(UUID userId, Holding h) {
        HoldingTotals totals = totalsFromRows(rows(userId, h.getId()));
        if (totals == null) return;
        if (totals.units() != null && h.getValuationMethod() == ValuationMethod.MARKET_PRICE) h.setUnits(totals.units());
        h.setInvestedAmount(totals.cost());
        h.setStartDate(totals.startDate());
    }

    @Transactional
    public LotsView delete(UUID userId, UUID lotId) {
        List<UUID> holding = jdbc.queryForList("SELECT holding_id FROM holding_lots WHERE id = :id AND user_id = :u AND source = 'MANUAL'",
                new MapSqlParameterSource().addValue("id", lotId).addValue("u", userId), UUID.class);
        if (holding.isEmpty()) throw ApiException.notFound("Purchase (SIP entries are removed by changing the SIP)");
        jdbc.update("DELETE FROM holding_lots WHERE id = :id AND user_id = :u", new MapSqlParameterSource().addValue("id", lotId).addValue("u", userId));
        return view(userId, holding.get(0));
    }
}
