package com.expensetracker.networth;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class XirrTest {

    private static Xirr.Flow f(String date, String amount) {
        return new Xirr.Flow(LocalDate.parse(date), new BigDecimal(amount));
    }

    @Test
    void lumpSumOneYear() {
        // 1,00,000 in, 1,10,000 a year later = 10%
        assertEquals(new BigDecimal("10.00"), Xirr.percent(List.of(f("2025-01-01", "-100000"), f("2026-01-01", "110000"))));
    }

    @Test
    void matchesSpreadsheetXirr() {
        // the classic Excel XIRR example: -10000, 2750, 4250, 3250, 2750 → 37.34%
        BigDecimal r = Xirr.percent(List.of(f("2008-01-01", "-10000"), f("2008-03-01", "2750"), f("2008-10-30", "4250"),
                f("2009-02-15", "3250"), f("2009-04-01", "2750")));
        assertEquals(0, r.compareTo(new BigDecimal("37.34")), r.toString());
    }

    @Test
    void monthlySipWithLossAndEdgeCases() {
        // 12 SIPs of 5,000 then worth 57,000 (a loss): negative XIRR
        List<Xirr.Flow> flows = new ArrayList<>();
        for (int m = 0; m < 12; m++) flows.add(new Xirr.Flow(LocalDate.of(2025, 1, 5).plusMonths(m), new BigDecimal("-5000")));
        flows.add(f("2026-01-05", "57000"));
        BigDecimal r = Xirr.percent(flows);
        assertTrue(r.signum() < 0 && r.compareTo(new BigDecimal("-15")) > 0, r.toString());
        assertNull(Xirr.percent(List.of(f("2026-01-01", "-100"), f("2026-01-10", "120"))), "under a month: no annual figure");
        assertNull(Xirr.percent(List.of(f("2025-01-01", "-100"))));
        assertNull(Xirr.percent(List.of(f("2025-01-01", "100"), f("2026-01-01", "120"))), "needs money in and value out");
    }

    @Test
    void shortPeriodExtremesAreSuppressed() {
        // doubling in six months annualises past 300%: inside a year, beyond ±200% says nothing
        assertNull(Xirr.percent(List.of(f("2025-01-01", "-100000"), f("2025-07-02", "200000"))));
        assertNull(Xirr.percent(List.of(f("2025-01-01", "-100000"), f("2025-03-02", "1000"))), "a near wipeout in 60 days");
        // the same tripling over a full year is exactly 200% and is shown; a day less and it is suppressed
        assertEquals(new BigDecimal("200.00"), Xirr.percent(List.of(f("2025-01-01", "-100000"), f("2026-01-01", "300000"))));
        assertNull(Xirr.percent(List.of(f("2025-01-01", "-100000"), f("2025-12-31", "300000"))));
        // modest short-period returns still show, from the 30-day minimum span up
        assertEquals(new BigDecimal("27.24"), Xirr.percent(List.of(f("2025-01-01", "-100000"), f("2025-01-31", "102000"))));
        assertNull(Xirr.percent(List.of(f("2025-01-01", "-100000"), f("2025-01-30", "102000"))), "29 days");
    }

    @Test
    void solverBounds() {
        // 100x in a year is 9,900%, inside the 10,000% cap; 200x is beyond it and reported as unknown
        assertEquals(new BigDecimal("9900.00"), Xirr.percent(List.of(f("2025-01-01", "-100"), f("2026-01-01", "10000"))));
        assertNull(Xirr.percent(List.of(f("2025-01-01", "-100"), f("2026-01-01", "20000"))));
        // deep losses: -99.9% solves, beyond -99.99% does not
        assertEquals(new BigDecimal("-99.90"), Xirr.percent(List.of(f("2025-01-01", "-100000"), f("2026-01-01", "100"))));
        assertNull(Xirr.percent(List.of(f("2025-01-01", "-1000000"), f("2026-01-01", "10"))));
        assertEquals(new BigDecimal("-50.00"), Xirr.percent(List.of(f("2025-01-01", "-100000"), f("2026-01-01", "50000"))));
    }

    @Test
    void refusesAmbiguousRatesAndNetsSameDayFlows() {
        // -100 + 230/(1+r) - 132/(1+r)^2 has valid roots at 10% and 20%.
        assertNull(Xirr.percent(List.of(f("2021-01-01", "-100"), f("2022-01-01", "230"), f("2023-01-01", "-132"))));
        // Equal-date entries are netted first, so their arbitrary order cannot create ambiguity.
        assertEquals(new BigDecimal("10.00"), Xirr.percent(List.of(f("2021-01-01", "10"), f("2022-01-01", "99"), f("2021-01-01", "-100"))));
    }

    @Test
    void sameDayUnsortedAndZeroFlows() {
        assertNull(Xirr.percent(List.of(f("2025-01-01", "-100000"), f("2025-01-01", "110000"))), "same day: no span");
        assertEquals(new BigDecimal("10.00"), Xirr.percent(List.of(f("2026-01-01", "110000"), f("2025-01-01", "-100000"))),
                "order doesn't matter");
        // a zero flow a year later must not stretch a 10-day span past the minimum
        assertNull(Xirr.percent(List.of(f("2025-01-01", "-100000"), f("2025-01-11", "101000"), f("2026-01-01", "0"))));
        assertNull(Xirr.percent(List.of(f("2025-01-01", "0"), f("2026-01-01", "0"))));
        assertNull(Xirr.percent(List.of()));
        assertNull(Xirr.percent(null));
    }
}
