import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { Input } from "@/components/ui/input";

describe("date input calendar", () => {
  it("opens the picker when clicking anywhere in the field, not just the icon", () => {
    render(<Input type="date" aria-label="From date" defaultValue="2026-12-01" />);
    const el = screen.getByLabelText("From date") as HTMLInputElement;
    const showPicker = vi.fn();
    el.showPicker = showPicker;
    fireEvent.click(el);
    expect(showPicker).toHaveBeenCalledTimes(1);
  });

  it("does not break when showPicker is unavailable or throws", () => {
    render(<Input type="date" aria-label="To date" />);
    const el = screen.getByLabelText("To date") as HTMLInputElement;
    el.showPicker = () => { throw new Error("blocked"); };
    expect(() => fireEvent.click(el)).not.toThrow();
  });
});
