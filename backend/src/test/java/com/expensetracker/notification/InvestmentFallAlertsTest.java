package com.expensetracker.notification;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import com.expensetracker.networth.HoldingOwner;
import com.expensetracker.networth.NetWorthService;
import com.expensetracker.networth.PortfolioHistoryService;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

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
    private static NetWorthService.Item holding(UUID id, String pct, LocalDate date) {
        return new NetWorthService.Item("HOLDING", id, "Example", "", bd("95"), bd("100"), bd("-5"), bd("-5"),
                "NSE/BSE close", false, null, bd("-5"), pct == null ? null : bd(pct), date, null, false, null);
    }

    @Test
    void holdingThresholdRequiresKnownDateAndPreciseFivePercentDrop() {
        assertTrue(InvestmentFallAlerts.isHoldingFall(holding(UUID.randomUUID(), "-5.000000", DAY)));
        assertTrue(InvestmentFallAlerts.isHoldingFall(holding(UUID.randomUUID(), "-5.001", DAY)));
        assertFalse(InvestmentFallAlerts.isHoldingFall(holding(UUID.randomUUID(), "-4.999000", DAY)));
        assertFalse(InvestmentFallAlerts.isHoldingFall(holding(UUID.randomUUID(), "-9", null)));
        assertFalse(InvestmentFallAlerts.isHoldingFall(holding(UUID.randomUUID(), null, DAY)));
    }

    @Test
    void alertsEveryQualifyingHoldingWithItsOwnDateAndDailyDedupeKey() {
        UUID user = UUID.randomUUID(), first = UUID.randomUUID(), second = UUID.randomUUID();
        var oldDate = DAY.minusDays(1);
        var firstItem = holding(first, "-5.0", DAY);
        var secondItem = holding(second, "-6.0", oldDate);
        var group = new NetWorthService.Group("STOCK", "Stocks", bd("190"), bd("200"), bd("-10"), bd("-5"),
                List.of(firstItem, secondItem), null, null, null, 0, false);
        var self = mock(NetWorthService.Summary.class);
        when(self.holdingsCount()).thenReturn(2);
        when(self.assetGroups()).thenReturn(List.of(group));
        when(self.holdingsValue()).thenReturn(bd("190"));
        when(self.investedInHoldings()).thenReturn(bd("200"));
        when(self.holdingsGain()).thenReturn(bd("-10"));
        when(self.holdingsDayChange()).thenReturn(bd("-10"));
        when(self.holdingsDayChangePct()).thenReturn(bd("-5"));
        var parents = mock(NetWorthService.Summary.class);
        var netWorth = mock(NetWorthService.class);
        when(netWorth.portfolio(user, HoldingOwner.SELF)).thenReturn(self);
        when(netWorth.portfolio(user, HoldingOwner.PARENTS)).thenReturn(parents);
        var history = mock(PortfolioHistoryService.class);
        when(history.history(user, HoldingOwner.SELF, 1)).thenReturn(List.of());
        var notifications = mock(NotificationService.class);
        when(notifications.notify(eq(user), eq(NotificationService.Topic.INVESTMENT), eq("HOLDING_FALL"),
                anyString(), anyString(), anyString(), anyString(), anyString())).thenReturn(true);
        var clock = Clock.fixed(Instant.parse("2026-12-23T08:00:00Z"), ZoneOffset.UTC);
        assertEquals(2, new InvestmentFallAlerts(netWorth, history, notifications, clock).check(user));
        verify(notifications).notify(eq(user), eq(NotificationService.Topic.INVESTMENT), eq("HOLDING_FALL"),
                eq("WARNING"), anyString(), contains("Latest price date: " + DAY), eq("/investments"), eq("holding-fall:SELF:" + first + ":" + DAY));
        verify(notifications).notify(eq(user), eq(NotificationService.Topic.INVESTMENT), eq("HOLDING_FALL"),
                eq("WARNING"), anyString(), contains("Latest price date: " + oldDate), eq("/investments"), eq("holding-fall:SELF:" + second + ":" + DAY));
        verify(notifications, never()).notify(eq(user), eq(NotificationService.Topic.INVESTMENT), eq("INVESTMENT_FALL"),
                anyString(), anyString(), anyString(), anyString(), anyString());
    }
}
