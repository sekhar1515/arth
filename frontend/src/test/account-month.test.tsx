import { fireEvent, screen, waitFor } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { AccountMonthDialog } from "@/components/finance/account-month-dialog";
import { txn } from "./fixtures";
import { renderWithQuery } from "./render";

vi.mock("next/navigation", () => ({ usePathname: () => "/accounts", useRouter: () => ({ push: vi.fn() }) }));

describe("account month view", () => {
  afterEach(() => { vi.useRealTimers(); vi.unstubAllGlobals(); });

  it("shows this month's transactions for the account, and moves to the previous month", async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true });
    vi.setSystemTime(new Date("2026-11-25T12:00:00+05:30"));
    const urls: string[] = [];
    vi.stubGlobal("fetch", vi.fn(async (url: string) => {
      urls.push(url);
      const body = url.startsWith("/api/transactions")
        ? { content: [txn({ id: "a", amount: 500, direction: "DEBIT" }), txn({ id: "b", amount: 2000, direction: "CREDIT" })], page: 0, size: 200, totalElements: 2, totalPages: 1 }
        : [];
      return new Response(JSON.stringify(body), { status: 200, headers: { "Content-Type": "application/json" } });
    }));
    renderWithQuery(<AccountMonthDialog accountId="acc-1" name="HDFC Savings" onClose={() => undefined} />);
    expect(await screen.findByText("November 2026")).toBeInTheDocument();
    await waitFor(() => expect(urls.some((u) => u.includes("accountId=acc-1") && u.includes("from=2026-11-01") && u.includes("to=2026-11-25"))).toBe(true));
    expect(await screen.findByText("₹500")).toBeInTheDocument();
    expect(screen.getByText("₹2,000")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Next month" })).toBeDisabled();

    fireEvent.click(screen.getByRole("button", { name: "Previous month" }));
    expect(await screen.findByText("October 2026")).toBeInTheDocument();
    await waitFor(() => expect(urls.some((u) => u.includes("from=2026-10-01") && u.includes("to=2026-10-31"))).toBe(true));
  });
});

describe("account month list", () => {
  it("shows the amount in red for money out and green for money in, with no Account column", async () => {
    const { TransactionTable } = await import("@/components/finance/transaction-list");
    const { render } = await import("@testing-library/react");
    render(<TransactionTable accountView onOpen={() => undefined}
      rows={[txn({ id: "d", amount: 500, direction: "DEBIT" }), txn({ id: "c", amount: 2000, direction: "CREDIT" })]} />);
    expect(screen.queryByRole("columnheader", { name: "Account" })).toBeNull();
    expect(screen.getByText("−₹500")).toHaveClass("text-out");
    expect(screen.getByText("+₹2,000")).toHaveClass("text-in");
  });
});

describe("add transaction from statement", () => {
  const icici = { id: "acc-1", name: "Icici Bank", type: "BANK", institution: "ICICI", last4: null, openingBalance: 0, openingDate: null, balance: 0, transactionCount: 0, archived: false, balanceSource: "COMPUTED_FROM_TRANSACTIONS" };
  const other = { ...icici, id: "acc-0", name: "Other Bank" };

  function stubApi(posts: unknown[]) {
    let saved = false;
    vi.stubGlobal("fetch", vi.fn(async (url: string, init?: RequestInit) => {
      const json = (body: unknown) => new Response(JSON.stringify(body), { status: 200, headers: { "Content-Type": "application/json" } });
      if (url.startsWith("/api/transactions") && init?.method === "POST") {
        saved = true;
        posts.push(JSON.parse(String(init.body)));
        return json(txn({ id: "new", amount: 777 }));
      }
      if (url.startsWith("/api/transactions")) {
        const content = saved ? [txn({ id: "new", amount: 777 }), txn({ id: "a", amount: 500 })] : [txn({ id: "a", amount: 500 })];
        return json({ content, page: 0, size: 200, totalElements: content.length, totalPages: 1 });
      }
      if (url.startsWith("/api/accounts")) return json([other, icici]);
      if (url.startsWith("/api/categories/usage")) return json({ categories: [], uncategorised: 0 });
      if (url.startsWith("/api/preferences")) return json({ defaultUpiApp: null });
      return json([]);
    }));
  }

  it("button opens Add with this account and today preselected; saving refreshes the statement", async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true });
    vi.setSystemTime(new Date("2026-12-26T12:00:00+05:30"));
    localStorage.clear();
    const posts: unknown[] = [];
    stubApi(posts);
    renderWithQuery(<AccountMonthDialog accountId="acc-1" name="Icici Bank" onClose={() => undefined} />);
    expect(await screen.findByText("December 2026")).toBeInTheDocument();

    fireEvent.click(await screen.findByRole("button", { name: /Add transaction/ }));
    expect(await screen.findByText("Add a transaction")).toBeInTheDocument();
    // Statement account wins over the first-bank default; current month defaults to today, Money out.
    expect(screen.getByLabelText("Account")).toHaveValue("acc-1");
    expect(screen.getByLabelText("Date")).toHaveValue("2026-12-26");
    expect(screen.getByRole("radio", { name: "Money out" })).toHaveAttribute("aria-checked", "true");
    expect(screen.getByLabelText("Paid with")).toHaveValue("UPI");

    fireEvent.change(screen.getByLabelText("Amount (₹)"), { target: { value: "777" } });
    fireEvent.click(screen.getByRole("button", { name: "Add expense" }));

    // Back in the statement (still open), list + Money out refreshed via invalidation.
    await waitFor(() => expect(screen.queryByText("Add a transaction")).not.toBeInTheDocument());
    expect(screen.getByText("December 2026")).toBeInTheDocument();
    expect(await screen.findByText("₹1,277")).toBeInTheDocument();
    expect(posts).toHaveLength(1);
    expect(posts[0]).toMatchObject({ accountId: "acc-1", date: "2026-12-26", direction: "DEBIT" });
  });

  it("past month defaults the date to that month's last day", async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true });
    vi.setSystemTime(new Date("2026-12-26T12:00:00+05:30"));
    localStorage.clear();
    stubApi([]);
    renderWithQuery(<AccountMonthDialog accountId="acc-1" name="Icici Bank" onClose={() => undefined} />);
    expect(await screen.findByText("December 2026")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Previous month" }));
    expect(await screen.findByText("November 2026")).toBeInTheDocument();
    fireEvent.click(await screen.findByRole("button", { name: /Add transaction/ }));
    expect(await screen.findByText("Add a transaction")).toBeInTheDocument();
    expect(screen.getByLabelText("Account")).toHaveValue("acc-1");
    expect(screen.getByLabelText("Date")).toHaveValue("2026-11-30");
  });

  it("statementEntryDate covers current, past and future months", async () => {
    const { statementEntryDate } = await import("@/components/finance/account-month-dialog");
    expect(statementEntryDate("2026-12", "2026-12-26")).toBe("2026-12-26");
    expect(statementEntryDate("2026-11", "2026-12-26")).toBe("2026-11-30");
    expect(statementEntryDate("2027-01", "2026-12-26")).toBe("2027-01-01");
  });
});
