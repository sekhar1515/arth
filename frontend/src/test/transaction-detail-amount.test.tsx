import { fireEvent, screen, waitFor } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { TransactionDetailDialog } from "@/components/finance/transaction-detail";
import { accounts, categories, txn } from "./fixtures";
import { renderWithQuery } from "./render";

function stub(detailTxn = txn()) {
  const calls: { url: string; method?: string; body: unknown }[] = [];
  vi.stubGlobal("fetch", vi.fn(async (url: string, init?: RequestInit) => {
    calls.push({ url, method: init?.method, body: init?.body ? JSON.parse(String(init.body)) : undefined });
    const payload = url.endsWith("/transactions/t1") && (!init?.method || init.method === "GET")
      ? { transaction: detailTxn, sources: [], history: [] }
      : txn({ amount: 500 });
    return new Response(JSON.stringify(payload), { status: 200, headers: { "Content-Type": "application/json" } });
  }));
  return calls;
}

describe("editing a transaction amount", () => {
  afterEach(() => vi.unstubAllGlobals());

  it("amount is editable in the detail dialog and saves via update", async () => {
    const calls = stub();
    renderWithQuery(<TransactionDetailDialog txn={txn()} categories={categories} accounts={accounts} onClose={() => undefined} />);
    fireEvent.click(screen.getByRole("button", { name: "Edit" }));
    const amount = screen.getByLabelText("Amount (₹)");
    expect(amount).toHaveValue("450");
    fireEvent.change(amount, { target: { value: "500" } });
    fireEvent.click(screen.getByRole("button", { name: "Save changes" }));
    await waitFor(() => expect(calls.some((c) => c.method === "PUT")).toBe(true));
    expect(calls.find((c) => c.method === "PUT")!.body).toMatchObject({ amount: "500" });
  });

  it("shows a prominent Edit button and a tappable amount up top, not buried at the bottom", () => {
    stub();
    renderWithQuery(<TransactionDetailDialog txn={txn()} categories={categories} accounts={accounts} onClose={() => undefined} />);
    expect(screen.getByRole("button", { name: "Edit" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /Edit amount, note/ })).not.toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: /Edit transaction, amount/ }));
    expect(screen.getByLabelText("Amount (₹)")).toBeInTheDocument();
  });

  it("titles a merchant-less transaction by its note and offers Add merchant name", () => {
    const flowers = txn({ merchant: null, counterparty: null, description: null, notes: "Flowers and others", amount: 40,
      category: { id: "temple", name: "Temple & Pooja", path: "Temple & Pooja", color: "#EA580C", icon: "temple" } });
    stub(flowers);
    renderWithQuery(<TransactionDetailDialog txn={flowers} categories={categories} accounts={accounts} onClose={() => undefined} />);
    expect(screen.getByRole("heading", { name: "Flowers and others" })).toBeInTheDocument();
    expect(screen.queryByText("Unknown")).not.toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Edit" }));
    expect(screen.getByLabelText("Add merchant name")).toBeInTheDocument();
  });

  it("split transactions explain why the amount is locked", () => {
    stub();
    const split = txn({ splits: [{ id: "s1", amount: 450, note: null, category: { id: "groceries", name: "Groceries", path: "Groceries", color: "#22C55E", icon: "shopping-basket" } }] });
    renderWithQuery(<TransactionDetailDialog txn={split} categories={categories} accounts={accounts} onClose={() => undefined} />);
    fireEvent.click(screen.getByRole("button", { name: "Edit" }));
    expect(screen.getByLabelText("Amount (₹)")).toBeDisabled();
    expect(screen.getByText(/Remove the split before changing the amount/)).toBeInTheDocument();
  });
});
