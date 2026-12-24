import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { NetWorthMoves, type Move } from "@/components/finance/networth-moves";

// 40 days of history: enough that the expanded table also paginates, which is
// what used to put "Show earlier days" right next to "Show last 3 days".
const daily: Move[] = Array.from({ length: 40 }, (_, i) => {
  const d = new Date(Date.UTC(2026, 11, 24 - i));
  return { key: d.toISOString().slice(0, 10), netWorth: 100000 - i * 100, change: i % 2 ? -100 : 100, pct: 0.1 };
});

describe("NetWorthMoves toggle", () => {
  it("shows only one toggle label per state, never both side by side", async () => {
    const user = userEvent.setup();
    render(<NetWorthMoves daily={daily} monthly={[]} />);

    expect(screen.getByRole("button", { name: /Show earlier days/ })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /Show last 3 days/ })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /Show more days/ })).not.toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: /Show earlier days/ }));
    expect(screen.getByRole("button", { name: /Show last 3 days/ })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /Show earlier days/ })).not.toBeInTheDocument();
    // Pagination is distinctly labelled and spaced, not a second "earlier days".
    expect(screen.getByRole("button", { name: /Show more days \(9 more\)/ })).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: /Show last 3 days/ }));
    expect(screen.getByRole("button", { name: /Show earlier days/ })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /Show last 3 days/ })).not.toBeInTheDocument();
  });
});
