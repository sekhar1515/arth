import { render, screen } from "@testing-library/react";
import { Insights, MoneyFlow, PaymentApps } from "@/components/finance/dashboard-parts";
import { Panel } from "@/components/ui/states";
import { summary } from "./fixtures";
import type { DashboardSummary } from "@/types/api";

describe("dashboard cards are clickable", () => {
  it("money-flow legend links to the section each segment summarises", () => {
    render(<MoneyFlow s={{ ...summary, invested: 10000 }} />);
    expect(screen.getByRole("link", { name: /Rent/ })).toHaveAttribute("href", "/transactions?categoryId=rent");
    expect(screen.getByRole("link", { name: /Not categorised yet/ })).toHaveAttribute("href", "/review");
    expect(screen.getByRole("link", { name: /Invested/ })).toHaveAttribute("href", "/investments");
  });

  it("every insight links somewhere sensible", () => {
    render(<Insights items={([
      { type: "NEEDS_REVIEW", tone: "action", message: "1 waiting" },
      { type: "INVESTED", tone: "positive", message: "Invested some" },
      { type: "SPENT", tone: "neutral", message: "Spent some" },
      { type: "TOP_CATEGORY", tone: "neutral", message: "Rent is top" },
    ] as DashboardSummary["insights"])} />);
    expect(screen.getByRole("link", { name: /1 waiting/ })).toHaveAttribute("href", "/review");
    expect(screen.getByRole("link", { name: /Invested some/ })).toHaveAttribute("href", "/investments");
    expect(screen.getByRole("link", { name: /Spent some/ })).toHaveAttribute("href", "/transactions");
    expect(screen.getByRole("link", { name: /Rent is top/ })).toHaveAttribute("href", "/categories");
  });

  it("payment-app rows and panel titles link out", () => {
    render(<>
      <Panel title="Balance across accounts" href="/accounts"><p>body</p></Panel>
      <PaymentApps rows={[{ method: "UPI", provider: "PhonePe", amount: 5000, count: 3 }]} />
    </>);
    expect(screen.getByRole("link", { name: /Balance across accounts/ })).toHaveAttribute("href", "/accounts");
    expect(screen.getByRole("link", { name: /PhonePe/ })).toHaveAttribute("href", "/transactions?provider=PhonePe");
  });
});
