package com.expensetracker.networth;

import com.expensetracker.common.ApiException;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class LotTotalsTest {
    private static LotService.Row row(String date, LotService.Kind kind, String amount, String units) {
        return new LotService.Row(UUID.randomUUID(), LocalDate.parse(date), kind, new BigDecimal(amount),
                units == null ? null : new BigDecimal(units), null, "MANUAL", null);
    }
    @Test void saleRemovesOldestPurchaseCostRatherThanAverageCostOrProceeds() {
        var total = LotService.totalsFromRows(List.of(row("2024-01-01", LotService.Kind.BUY, "1000", "100"),
                row("2024-02-01", LotService.Kind.BUY, "2000", "100"), row("2024-03-01", LotService.Kind.SELL, "3000", "100")));
        assertEquals(0, total.units().compareTo(new BigDecimal("100")));
        assertEquals(0, total.cost().compareTo(new BigDecimal("2000")));
    }
    @Test void refusesOversoldOrUnknownUnitHistory() {
        assertThrows(ApiException.class, () -> LotService.totalsFromRows(List.of(row("2024-01-01", LotService.Kind.BUY, "1000", "10"),
                row("2024-02-01", LotService.Kind.SELL, "2000", "11"))));
        assertThrows(ApiException.class, () -> LotService.totalsFromRows(List.of(row("2024-01-01", LotService.Kind.BUY, "1000", null),
                row("2024-02-01", LotService.Kind.SELL, "2000", "5"))));
    }
    @Test void buyOnlyHistoryCanKeepUnknownUnits() {
        var total = LotService.totalsFromRows(List.of(row("2024-01-01", LotService.Kind.BUY, "1000", null)));
        assertNull(total.units());
        assertEquals(0, total.cost().compareTo(new BigDecimal("1000")));
    }
}
