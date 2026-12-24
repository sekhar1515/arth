import { describe, expect, it } from "vitest";
import { suggestCategoryStyles } from "@/components/finance/category-icon-suggestions";
import { CATEGORY_ICON_NAMES } from "@/components/finance/category-icon";

describe("suggestCategoryStyles", () => {
  it("suggests apple/cherry/banana for fruits", () => {
    const icons = suggestCategoryStyles("Fruits").map((x) => x.icon);
    expect(icons[0]).toBe("apple");
    expect(icons).toContain("cherry");
    expect(icons).toContain("banana");
  });

  it("suggests carrot green for vegetables and sabzi", () => {
    expect(suggestCategoryStyles("Vegetables")[0]).toMatchObject({ icon: "carrot", color: "#16A34A" });
    expect(suggestCategoryStyles("sabzi")[0].icon).toBe("carrot");
    expect(suggestCategoryStyles("Fresh sabzi & greens")[0].icon).toBe("carrot");
  });

  it("handles Indian household names", () => {
    expect(suggestCategoryStyles("Chai")[0].icon).toBe("coffee");
    expect(suggestCategoryStyles("Kirana store")[0].icon).toBe("shopping-basket");
    expect(suggestCategoryStyles("Pooja items")[0].icon).toBe("temple");
    expect(suggestCategoryStyles("Maid salary")[0].icon).toBe("sparkles");
    expect(suggestCategoryStyles("Mobile recharge")[0].icon).toBe("smartphone");
    expect(suggestCategoryStyles("OTT subscriptions")[0].icon).toBe("tv");
    expect(suggestCategoryStyles("Mithai")[0].icon).toBe("cake-slice");
    expect(suggestCategoryStyles("Petrol")[0].icon).toBe("fuel");
  });

  it("suggests gym and pet care icons", () => {
    expect(suggestCategoryStyles("Gym")[0].icon).toBe("dumbbell");
    expect(suggestCategoryStyles("Pet care")[0].icon).toBe("paw-print");
    expect(suggestCategoryStyles("Dog food").map((x) => x.icon)).toContain("dog");
  });

  it("gives colourful generic options for unknown names, not grey tag only", () => {
    const out = suggestCategoryStyles("Zxqwv thing");
    expect(out.length).toBeGreaterThanOrEqual(3);
    expect(out[0].icon).toBe("sparkles");
    expect(out.every((x) => x.color !== "#64748B")).toBe(true);
  });

  it("every suggested icon exists in the icon set, with a hex colour", () => {
    for (const name of ["Fruits", "Vegetables", "Chai", "Gym", "Pet care", "Rent", "SIP", "Salary", "unknown"]) {
      for (const style of suggestCategoryStyles(name)) {
        expect(CATEGORY_ICON_NAMES, `${name}: ${style.icon}`).toContain(style.icon);
        expect(style.color).toMatch(/^#[0-9A-F]{6}$/i);
      }
    }
  });
});

import { knownCategoryFor } from "@/components/finance/category-icon-suggestions";

describe("knownCategoryFor", () => {
  it("maps everyday items to their existing category", () => {
    expect(knownCategoryFor("milk")?.path).toBe("Groceries");
    expect(knownCategoryFor("Amul milk")?.path).toBe("Groceries");
    expect(knownCategoryFor("sabzi")?.path).toBe("Groceries > Vegetables");
    expect(knownCategoryFor("fruits")?.path).toBe("Groceries > Fruits");
    expect(knownCategoryFor("petrol")?.path).toBe("Fuel");
    expect(knownCategoryFor("haircut")?.path).toBe("Personal Care");
    expect(knownCategoryFor("mother dairy")?.path).toBe("Groceries");
    expect(knownCategoryFor("chatgpt")?.path).toBe("Subscriptions");
  });

  it("unknown things stay unknown", () => {
    expect(knownCategoryFor("qwerty zxcv")).toBeNull();
    expect(knownCategoryFor("")).toBeNull();
  });
});
