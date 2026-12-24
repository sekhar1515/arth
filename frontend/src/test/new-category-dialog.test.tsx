import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { NewCategoryDialog } from "@/components/finance/dialogs";
import { renderWithQuery } from "./render";
import type { Category } from "@/types/api";

const groceries: Category = {
  id: "g1", name: "Groceries", path: "Groceries", parentId: null, kind: "EXPENSE", group: "Essentials",
  icon: "shopping-basket", color: "#0F766E", archived: false, systemDefault: true, investment: false, children: [],
};

describe("NewCategoryDialog icon suggestions", () => {
  it("auto-suggests a catchy icon as you type, including for subcategories", async () => {
    const user = userEvent.setup();
    renderWithQuery(<NewCategoryDialog categories={[groceries]} kind="EXPENSE" open onOpenChange={() => {}} />);

    await user.type(screen.getByLabelText("Name"), "Fruits");
    expect(screen.getByText(/Suggested for “Fruits”/)).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Use Apple red" })).toHaveAttribute("aria-pressed", "true");
    expect(screen.getByRole("button", { name: "Use Cherry" })).toBeInTheDocument();

    // Subcategories keep the picker (fruits/veg live under Groceries).
    await user.selectOptions(screen.getByLabelText("Inside"), "g1");
    expect(screen.getByRole("button", { name: "Use Banana yellow" })).toBeInTheDocument();
  });

  it("manual pick wins over later typing", async () => {
    const user = userEvent.setup();
    renderWithQuery(<NewCategoryDialog categories={[groceries]} kind="EXPENSE" open onOpenChange={() => {}} />);
    await user.type(screen.getByLabelText("Name"), "Vegetables");
    expect(screen.getByRole("button", { name: "Use Carrot green" })).toHaveAttribute("aria-pressed", "true");
    await user.click(screen.getByRole("button", { name: "Use Fresh salad" }));
    await user.type(screen.getByLabelText("Name"), " weekly");
    expect(screen.getByRole("button", { name: "Use Fresh salad" })).toHaveAttribute("aria-pressed", "true");
  });
});

describe("NewCategoryDialog known items", () => {
  it("typing milk offers the existing Groceries category instead of creating one", async () => {
    const user = userEvent.setup();
    const onCreated = vi.fn();
    renderWithQuery(<NewCategoryDialog categories={[groceries]} kind="EXPENSE" open onOpenChange={() => {}} onCreated={onCreated} />);
    await user.type(screen.getByLabelText("Name"), "Milk");
    expect(screen.getByText(/usually goes under/)).toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: "Use Groceries" }));
    expect(onCreated).toHaveBeenCalledWith(expect.objectContaining({ id: "g1", name: "Groceries" }));
  });
});
