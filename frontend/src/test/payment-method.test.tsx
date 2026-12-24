import { screen, waitFor } from "@testing-library/react";
import { api } from "@/lib/api";
import userEvent from "@testing-library/user-event";
import { ManualTransactionDialog } from "@/components/finance/dialogs";
import { CategoryPicker } from "@/components/finance/category-picker";
import { defaultMethodForAccount, isMethodLocked } from "@/lib/payment-method";
import { renderWithQuery } from "./render";
import { accounts, categories } from "./fixtures";
import type { Account, Category } from "@/types/api";

const bank: Account = { ...accounts[0], id: "sbi", name: "SBI Savings", type: "BANK" };
const card: Account = { ...accounts[0], id: "icici-cc", name: "ICICI Credit Card", type: "CREDIT_CARD" };
const cash: Account = { ...accounts[0], id: "cash", name: "Cash", type: "CASH" };

describe("payment method defaults", () => {
  it("defaults by account type and locks card/cash", () => {
    expect(defaultMethodForAccount("BANK")).toBe("UPI");
    expect(defaultMethodForAccount("WALLET")).toBe("UPI");
    expect(defaultMethodForAccount("CREDIT_CARD")).toBe("CARD");
    expect(defaultMethodForAccount("CASH")).toBe("CASH");
    expect(isMethodLocked("CREDIT_CARD")).toBe(false); // RuPay UPI option
    expect(isMethodLocked("BANK")).toBe(false);
  });

  it("bank defaults to UPI not Cash; card offers Card/RuPay-UPI; cash locked", async () => {
    const user = userEvent.setup();
    localStorage.clear();
    renderWithQuery(<ManualTransactionDialog accounts={[bank, card, cash]} categories={categories} open onOpenChange={() => {}} />);
    expect(screen.getByLabelText("Paid with")).toHaveValue("UPI");

    await user.selectOptions(screen.getByLabelText("Account"), "icici-cc");
    expect(screen.getByLabelText("Paid with")).toHaveValue("CARD");
    await user.selectOptions(screen.getByLabelText("Paid with"), "UPI:super.money");
    expect(screen.getByLabelText("Paid with")).toHaveValue("UPI:super.money");

    await user.selectOptions(screen.getByLabelText("Account"), "cash");
    expect(screen.getByText(/Cash — automatic/)).toBeInTheDocument();
  });

  it("manual method choice sticks when switching bank accounts", async () => {
    const user = userEvent.setup();
    localStorage.clear();
    const bank2: Account = { ...bank, id: "hdfc2", name: "HDFC Savings" };
    renderWithQuery(<ManualTransactionDialog accounts={[bank, bank2]} categories={categories} open onOpenChange={() => {}} />);
    await user.selectOptions(screen.getByLabelText("Paid with"), "NEFT");
    await user.selectOptions(screen.getByLabelText("Account"), "hdfc2");
    expect(screen.getByLabelText("Paid with")).toHaveValue("NEFT");
  });
});

describe("money in context", () => {
  it("income placeholder and bank default, not Milk/Cash", async () => {
    const user = userEvent.setup();
    localStorage.clear();
    renderWithQuery(<ManualTransactionDialog accounts={[cash, bank]} categories={categories} open onOpenChange={() => {}} />);
    await user.click(screen.getByRole("radio", { name: "Money in" }));
    expect(screen.getByLabelText("Received from")).toHaveAttribute("placeholder", "e.g. Employer, Tenant, Bank interest");
    expect(screen.getByLabelText("Account")).toHaveValue("sbi");
    expect(screen.getByLabelText("Received via")).toHaveValue("UPI");
  });
});

describe("default UPI app", () => {
  it("preselects the user's default app for bank UPI", async () => {
    localStorage.clear();
    const spy = vi.spyOn(api, "get").mockImplementation(async (path: string) =>
      path === "/preferences"
        ? { categorisationMode: "SEMI_AUTOMATIC", autoConfidenceThreshold: 0.8, currency: "INR", theme: "system", externalAiConsent: false, defaultUpiApp: "super.money" }
        : { categories: [], uncategorised: 0 });
    try {
      renderWithQuery(<ManualTransactionDialog accounts={[bank]} categories={categories} open onOpenChange={() => {}} />);
      await waitFor(() => expect(screen.getByLabelText("Paid with")).toHaveValue("UPI:super.money"));
    } finally {
      spy.mockRestore();
    }
  });
});

describe("category picker top-used", () => {
  const many: Category[] = Array.from({ length: 12 }, (_, i) => ({
    id: `c${i}`, parentId: null, name: `Cat ${i}`, path: `Cat ${i}`, kind: "EXPENSE" as const, group: "Other",
    icon: "tag", color: "#64748B", archived: false, systemDefault: true, investment: false, children: [],
  }));

  it("shows only top 8 by usage, rest behind More categories with search", async () => {
    const user = userEvent.setup();
    const usage = many.map((c, i) => ({ categoryId: c.id, count: i })); // Cat 11 most used
    renderWithQuery(<CategoryPicker categories={many} kind="EXPENSE" value={null} onChange={() => {}} usage={usage} />);
    expect(screen.getByRole("option", { name: /Cat 11/ })).toBeInTheDocument();
    expect(screen.queryByRole("option", { name: /Cat 0/ })).not.toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: /More categories/ }));
    expect(screen.getByRole("option", { name: /Cat 0/ })).toBeInTheDocument();
    await user.type(screen.getByLabelText("Search categories"), "Cat 3");
    expect(screen.getByRole("option", { name: /Cat 3/ })).toBeInTheDocument();
    expect(screen.queryByRole("option", { name: /Cat 11/ })).not.toBeInTheDocument();
  });
});
