package com.expensetracker.notification;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InvestmentFallAlertsTest {
    private static final LocalDate DAY = LocalDate.of(2026, 12, 23);
    private static BigDecimal bd(String v) { return new BigDecimal(v); }

    @Test
    void noAlertForOrdinaryMoves() {
        assertTrue(InvestmentFallAlerts.evaluate(DAY, bd("-5000"), bd("-0.50"), bd("-9000"), bd("-0.90"), List.of()).isEmpty());
        assertTrue(InvestmentFallAlerts.evaluate(DAY, null, null, null, null, null).isEmpty());
    }

    @Test
    void alertsAtPortfolioDayThreshold() {
        var a = InvestmentFallAlerts.evaluate(DAY, bd("-26000"), bd("-2.00"), null, null, List.of());
        assertTrue(a.isPresent());
        assertEquals(DAY, a.get().date());
    }

    @Test
    void alertsAtThreeDayThresholdEvenWhenTodayIsCalm() {
        var a = InvestmentFallAlerts.evaluate(DAY, bd("1000"), bd("0.10"), bd("-40000"), bd("-3.10"), List.of());
        assertTrue(a.isPresent());
        assertEquals(bd("-3.10"), a.get().threeDayPct());
    }

    @Test
    void alertsForSharpHoldingFallAndKeepsFallersInOneAlert() {
        var fallers = List.of(new InvestmentFallAlerts.Faller("Acme", bd("-6.20"), bd("-6200")));
        var a = InvestmentFallAlerts.evaluate(DAY, bd("-3000"), bd("-0.30"), null, null, fallers);
        assertTrue(a.isPresent());
        assertEquals(1, a.get().fallers().size());
    }

    @Test
    void justAboveThresholdsDoesNotAlert() {
        assertTrue(InvestmentFallAlerts.evaluate(DAY, bd("-19000"), bd("-1.99"), bd("-29000"), bd("-2.99"), List.of()).isEmpty());
    }
}
