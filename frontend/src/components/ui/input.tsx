import * as React from "react";
import { cn } from "@/lib/utils";

/**
 * Native date inputs only open their calendar from the tiny picker icon; clicking the
 * dd/mm/yyyy segments just selects a segment, which reads as broken. Open the picker on
 * any click in the field (typing still works once it is open/closed). showPicker needs a
 * user gesture and can throw in some browsers/iframes, so failures fall back silently.
 */
export function openDatePicker(el: HTMLInputElement) {
  try {
    el.showPicker?.();
  } catch {
    // Unsupported or blocked: the native icon/typing still work.
  }
}

export const Input = React.forwardRef<HTMLInputElement, React.InputHTMLAttributes<HTMLInputElement>>(({ className, onClick, ...props }, ref) => (
  <input
    ref={ref}
    className={cn(
      "min-h-11 w-full rounded-xl border border-line bg-surface px-3 text-base text-ink placeholder:text-ink-3 sm:min-h-10 sm:text-sm focus:border-peacock-2 focus:outline-none focus:ring-2 focus:ring-peacock-2/25 disabled:opacity-60",
      props.type === "date" && "cursor-pointer",
      className,
    )}
    onClick={(e) => {
      if (props.type === "date" && !props.disabled && !props.readOnly) openDatePicker(e.currentTarget);
      onClick?.(e);
    }}
    {...props}
  />
));
Input.displayName = "Input";

export const Select = React.forwardRef<HTMLSelectElement, React.SelectHTMLAttributes<HTMLSelectElement>>(({ className, children, ...props }, ref) => (
  <select
    ref={ref}
    className={cn(
      "min-h-11 w-full appearance-none rounded-xl border border-line bg-surface bg-[length:16px] bg-[right_10px_center] bg-no-repeat pl-3 pr-8 text-base text-ink sm:min-h-10 sm:text-sm focus:border-peacock-2 focus:outline-none focus:ring-2 focus:ring-peacock-2/25",
      "bg-[url(\"data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24' fill='none' stroke='%237c8f94' stroke-width='2'%3E%3Cpath d='m6 9 6 6 6-6'/%3E%3C/svg%3E\")]",
      className,
    )}
    {...props}
  >
    {children}
  </select>
));
Select.displayName = "Select";

export function Label({ className, ...props }: React.LabelHTMLAttributes<HTMLLabelElement>) {
  return <label className={cn("mb-1.5 block text-[13px] font-semibold text-ink-2", className)} {...props} />;
}

export function Field({ label, hint, children, htmlFor }: { label: string; hint?: string; children: React.ReactNode; htmlFor?: string }) {
  return (
    <div>
      <Label htmlFor={htmlFor}>{label}</Label>
      {children}
      {hint && <p className="mt-1 text-xs text-ink-3">{hint}</p>}
    </div>
  );
}
