import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { filterSortItems, GroupCard } from "@/components/finance/wealth-parts";
import type { NetWorthGroup, NetWorthItem } from "@/types/api";

function item(i: number, overrides: Partial<NetWorthItem> = {}): NetWorthItem {
  return {
    kind: "HOLDING", id: `h${i}`, name: `Stock ${i}`, detail: "10 units, Groww",
    value: (30 - i) * 1000, invested: 5000, gain: i * 100, gainPct: i,
    source: "NSE/BSE close", estimated: false, asOf: null,
    dayChange: i, dayChangePct: i / 10, dayChangeOn: null,
    xirr: null, xirrEstimated: false, investingSince: null, ...overrides,
  };
}

function group(n: number): NetWorthGroup {
  const items = Array.from({ length: n }, (_, i) => item(i + 1));
  return {
    key: "STOCK", label: "Stocks & ETFs", value: items.reduce((a, i) => a + i.value, 0),
    invested: 5000 * n, gain: 1000, gainPct: 10, items,
    dayChange: null, dayChangePct: null, xirr: null, xirrCount: 0,
  };
}

describe("holdings pagination", () => {
  it("shows top 5 by value first, then 10 more at a time, then less", async () => {
    const user = userEvent.setup();
    render(<GroupCard g={group(29)} onAction={() => {}} />);
    expect(screen.getByText("Showing 5 of 29")).toBeInTheDocument();
    expect(screen.getByText("Stock 1")).toBeInTheDocument();
    expect(screen.queryByText("Stock 6")).not.toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: /Show 10 more/ }));
    expect(screen.getByText("Showing 15 of 29")).toBeInTheDocument();
    expect(screen.getByText("Stock 15")).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: /Show 10 more/ }));
    await user.click(screen.getByRole("button", { name: /Show 4 more/ }));
    expect(screen.getByText("Showing 29 of 29")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /Show .* more/ })).not.toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: /Show less/ }));
    expect(screen.getByText("Showing 5 of 29")).toBeInTheDocument();
  });

  it("small groups show everything with no toggle", () => {
    render(<GroupCard g={group(3)} onAction={() => {}} />);
    expect(screen.getByText("Stock 3")).toBeInTheDocument();
    expect(screen.queryByText(/Showing/)).not.toBeInTheDocument();
  });

  it("search shows all matches and hides groups with none", () => {
    const g = group(29);
    g.items[27] = item(28, { name: "BSE LIMITED" });
    const { rerender } = render(<GroupCard g={g} query="bse" onAction={() => {}} />);
    expect(screen.getByText("BSE LIMITED")).toBeInTheDocument();
    expect(screen.getByText(/1 match in Stocks & ETFs/)).toBeInTheDocument();
    expect(screen.queryByText(/Showing/)).not.toBeInTheDocument();

    rerender(<GroupCard g={g} query="zzzz" onAction={() => {}} />);
    expect(screen.queryByText("Stocks & ETFs")).not.toBeInTheDocument();
  });

  it("sorts by gain %, name and 1D change with nulls last", () => {
    const items = [
      item(1, { name: "Beta", gainPct: 5, dayChangePct: null }),
      item(2, { name: "Alpha", gainPct: 50, dayChangePct: -2 }),
      item(3, { name: "Gamma", gainPct: null, dayChangePct: 3 }),
    ];
    expect(filterSortItems(items, "", "gainPct").map((i) => i.name)).toEqual(["Alpha", "Beta", "Gamma"]);
    expect(filterSortItems(items, "", "name").map((i) => i.name)).toEqual(["Alpha", "Beta", "Gamma"]);
    expect(filterSortItems(items, "", "dayChange").map((i) => i.name)).toEqual(["Gamma", "Alpha", "Beta"]);
    expect(filterSortItems(items, "alp", "value").map((i) => i.name)).toEqual(["Alpha"]);
  });
});
