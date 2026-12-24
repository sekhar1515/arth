import { initials, inr, merchantName, percent, signed } from "@/lib/format";
import { presetRange } from "@/components/finance/date-range";
import { txn } from "./fixtures";

describe("money formatting", () => {
  it("uses Indian digit grouping", () => {
    expect(inr(24500)).toBe("₹24,500");
    expect(inr(1234567)).toBe("₹12,34,567");
    expect(inr(450.5, { paise: true })).toBe("₹450.50");
    expect(inr(null)).toBe("—");
  });

  it("signs amounts by direction", () => {
    expect(signed(450, "DEBIT")).toBe("−₹450");
    expect(signed(85000, "CREDIT")).toBe("+₹85,000");
    expect(signed(12.5, "DEBIT")).toBe("−₹12.50");
  });

  it("formats percents to two decimals with a + sign on positives", () => {
    expect(percent(12.3)).toBe("+12.30%");
    expect(percent(-3.456)).toBe("-3.46%");
    expect(percent(0)).toBe("0.00%");
    expect(percent(-0.001)).toBe("0.00%");
    expect(percent(null)).toBe("—");
  });

  it("names merchants, transfers and unknowns", () => {
    expect(merchantName(txn())).toBe("Swiggy");
    expect(merchantName(txn({ merchant: null, counterparty: null, kind: "TRANSFER", description: null }))).toBe("Transfer out");
    // No merchant, but Arth knows the note/category: never title it "Unknown".
    const temple = { id: "temple", name: "Temple & Pooja", path: "Temple & Pooja", color: "#EA580C", icon: "temple" };
    expect(merchantName(txn({ merchant: null, counterparty: null, description: null, notes: "Flowers and others", category: temple }))).toBe("Flowers and others");
    expect(merchantName(txn({ merchant: null, counterparty: null, description: null, notes: null, category: temple }))).toBe("Temple & Pooja");
    expect(merchantName(txn({ merchant: null, counterparty: null, description: null, notes: "  ", category: null }))).toBe("Transaction");
    expect(initials("Bharat Petroleum")).toBe("BP");
    expect(initials("Swiggy")).toBe("SW");
  });

  it("financial-year preset starts on 1 April", () => {
    expect(presetRange("year").from.endsWith("-04-01")).toBe(true);
    expect(presetRange("this-month").from.endsWith("-01")).toBe(true);
  });
});
