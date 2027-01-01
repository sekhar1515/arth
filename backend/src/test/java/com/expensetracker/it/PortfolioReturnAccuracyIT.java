package com.expensetracker.it;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class PortfolioReturnAccuracyIT extends IntegrationTestBase {
    @Test void partialSaleUsesFifoAndOversoldUpdateRollsBack() throws Exception {
        Session s = register();
        LocalDate today = LocalDate.now(com.expensetracker.common.TimeConfig.IST);
        String id = postJson(s, "/api/networth/holdings", Map.of("assetClass", "STOCK", "name", "Stock", "units", "1", "currentPrice", "100"), 201).get("id").asText();
        JsonNode lots = postJson(s, "/api/networth/holdings/" + id + "/lots", Map.of("setTotals", true, "lots", List.of(
                Map.of("date", today.minusYears(3).toString(), "kind", "BUY", "amount", "1000", "units", "100"),
                Map.of("date", today.minusYears(2).toString(), "kind", "BUY", "amount", "2000", "units", "100"),
                Map.of("date", today.minusYears(1).toString(), "kind", "SELL", "amount", "3000", "units", "100"))), 200);
        assertTrue(lots.get("xirrEstimated").asBoolean());
        JsonNode h = getJson(s, "/api/networth/holdings").get(0);
        assertEquals(0, h.get("units").decimalValue().compareTo(new java.math.BigDecimal("100")));
        assertEquals(0, h.get("investedAmount").decimalValue().compareTo(new java.math.BigDecimal("2000")));
        postJson(s, "/api/networth/holdings/" + id + "/lots", Map.of("setTotals", true, "lots", List.of(
                Map.of("date", today.toString(), "kind", "SELL", "amount", "20000", "units", "101"))), 400);
        assertEquals(3, getJson(s, "/api/networth/holdings/" + id + "/lots").get("lots").size(), "invalid sale was rolled back");
    }

    @Test void missingPriceAndIncompleteSaleHistoryAreNotPresentedAsExact() throws Exception {
        Session s = register();
        LocalDate today = LocalDate.now(com.expensetracker.common.TimeConfig.IST);
        String id = postJson(s, "/api/networth/holdings", Map.of("assetClass", "STOCK", "name", "Unpriced", "units", "10", "investedAmount", "1000"), 201).get("id").asText();
        JsonNode view = postJson(s, "/api/networth/holdings/" + id + "/lots", Map.of("setTotals", false, "lots", List.of(
                Map.of("date", today.minusYears(2).toString(), "kind", "BUY", "amount", "1000"),
                Map.of("date", today.minusYears(1).toString(), "kind", "SELL", "amount", "200", "units", "1"))), 200);
        assertTrue(view.get("xirr").isNull(), "an invested-cost fallback is not a price");
        assertTrue(view.get("lots").get(0).get("gain").isNull());
        assertEquals(0, view.get("years").size());
        assertTrue(view.get("coverageNote").asText().contains("cannot be matched"));
    }
}
