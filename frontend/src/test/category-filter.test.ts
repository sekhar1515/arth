import { describe, expect, it } from "vitest";
import { categoryFilterGroups } from "@/lib/category-filter";
import { categories } from "./fixtures";

describe("category filter options", () => {
  it("shows only categories with transactions, children grouped, parent count includes children", () => {
    const { groups } = categoryFilterGroups(categories, [
      { categoryId: "delivery", count: 14 },
      { categoryId: "groceries", count: 42 },
    ]);
    // Salary has no transactions: not offered. Food & Dining appears via its used child.
    expect(groups.map((g) => g.parent.name)).toEqual(["Food & Dining", "Groceries"]);
    expect(groups[0].children.map((c) => c.name)).toEqual(["Food Delivery"]);
    expect(groups[0].parentCount).toBe(14);
    expect(groups[1].parentCount).toBe(42);
  });

  it("keeps a deep-linked selected category visible before usage loads", () => {
    const { groups } = categoryFilterGroups(categories, [], "salary");
    expect(groups.map((g) => g.parent.name)).toEqual(["Salary"]);
  });
});
