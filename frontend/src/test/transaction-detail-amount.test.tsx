import { fireEvent, screen, waitFor } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { TransactionDetailDialog } from "@/components/finance/transaction-detail";
import { accounts, categories, txn } from "./fixtures";
import { renderWithQuery } from "./render";

function stub() {
  const calls: { url: string; method?: string; body: unknown }[] = [];
  vi.stubGlobal("fetch", vi.fn(async (url: string, init?: RequestInit) => {
    calls.push({ url, method: init?.method, body: init?.body ? JSON.parse(String(init.body)) : undefined });
    const payload = url.endsWith("/transactions/t1") && (!init?.method || init.method === "GET")
      ? { transaction: txn(), sources: [], history: [] }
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
    fireEvent.click(screen.getByRole("button", { name: /Edit amount/ }));
    const amount = screen.getByLabelText("Amount (₹)");
    expect(amount).toHaveValue("450");
    fireEvent.change(amount, { target: { value: "500" } });
    fireEvent.click(screen.getByRole("button", { name: "Save changes" }));
    await waitFor(() => expect(calls.some((c) => c.method === "PUT")).toBe(true));
    expect(calls.find((c) => c.method === "PUT")!.body).toMatchObject({ amount: "500" });
  });

  it("split transactions explain why the amount is locked", () => {
    stub();
    const split = txn({ splits: [{ id: "s1", amount: 450, note: null, category: { id: "groceries", name: "Groceries", path: "Groceries", color: "#22C55E", icon: "shopping-basket" } }] });
    renderWithQuery(<TransactionDetailDialog txn={split} categories={categories} accounts={accounts} onClose={() => undefined} />);
    fireEvent.click(screen.getByRole("button", { name: /Edit amount/ }));
    expect(screen.getByLabelText("Amount (₹)")).toBeDisabled();
    expect(screen.getByText(/Remove the split before changing the amount/)).toBeInTheDocument();
  });
});
