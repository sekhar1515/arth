"use client";

import { ChevronDown, ChevronRight, Search } from "lucide-react";
import { useMemo, useState } from "react";
import type { Category, CategoryKind } from "@/types/api";
import { cn } from "@/lib/utils";
import { CategoryIcon } from "./category-icon";

/**
 * Two-level chip picker. Tap a parent to select it; parents with subcategories reveal them in a second row.
 * Number keys 1–9 pick the first nine visible parents when `hotkeys` is on.
 */
export function CategoryPicker({
  categories, kind, value, onChange, suggestedId, compact, usage,
}: {
  categories: Category[];
  kind: CategoryKind | "ANY";
  value: string | null;
  onChange: (id: string) => void;
  suggestedId?: string | null;
  compact?: boolean;
  /** Transaction counts per category; most-used shown first, rest behind "More". */
  usage?: { categoryId: string; count: number }[];
}) {
  const parents = useMemo(() => categories.filter((c) => !c.archived && (kind === "ANY" || c.kind === kind)), [categories, kind]);
  const parentOf = (id: string | null) => parents.find((p) => p.id === id || p.children.some((ch) => ch.id === id)) ?? null;
  const [expanded, setExpanded] = useState<string | null>(() => parentOf(value ?? suggestedId ?? null)?.id ?? null);
  const [showAll, setShowAll] = useState(false);
  const [query, setQuery] = useState("");
  const open = parents.find((p) => p.id === expanded);

  // Most-used first (parent count includes children); suggested/selected pinned
  // first. Only the top few show by default — the full tree is one tap away,
  // not dumped as 25 chips.
  const ordered = useMemo(() => {
    const counts = new Map((usage ?? []).map((u) => [u.categoryId, u.count]));
    const score = (p: Category) => (counts.get(p.id) ?? 0) + p.children.reduce((n, c) => n + (counts.get(c.id) ?? 0), 0);
    const pinned = parentOf(suggestedId ?? value);
    return [...parents].sort((a, b) =>
      (b.id === pinned?.id ? 1 : 0) - (a.id === pinned?.id ? 1 : 0) || score(b) - score(a));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [parents, usage, suggestedId, value]);
  const q = query.trim().toLowerCase();
  const visible = q
    ? ordered.filter((p) => p.name.toLowerCase().includes(q) || p.children.some((c) => c.name.toLowerCase().includes(q)))
    : showAll ? ordered : ordered.slice(0, 8);

  return (
    <div>
      <div className={cn("flex flex-wrap gap-1.5", compact && "max-h-40 overflow-y-auto")} role="listbox" aria-label="Category">
        {visible.map((p, i) => {
          const selected = value === p.id || p.children.some((c) => c.id === value);
          return (
            <button
              key={p.id}
              type="button"
              role="option"
              aria-selected={selected}
              onClick={() => {
                onChange(p.id);
                setExpanded(p.children.length ? p.id : null);
              }}
              className={cn(
                "inline-flex items-center gap-1.5 rounded-full border py-1 pl-1 pr-3 text-[13px] font-medium transition-colors",
                selected ? "border-peacock bg-peacock text-white dark:text-[#06201f]" : "border-line bg-surface text-ink hover:border-peacock-2/60",
                !selected && suggestedId && (suggestedId === p.id || p.children.some((c) => c.id === suggestedId)) && "border-peacock-2 border-dashed",
              )}
            >
              <CategoryIcon icon={p.icon} color={selected ? "#ffffff" : p.color} size="sm" className={cn("size-6 rounded-full", selected && "!bg-white/20")} />
              {p.name}
              {p.children.length > 0 && <ChevronRight className={cn("size-3 opacity-60 transition-transform", expanded === p.id && "rotate-90")} />}
              {i < 9 && !compact && <kbd className="sr-only">{i + 1}</kbd>}
            </button>
          );
        })}
      </div>
      {ordered.length > 8 && !showAll && !q && (
        <button type="button" onClick={() => setShowAll(true)}
          className="mt-2 inline-flex items-center gap-1 text-[13px] font-semibold text-peacock-2 hover:underline">
          More categories <ChevronDown className="size-3.5" aria-hidden />
        </button>
      )}
      {(showAll || q) && ordered.length > 8 && (
        <div className="relative mt-2">
          <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-ink-3" aria-hidden />
          <input value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Search categories"
            aria-label="Search categories"
            className="h-10 w-full rounded-xl border border-line bg-surface pl-9 pr-3 text-sm outline-none focus:border-peacock-2" />
        </div>
      )}
      {q && visible.length === 0 && <p className="mt-2 text-sm text-ink-2">No category matches “{query}”.</p>}
      {open && open.children.filter((c) => !c.archived).length > 0 && (
        <div className="mt-2 flex flex-wrap gap-1.5 rounded-2xl bg-surface-2 p-2" aria-label={`${open.name} subcategories`}>
          {open.children.filter((c) => !c.archived).map((c) => (
            <button
              key={c.id}
              type="button"
              onClick={() => onChange(c.id)}
              aria-pressed={value === c.id}
              className={cn(
                "inline-flex items-center gap-1.5 rounded-full py-1 pl-1 pr-3 text-[13px] font-medium",
                value === c.id ? "bg-peacock text-white dark:text-[#06201f]" : "bg-surface text-ink-2 hover:text-ink",
                value !== c.id && suggestedId === c.id && "ring-1 ring-dashed ring-peacock-2",
              )}
            >
              <CategoryIcon icon={c.icon ?? open.icon} color={value === c.id ? "#ffffff" : c.color ?? open.color} size="sm" className={cn("size-6 rounded-full", value === c.id && "!bg-white/20")} />
              {c.name}
            </button>
          ))}
        </div>
      )}
    </div>
  );
}

export function findCategory(tree: Category[], id: string | null | undefined): Category | null {
  if (!id) return null;
  for (const p of tree) {
    if (p.id === id) return p;
    const c = p.children.find((ch) => ch.id === id);
    if (c) return c;
  }
  return null;
}
