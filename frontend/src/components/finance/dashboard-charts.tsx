"use client";

import { Bar, BarChart, CartesianGrid, Area, AreaChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { formatDate, inr, inrCompact, monthLabel } from "@/lib/format";
import type { DayPoint, MonthPoint } from "@/types/api";

function ChartTooltip({ active, payload, label, labelFormat }: { active?: boolean; payload?: { name: string; value: number; color: string }[]; label?: string; labelFormat?: (l: string) => string }) {
  if (!active || !payload?.length) return null;
  return (
    <div className="rounded-xl border border-line bg-surface px-3 py-2 text-xs shadow-lift">
      <p className="mb-1 font-semibold">{labelFormat && label ? labelFormat(label) : label}</p>
      {payload.map((p) => (
        <p key={p.name} className="flex items-center gap-2">
          <span className="size-2 rounded-full" style={{ background: p.color }} />
          <span className="text-ink-2">{p.name}</span>
          <span className="num ml-auto font-semibold">{inr(p.value)}</span>
        </p>
      ))}
    </div>
  );
}

export function IncomeExpenseChart({ data }: { data: MonthPoint[] }) {
  return (
    <div className="h-64">
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={data} barGap={4} margin={{ left: -8, right: 4, top: 8 }}>
          <CartesianGrid vertical={false} stroke="var(--line)" />
          <XAxis dataKey="month" tickFormatter={monthLabel} tickLine={false} axisLine={false} tick={{ fill: "var(--ink-3)", fontSize: 12 }} />
          <YAxis tickFormatter={inrCompact} tickLine={false} axisLine={false} width={56} tick={{ fill: "var(--ink-3)", fontSize: 12 }} />
          <Tooltip cursor={{ fill: "var(--surface-2)" }} content={<ChartTooltip labelFormat={monthLabel} />} />
          <Bar dataKey="income" name="In" fill="var(--in)" radius={[6, 6, 0, 0]} maxBarSize={28} />
          <Bar dataKey="expenses" name="Spent" fill="var(--out)" radius={[6, 6, 0, 0]} maxBarSize={28} />
          <Bar dataKey="invested" name="Invested" fill="var(--peacock)" radius={[6, 6, 0, 0]} maxBarSize={28} />
        </BarChart>
      </ResponsiveContainer>
    </div>
  );
}

export function DailySpendChart({ data }: { data: DayPoint[] }) {
  const series = data.map((d) => ({ ...d, label: formatDate(d.date + "T12:00:00+05:30", { day: "numeric", month: "short" }) }));
  return (
    <div className="h-48">
      <ResponsiveContainer width="100%" height="100%">
        <AreaChart data={series} margin={{ left: -8, right: 4, top: 8 }}>
          <defs>
            <linearGradient id="spendFill" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stopColor="var(--peacock-2)" stopOpacity={0.35} />
              <stop offset="100%" stopColor="var(--peacock-2)" stopOpacity={0} />
            </linearGradient>
          </defs>
          <CartesianGrid vertical={false} stroke="var(--line)" />
          <XAxis dataKey="label" tickLine={false} axisLine={false} tick={{ fill: "var(--ink-3)", fontSize: 11 }} interval="preserveStartEnd" minTickGap={24} />
          <YAxis tickFormatter={inrCompact} tickLine={false} axisLine={false} width={52} tick={{ fill: "var(--ink-3)", fontSize: 11 }} />
          <Tooltip content={<ChartTooltip />} />
          <Area type="monotone" dataKey="expenses" name="Spent" stroke="var(--peacock-2)" strokeWidth={2} fill="url(#spendFill)" />
        </AreaChart>
      </ResponsiveContainer>
    </div>
  );
}

