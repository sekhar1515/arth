package com.expensetracker.networth;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class XirrServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 1, 1);

    private static XirrService.Lot manual(String date, String amount) {
        return new XirrService.Lot(LocalDate.parse(date), new BigDecimal(amount), true, false);
    }

    private static XirrService.Lot manualSell(String date, String amount) {
        return new XirrService.Lot(LocalDate.parse(date), new BigDecimal(amount), false, false);
    }

    private static XirrService.Lot sip(String date, String amount) {
        return new XirrService.Lot(LocalDate.parse(date), new BigDecimal(amount), true, true);
    }

    private static BigDecimal moneyIn(XirrService.HoldingFlows hf) {
        return hf.flows().stream().map(Xirr.Flow::amount).filter(a -> a.signum() < 0)
                .reduce(BigDecimal.ZERO, BigDecimal::add).negate();
    }

    @Test
    void missingMarketPriceDoesNotCreateReturnFromCostFallback() {
        var h = new Holding(UUID.randomUUID(), AssetClass.STOCK, "Stock");
        h.setInvestedAmount(new BigDecimal("100"));
        h.setUnits(BigDecimal.ONE);
        h.setStartDate(LocalDate.of(2024, 1, 1));
        assertNull(XirrService.buildHoldingFlows(h, false, List.of(), new BigDecimal("100"), TODAY));
        h.applyPrice(new BigDecimal("110"), Instant.parse("2025-12-31T10:00:00Z"), Holding.PriceSource.EXCHANGE);
        var result = XirrService.buildHoldingFlows(h, false, List.of(), new BigDecimal("110"), TODAY);
        assertNotNull(result);
        assertTrue(result.estimated(), "date of the pre-tracking money is inferred");
    }

    @Test
    void oneSmallManualPurchaseNeverDiscardsTheRest() {
        var hf = XirrService.buildFlows(new BigDecimal("100000"), LocalDate.of(2024, 1, 1), false,
                List.of(manual("2024-06-01", "10000")), new BigDecimal("120000"), TODAY);
        assertTrue(hf.estimated());
        assertEquals(0, moneyIn(hf).compareTo(new BigDecimal("100000")), "all the money put in is in the flows");
        assertTrue(hf.flows().contains(new Xirr.Flow(LocalDate.of(2024, 1, 1), new BigDecimal("-90000"))),
                "uncovered rest sits on the start date: " + hf.flows());
    }

    @Test
    void manualHistoryIsExactOnceItCovers98Percent() {
        var exact = XirrService.buildFlows(new BigDecimal("100000"), LocalDate.of(2024, 1, 1), false,
                List.of(manual("2024-01-01", "60000"), manual("2024-07-01", "38000")), new BigDecimal("120000"), TODAY);
        assertTrue(exact.estimated(), "a 2% mismatch makes the result an estimate");
        assertEquals(3, exact.flows().size(), "no remainder flow");

        var partial = XirrService.buildFlows(new BigDecimal("100000"), LocalDate.of(2024, 1, 1), false,
                List.of(manual("2024-01-01", "97999")), new BigDecimal("120000"), TODAY);
        assertTrue(partial.estimated());
        assertEquals(0, moneyIn(partial).compareTo(new BigDecimal("100000")));
    }

    @Test
    void partialCoverageSpreadsTheRestLikeASip() {
        var hf = XirrService.buildFlows(new BigDecimal("120000"), LocalDate.of(2024, 1, 5), true,
                List.of(manual("2024-03-05", "10000"), sip("2025-01-05", "10000"), sip("2025-02-05", "10000")),
                new BigDecimal("150000"), TODAY);
        assertTrue(hf.estimated());
        assertEquals(0, moneyIn(hf).compareTo(new BigDecimal("120000")));
        long spread = hf.flows().stream().filter(f -> f.amount().compareTo(new BigDecimal("-7500")) == 0).count();
        assertEquals(12, spread, "the 90,000 not entered is spread over the 12 months before tracking: " + hf.flows());
    }

    @Test
    void estimatedMonthlyFlowsPreserveEveryPaisa() {
        var hf = XirrService.buildFlows(new BigDecimal("0.02"), LocalDate.of(2025, 1, 1), true,
                List.of(), BigDecimal.ONE, LocalDate.of(2025, 4, 1));
        assertTrue(hf.estimated());
        assertEquals(0, moneyIn(hf).compareTo(new BigDecimal("0.02")));
        assertTrue(hf.flows().stream().limit(4).noneMatch(f -> f.amount().signum() > 0));
    }

    @Test
    void manualCopyOfASipInstalmentIsDeduped() {
        var hf = XirrService.buildFlows(new BigDecimal("20000"), LocalDate.of(2025, 1, 5), true,
                List.of(sip("2025-01-05", "10000"), sip("2025-02-05", "10000"), manual("2025-01-05", "10000.75")),
                new BigDecimal("22000"), TODAY);
        assertTrue(hf.estimated(), "matching a manual purchase to a SIP is a heuristic");
        assertEquals(0, moneyIn(hf).compareTo(new BigDecimal("20000")), "same instalment counted once");

        // a manual purchase more than ₹1 away from the instalment is different money and stays
        var kept = XirrService.buildFlows(new BigDecimal("20002"), LocalDate.of(2025, 1, 5), true,
                List.of(sip("2025-01-05", "10000"), manual("2025-01-05", "10002")), new BigDecimal("22000"), TODAY);
        assertEquals(0, moneyIn(kept).compareTo(new BigDecimal("20002")));

        // one instalment absorbs only one copy
        var twoCopies = XirrService.buildFlows(new BigDecimal("20000"), LocalDate.of(2025, 1, 5), true,
                List.of(sip("2025-01-05", "10000"), manual("2025-01-05", "10000"), manual("2025-01-05", "10000")),
                new BigDecimal("22000"), TODAY);
        assertEquals(0, moneyIn(twoCopies).compareTo(new BigDecimal("20000")));
    }

    @Test
    void trackedSipsExceedingAmountOnRecordIsEstimated() {
        var hf = XirrService.buildFlows(new BigDecimal("15000"), LocalDate.of(2024, 1, 1), true,
                List.of(sip("2025-01-05", "10000"), sip("2025-02-05", "10000")), new BigDecimal("22000"), TODAY);
        assertTrue(hf.estimated(), "invested amount on record is stale next to tracked SIPs");
        assertEquals(0, moneyIn(hf).compareTo(new BigDecimal("20000")), "no negative before-tracking flow");

        var consistent = XirrService.buildFlows(new BigDecimal("20000"), LocalDate.of(2024, 1, 1), true,
                List.of(sip("2025-01-05", "10000"), sip("2025-02-05", "10000")), new BigDecimal("22000"), TODAY);
        assertFalse(consistent.estimated(), "exactly covered by tracked SIPs");
    }

    @Test
    void beforeTrackingMoneyAndMissingInputs() {
        var lump = XirrService.buildFlows(new BigDecimal("50000"), LocalDate.of(2024, 1, 1), false,
                List.of(sip("2025-01-05", "20000")), new BigDecimal("60000"), TODAY);
        assertTrue(lump.estimated(), "the date of pre-tracking money is inferred");
        assertTrue(lump.flows().contains(new Xirr.Flow(LocalDate.of(2024, 1, 1), new BigDecimal("-30000"))));

        assertNull(XirrService.buildFlows(new BigDecimal("50000"), null, false, List.of(), new BigDecimal("60000"), TODAY),
                "no start date and no purchases: no XIRR");
        assertNull(XirrService.buildFlows(new BigDecimal("50000"), LocalDate.of(2024, 1, 1), false, List.of(), null, TODAY));
        assertNull(XirrService.buildFlows(new BigDecimal("50000"), LocalDate.of(2024, 1, 1), false, List.of(), BigDecimal.ZERO, TODAY),
                "nothing held today");

        // partial manual history with no start date: the rest is dated at the earliest purchase entered
        var noStart = XirrService.buildFlows(new BigDecimal("100000"), null, false,
                List.of(manual("2024-06-01", "10000")), new BigDecimal("120000"), TODAY);
        assertTrue(noStart.estimated());
        assertEquals(0, moneyIn(noStart).compareTo(new BigDecimal("100000")));
    }

    @Test
    void saleProceedsDoNotInventAMissingPurchase() {
        // Bought 100, sold half for 80; remaining cost 50. Cash proceeds are not cost basis.
        var hf = XirrService.buildFlows(new BigDecimal("50"), LocalDate.of(2024, 1, 1), false,
                List.of(manual("2024-01-01", "100"), manualSell("2025-01-01", "80")),
                new BigDecimal("60"), TODAY);
        assertTrue(hf.estimated());
        assertEquals(3, hf.flows().size());
        assertEquals(0, moneyIn(hf).compareTo(new BigDecimal("100")));
    }

    @Test
    void manualSalesCountTowardsCoverage() {
        var hf = XirrService.buildFlows(new BigDecimal("50000"), LocalDate.of(2024, 1, 1), false,
                List.of(manual("2024-01-01", "80000"), manualSell("2025-01-01", "30000")),
                new BigDecimal("60000"), TODAY);
        assertTrue(hf.estimated(), "sale proceeds do not establish remaining cost basis");
        assertTrue(hf.flows().contains(new Xirr.Flow(LocalDate.of(2025, 1, 1), new BigDecimal("30000"))));
    }
}
