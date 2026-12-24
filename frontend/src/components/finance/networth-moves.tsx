"use client";

import { useMemo, useState } from "react";
import { Bar, BarChart, CartesianGrid, Cell, ReferenceLine, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { formatDate, inr, inrCompact, isoDay, percent } from "@/lib/format";
import { cn } from "@/lib/utils";
import type { NetWorthPoint } from "@/types/api";

export interface Move {
  /** YYYY-MM-DD for a day, YYYY-MM for a month */
  key: string;
  netWorth: number;
  change: number;
  pct: number | null;
  /** a day: days since the previous saved day (1 normally); a month: true while the month is still running */
  gapDays?: number;
  current?: boolean;
  /** a month with no earlier month saved: the change is from this day */
  from?: string;
}

const pctOf = (change: number, base: number) => (base !== 0 ? Math.round((change * 10000) / Math.abs(base)) / 100 : null);
const daysBetween = (a: string, b: string) => Math.round((Date.parse(b + "T00:00:00Z") - Date.parse(a + "T00:00:00Z")) / 86_400_000);

/**
 * Day-by-day and month-by-month change in net worth, from the nightly points. Today's point is replaced by the live
 * figure so the numbers match the total shown on the page.
 */
export function netWorthMoves(history: NetWorthPoint[] | undefined, liveNetWorth: number | undefined, today: string = isoDay(new Date())) {
  const pts = [...(history ?? [])].sort((a, b) => a.date.localeCompare(b.date)).map((p) => ({ date: p.date, netWorth: p.netWorth }));
  if (liveNetWorth != null) {
    if (pts.length && pts[pts.length - 1].date === today) pts[pts.length - 1] = { date: today, netWorth: liveNetWorth };
    else pts.push({ date: today, netWorth: liveNetWorth });
  }

  const daily: Move[] = [];
  for (let i = 1; i < pts.length; i++) {
    const prev = pts[i - 1], p = pts[i];
    const change = p.netWorth - prev.netWorth;
    daily.push({ key: p.date, netWorth: p.netWorth, change, pct: pctOf(change, prev.netWorth), gapDays: daysBetween(prev.date, p.date) });
  }

  // month-end value = the last point saved in that month
  const byMonth = new Map<string, { first: { date: string; netWorth: number }; last: { date: string; netWorth: number } }>();
  for (const p of pts) {
    const m = p.date.slice(0, 7);
    const e = byMonth.get(m);
    if (!e) byMonth.set(m, { first: p, last: p });
    else e.last = p;
  }
  const months = [...byMonth.entries()];
  const monthly: Move[] = [];
  months.forEach(([m, e], i) => {
    const base = i > 0 ? months[i - 1][1].last.netWorth : e.first.netWorth;
    if (i === 0 && e.first.date === e.last.date) return; // a single day: nothing to compare yet
    const change = e.last.netWorth - base;
    monthly.push({ key: m, netWorth: e.last.netWorth, change, pct: pctOf(change, base), current: m === today.slice(0, 7), from: i === 0 ? e.first.date : undefined });
  });

  return {
    daily: daily.reverse(),
    monthly: monthly.reverse(),
    today: daily.length && daily[0].key === today ? daily[0] : null,
    thisMonth: monthly.length && monthly[0].current ? monthly[0] : null,
  };
}

export interface PortfolioPoint { date: string; value: number; invested: number; gain: number }

/**
 * Day-by-day and month-by-month change of an investment portfolio. The change is the move in gain (value minus
 * money put in), so a SIP or a new purchase doesn't count as the portfolio going up; the value column is what it
 * was worth. Today's point is the live figure.
 */
export function portfolioMoves(history: PortfolioPoint[] | undefined, live: { value: number; gain: number } | undefined,
  today: string = isoDay(new Date())) {
  const pts = [...(history ?? [])].sort((a, b) => a.date.localeCompare(b.date)).map((p) => ({ date: p.date, value: p.value, gain: p.gain }));
  if (live) {
    const t = { date: today, value: live.value, gain: live.gain };
    if (pts.length && pts[pts.length - 1].date === today) pts[pts.length - 1] = t;
    else pts.push(t);
  }
  const daily: Move[] = [];
  for (let i = 1; i < pts.length; i++) {
    const prev = pts[i - 1], p = pts[i];
    const change = p.gain - prev.gain;
    daily.push({ key: p.date, netWorth: p.value, change, pct: pctOf(change, prev.value), gapDays: daysBetween(prev.date, p.date) });
  }
  const byMonth = new Map<string, { first: (typeof pts)[number]; last: (typeof pts)[number] }>();
  for (const p of pts) {
    const m = p.date.slice(0, 7);
    const e = byMonth.get(m);
    if (!e) byMonth.set(m, { first: p, last: p });
    else e.last = p;
  }
  const months = [...byMonth.entries()];
  const monthly: Move[] = [];
  months.forEach(([m, e], i) => {
    const base = i > 0 ? months[i - 1][1].last : e.first;
    if (i === 0 && e.first.date === e.last.date) return;
    const change = e.last.gain - base.gain;
    monthly.push({ key: m, netWorth: e.last.value, change, pct: pctOf(change, base.value), current: m === today.slice(0, 7), from: i === 0 ? e.first.date : undefined });
  });
  return {
    daily: daily.reverse(),
    monthly: monthly.reverse(),
    today: daily.length && daily[0].key === today ? daily[0] : null,
    thisMonth: monthly.length && monthly[0].current ? monthly[0] : null,
  };
}

export function Signed({ value, pct, className }: { value: number; pct?: number | null; className?: string }) {
  const up = value >= 0;
  return (
    <span className={cn("num font-semibold", value === 0 ? "text-ink-2" : up ? "text-in" : "text-out", className)}>
      {value === 0 ? "" : up ? "+" : "−"}{inr(Math.abs(value))}
      {pct != null && <span className="ml-1 text-[0.85em] font-medium">({percent(pct)})</span>}
    </span>
  );
}

const dayLabel = (d: string, o: Intl.DateTimeFormatOptions) => formatDate(d + "T12:00:00+05:30", o);
const monthName = (m: string, o: Intl.DateTimeFormatOptions = { month: "short", year: "numeric" }) => dayLabel(m + "-15", o);

const BIG_FALL_PCT = -2;

function relativeDayLabel(key: string): string {
  const today = isoDay(new Date());
  const yesterday = isoDay(new Date(Date.now() - 86_400_000));
  if (key === today) return "Today";
  if (key === yesterday) return "Yesterday";
  return dayLabel(key, { weekday: "long" });
}

function moveSentence(m: Move, when: string): string {
  const dir = m.change > 0 ? "Up" : m.change < 0 ? "Down" : "No change";
  if (m.change === 0) return `No change ${when}`;
  return `${dir} ${inr(Math.abs(m.change))}${m.pct != null ? ` (${percent(Math.abs(m.pct)).replace("+", "")})` : ""} ${when}`;
}

const TOGGLE_CLS = "inline-flex min-h-11 items-center gap-1.5 rounded-full border border-line bg-surface-2 px-4 py-2 text-sm font-semibold text-peacock outline-none transition hover:border-peacock-2/60 hover:bg-peacock-soft focus-visible:ring-2 focus-visible:ring-peacock-2";

export function NetWorthMoves({ daily, monthly, title = "How your net worth changed", valueLabel = "Net worth", note }: {
  daily: Move[]; monthly: Move[]; title?: string; valueLabel?: string; note?: string;
}) {
  const [view, setView] = useState<"daily" | "monthly">("daily");
  const [expanded, setExpanded] = useState(false);
  const [shown, setShown] = useState(31);
  const rows = view === "daily" ? daily : monthly;
  const chart = useMemo(() => [...(view === "daily" ? daily.slice(0, 30) : monthly.slice(0, 12))].reverse(), [view, daily, monthly]);
  const last3 = daily.slice(0, 3);
  const last3Net = last3.reduce((s, m) => s + m.change, 0);
  const last3Base = last3.length ? last3[last3.length - 1].netWorth - last3[last3.length - 1].change : 0;
  const last3Pct = last3.length ? pctOf(last3Net, last3Base) : null;

  const chartAndTable = (
    <>
      <div className="mt-4 h-44">
        <ResponsiveContainer width="100%" height="100%">
          <BarChart data={chart} margin={{ left: -8, right: 4, top: 8 }}>
            <CartesianGrid vertical={false} stroke="var(--line)" />
            <XAxis dataKey="key" tickLine={false} axisLine={false} minTickGap={20} tick={{ fill: "var(--ink-3)", fontSize: 11 }}
              tickFormatter={(k: string) => (view === "daily" ? dayLabel(k, { day: "numeric", month: "short" }) : monthName(k, { month: "short" }))} />
            <YAxis tickFormatter={inrCompact} tickLine={false} axisLine={false} width={56} tick={{ fill: "var(--ink-3)", fontSize: 11 }} />
            <ReferenceLine y={0} stroke="var(--line)" />
            <Tooltip cursor={{ fill: "var(--surface-2)" }} contentStyle={{ borderRadius: 12, border: "1px solid var(--line)", background: "var(--surface)" }}
              labelFormatter={(k) => (view === "daily" ? dayLabel(String(k), { weekday: "short", day: "numeric", month: "short" }) : monthName(String(k), { month: "long", year: "numeric" }))}
              formatter={(v) => [(Number(v) >= 0 ? "+" : "−") + inr(Math.abs(Number(v))), "Change"]} />
            <Bar dataKey="change" radius={[4, 4, 4, 4]} maxBarSize={28}>
              {chart.map((m) => <Cell key={m.key} fill={m.change >= 0 ? "var(--in)" : "var(--out)"} />)}
            </Bar>
          </BarChart>
        </ResponsiveContainer>
      </div>

      <div className="mt-4 overflow-hidden rounded-2xl border border-line">
        <div className="grid grid-cols-[minmax(0,1.2fr)_minmax(0,1fr)_minmax(0,1fr)] gap-3 border-b border-line bg-surface-2 px-4 py-2 text-xs font-medium text-ink-3">
          <span>{view === "daily" ? "Day" : "Month"}</span>
          <span className="text-right">Change</span>
          <span className="text-right">{view === "daily" ? valueLabel : `Month-end ${valueLabel.toLowerCase()}`}</span>
        </div>
        <ul className="divide-y divide-line">
          {(view === "daily" ? rows.slice(0, shown) : rows).map((m) => (
            <li key={m.key} className="grid grid-cols-[minmax(0,1.2fr)_minmax(0,1fr)_minmax(0,1fr)] items-center gap-3 px-4 py-2.5 text-sm">
              <span className="min-w-0">
                {view === "daily" ? dayLabel(m.key, { weekday: "short", day: "numeric", month: "short", year: "numeric" }) : monthName(m.key, { month: "long", year: "numeric" })}
                {view === "daily" && m.gapDays && m.gapDays > 1 && <span className="block text-[11px] text-ink-3">over {m.gapDays} days (no record in between)</span>}
                {view === "monthly" && m.current && <span className="block text-[11px] text-ink-3">so far</span>}
                {view === "monthly" && m.from && <span className="block text-[11px] text-ink-3">from {dayLabel(m.from, { day: "numeric", month: "short" })}</span>}
              </span>
              <span className="text-right"><Signed value={m.change} pct={m.pct} /></span>
              <span className="num text-right text-ink-2">{inr(m.netWorth)}</span>
            </li>
          ))}
        </ul>
      </div>
    </>
  );

  return (
    <section className="rounded-3xl border border-line bg-surface p-5" aria-label={title}>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="font-display text-lg font-semibold">{title}</h2>
          {note && <p className="text-xs text-ink-3">{note}</p>}
        </div>
        <div role="tablist" aria-label="Period" className="inline-flex rounded-full bg-surface-2 p-1 text-sm">
          {(["daily", "monthly"] as const).map((v) => (
            <button key={v} role="tab" aria-selected={view === v} onClick={() => setView(v)}
              className={cn("min-h-11 rounded-full px-4 py-1.5 font-medium transition-colors", view === v ? "bg-surface text-ink shadow-sm" : "text-ink-2 hover:text-ink")}>
              {v === "daily" ? "Daily" : "Monthly"}
            </button>
          ))}
        </div>
      </div>

      {rows.length === 0 ? (
        <p className="mt-4 rounded-2xl border border-dashed border-line p-6 text-center text-sm text-ink-3">
          {view === "daily" ? "Arth saves this every night. The daily change shows from tomorrow." : "The monthly change shows once there are two days saved."}
        </p>
      ) : view === "monthly" ? chartAndTable : !expanded ? (
        <>
          <p className="mt-4 text-base font-medium" aria-live="polite">
            {moveSentence(last3[0], relativeDayLabel(last3[0].key).toLowerCase())}.
            {last3.length > 1 && <> In the last {last3.length} days: {last3Net === 0 ? "no net change" : `${last3Net > 0 ? "up" : "down"} ${inr(Math.abs(last3Net))}${last3Pct != null ? ` (${percent(Math.abs(last3Pct)).replace("+", "")})` : ""}`}.</>}
          </p>
          <ul className="mt-4 grid gap-3 sm:grid-cols-3">
            {last3.map((m) => {
              const bigFall = m.pct != null && m.pct <= BIG_FALL_PCT;
              return (
                <li key={m.key} className={cn("rounded-2xl border p-4", bigFall ? "border-out/50 bg-out/5" : "border-line bg-surface-2/50")}>
                  <p className="text-sm font-semibold">{relativeDayLabel(m.key)}</p>
                  <p className="text-xs text-ink-3">{dayLabel(m.key, { weekday: "short", day: "numeric", month: "short", year: "numeric" })}{m.gapDays && m.gapDays > 1 ? ` · over ${m.gapDays} days` : ""}</p>
                  <p className="mt-2 text-2xl"><Signed value={m.change} pct={m.pct} /></p>
                  <p className="num mt-1 text-sm text-ink-2">{valueLabel}: {inr(m.netWorth)}</p>
                  {bigFall && <p className="mt-2 text-sm font-medium text-out">⚠ Bigger fall than usual</p>}
                </li>
              );
            })}
          </ul>
          {daily.length > 3 && (
            <div className="mt-4">
              <button type="button" className={TOGGLE_CLS} aria-expanded={expanded} onClick={() => setExpanded(true)}>
                Show earlier days <span aria-hidden>↓</span>
              </button>
            </div>
          )}
        </>
      ) : (
        <>
          {chartAndTable}
          <div className="mt-4 flex flex-wrap items-center gap-3">
            <button type="button" className={TOGGLE_CLS} aria-expanded={expanded} onClick={() => setExpanded(false)}>
              <span aria-hidden>↑</span> Show last 3 days
            </button>
            {rows.length > shown && (
              <button type="button" className={TOGGLE_CLS} onClick={() => setShown((n) => n + 31)}>
                Show more days ({rows.length - shown} more) <span aria-hidden>↓</span>
              </button>
            )}
          </div>
        </>
      )}
    </section>
  );
}
