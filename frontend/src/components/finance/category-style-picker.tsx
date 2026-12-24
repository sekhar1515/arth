"use client";

import { CATEGORY_ICON_NAMES, CategoryIcon } from "./category-icon";
import { suggestCategoryStyles, type CategoryStyleSuggestion } from "./category-icon-suggestions";

/**
 * Catchy style picker: name-based suggestions first (tap to apply icon +
 * colour together), then a colour input and the full icon grid for manual
 * control. Used for top-level categories and subcategories alike.
 */
export function CategoryStylePicker({ name, icon, color, onPick, onColor }: {
  name: string;
  icon: string;
  color: string;
  onPick: (style: CategoryStyleSuggestion) => void;
  onColor: (color: string) => void;
}) {
  const suggestions = suggestCategoryStyles(name);
  return (
    <div className="space-y-3">
      <div>
        <span className="mb-1.5 block text-[13px] font-semibold text-ink-2">
          {name.trim() ? `Suggested for “${name.trim()}”` : "Suggested for you"}
        </span>
        <div className="flex flex-wrap gap-2">
          {suggestions.map((style) => {
            const active = icon === style.icon && color.toLowerCase() === style.color.toLowerCase();
            return (
              <button key={`${style.icon}:${style.color}`} type="button" aria-label={`Use ${style.label}`} aria-pressed={active}
                onClick={() => onPick(style)}
                className={`inline-flex items-center gap-2 rounded-full border py-1 pl-1 pr-3 text-[13px] font-semibold transition ${active ? "border-peacock-2 ring-2 ring-peacock-2" : "border-line hover:border-peacock-2"}`}>
                <CategoryIcon icon={style.icon} color={style.color} size="sm" />
                {style.label}
              </button>
            );
          })}
        </div>
      </div>
      <div className="grid grid-cols-[auto_1fr] items-end gap-4">
        <div>
          <label htmlFor="cat-style-color" className="mb-1.5 block text-[13px] font-semibold text-ink-2">Colour</label>
          <input id="cat-style-color" type="color" value={color} onChange={(e) => onColor(e.target.value)}
            className="h-10 w-14 cursor-pointer rounded-xl border border-line bg-surface p-1" />
        </div>
        <div>
          <span className="mb-1.5 block text-[13px] font-semibold text-ink-2">All icons</span>
          <div className="flex max-h-28 flex-wrap gap-1 overflow-y-auto">
            {CATEGORY_ICON_NAMES.map((n) => (
              <button key={n} type="button" aria-label={n} aria-pressed={icon === n}
                onClick={() => onPick({ icon: n, color, label: n })}
                className={`rounded-xl p-0.5 ${icon === n ? "ring-2 ring-peacock-2" : ""}`}>
                <CategoryIcon icon={n} color={color} size="sm" />
              </button>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}

/** Live preview chip: exactly how the category will look in lists. */
export function CategoryPreview({ name, icon, color }: { name: string; icon: string; color: string }) {
  return (
    <div className="flex items-center gap-3 rounded-2xl bg-surface-2 px-4 py-3" aria-label="Category preview">
      <CategoryIcon icon={icon} color={color} />
      <span className="min-w-0">
        <span className="block truncate text-sm font-semibold">{name.trim() || "Your category"}</span>
        <span className="block text-xs text-ink-3">Preview</span>
      </span>
    </div>
  );
}
