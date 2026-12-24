import type { Category } from "@/types/api";

export interface CategoryFilterGroup {
  parent: Category;
  children: Category[];
  /** Parent's own count plus its used children's — selecting the parent includes children. */
  parentCount: number;
}

/**
 * Categories worth offering in a transaction filter: only ones the user actually has
 * transactions in, children grouped under their parent. A selected category stays visible
 * even if usage has not loaded yet or it has since become empty (deep links).
 */
export function categoryFilterGroups(
  categories: Category[],
  usage: { categoryId: string; count: number }[],
  selectedId?: string,
): { groups: CategoryFilterGroup[]; counts: Map<string, number> } {
  const counts = new Map(usage.map((u) => [u.categoryId, u.count]));
  const groups = categories.flatMap((parent) => {
    const children = parent.children.filter((c) => counts.has(c.id) || selectedId === c.id);
    if (!counts.has(parent.id) && children.length === 0 && selectedId !== parent.id) return [];
    const parentCount = (counts.get(parent.id) ?? 0) + children.reduce((a, c) => a + (counts.get(c.id) ?? 0), 0);
    return [{ parent, children, parentCount }];
  });
  return { groups, counts };
}
