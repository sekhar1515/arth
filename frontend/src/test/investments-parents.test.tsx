import { screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import InvestmentsPage from "@/app/(app)/investments/page";
import type { Holding, NetWorthSummary } from "@/types/api";
import { renderWithQuery } from "./render";

// Whose tab is open comes from the URL (?owner=PARENTS); the mock lets each test set it.
let ownerParam: string | null = null;
const replace = vi.fn();
vi.mock("next/navigation", () => ({
  useSearchParams: () => new URLSearchParams(ownerParam ? { owner: ownerParam } : {}),
  useRouter: () => ({ replace }),
  usePathname: () => "/investments",
}));

function holding(overrides: Partial<Holding>): Holding {
  return {
    id: "h1", assetClass: "MUTUAL_FUND", assetClassLabel: "Mutual funds", name: "Fund", symbol: null, isin: null,
    schemeCode: "123", folio: null, platform: "Groww", allocation: "EQUITY", valuationMethod: "MARKET_PRICE",
    units: 100, investedAmount: 90000, currentPrice: 1000, manualValue: null, interestRate: null,
    compoundingPerYear: null, startDate: null, maturityDate: null, priceAsOf: null, accruedInterest: null,
    interestAccruedTo: null, priceSource: "AMFI", value: 100000, gain: 10000, gainPct: 11.11, estimated: false,
    basis: "", notes: null, archived: false, version: 0, owner: "SELF", ...overrides,
  };
}

function portfolio(name: string, value: number, invested: number): NetWorthSummary {
  return {
    netWorth: value, assets: value, liabilities: 0, investedInHoldings: invested, holdingsValue: value,
    holdingsGain: value - invested, holdingsGainPct: 11.11,
    assetGroups: [{
      key: "MUTUAL_FUND", label: "Mutual funds", value, invested, gain: value - invested, gainPct: 11.11,
      dayChange: null, dayChangePct: null, xirr: null, xirrCount: 0,
      items: [{
        kind: "HOLDING", id: name === "Parents Fund" ? "hp" : "hs", name, detail: "100 units, Groww", value,
        invested, gain: value - invested, gainPct: 11.11, source: "AMFI NAV", estimated: false, asOf: null,
        dayChange: null, dayChangePct: null, dayChangeOn: null, xirr: null, xirrEstimated: false, investingSince: null,
      }],
    }],
    liabilityGroups: [], allocation: [], change30d: null, changeYtd: null, estimatedCount: 0, pricesNote: "",
    holdingsDayChange: null, holdingsDayChangePct: null, sincePrevious: null, sinceStart: null,
    holdingsXirr: null, holdingsXirrCount: 0, holdingsCount: 1,
  };
}

function mockApi() {
  return vi.spyOn(globalThis, "fetch").mockImplementation(async (input) => {
    const url = String(input);
    const body =
      url.includes("/networth/portfolio/history") ? []
      : url.includes("/networth/portfolio") && url.includes("owner=PARENTS") ? portfolio("Parents Fund", 200000, 180000)
      : url.includes("/networth/portfolio") ? portfolio("My Fund", 100000, 90000)
      : url.includes("/networth/holdings") ? [
          holding({ id: "hs", name: "My Fund", owner: "SELF" }),
          holding({ id: "hp", name: "Parents Fund", owner: "PARENTS", value: 200000, investedAmount: 180000 }),
        ]
      : url.includes("/networth/plans") ? []
      : url.includes("/networth/prices/refresh-status") ? {
          allowed: true, window: "AFTER_CLOSE", nextAllowedAt: null, reason: null,
          latestNavDate: "2026-12-22", latestCloseDate: "2026-12-22",
        }
      : {};
    return new Response(JSON.stringify(body), { status: 200, headers: { "Content-Type": "application/json" } });
  });
}

describe("parents' investments tab", () => {
  afterEach(() => { vi.restoreAllMocks(); replace.mockClear(); ownerParam = null; });

  it("opens on Parents from the URL and shows only their holdings and totals", async () => {
    ownerParam = "PARENTS";
    mockApi();
    renderWithQuery(<InvestmentsPage />);
    expect(await screen.findByRole("tab", { name: /Parents' investments/ })).toHaveAttribute("aria-selected", "true");
    expect((await screen.findAllByText("Parents Fund")).length).toBeGreaterThan(0);
    expect(screen.queryByText("My Fund")).not.toBeInTheDocument();
    expect(screen.getByText(/They put in/)).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "What they hold" })).toBeInTheDocument();
    expect(screen.getByText(/not counted in your net worth/)).toBeInTheDocument();
  });

  it("switching tabs writes the owner to the URL so refresh stays put", async () => {
    mockApi();
    renderWithQuery(<InvestmentsPage />);
    expect((await screen.findAllByText("My Fund")).length).toBeGreaterThan(0);
    await userEvent.click(screen.getByRole("tab", { name: /Parents' investments/ }));
    await waitFor(() => expect(replace).toHaveBeenCalledWith("/investments?owner=PARENTS", { scroll: false }));
  });
});
