"use client";

import { CheckSquare, Download, Landmark, ListOrdered, Plus, Search, Trash2, X } from "lucide-react";
import Link from "next/link";
import { toast } from "sonner";
import { useSearchParams } from "next/navigation";
import { Suspense, useEffect, useMemo, useState } from "react";
import { PageHeader } from "@/components/layout/app-shell";
import { ManualTransactionDialog } from "@/components/finance/dialogs";
import { TransactionCards, TransactionTable, type Selection } from "@/components/finance/transaction-list";
import { useConfirm } from "@/components/ui/confirm";
import { TransactionDetailDialog } from "@/components/finance/transaction-detail";
import { Button } from "@/components/ui/button";
import { Input, Select } from "@/components/ui/input";
import { EmptyState, ErrorState, Skeleton } from "@/components/ui/states";
import { useAccounts, useCategories, useCategoryUsage, useInvalidateMoney, usePaymentApps, useTransactions } from "@/hooks/queries";
import { api, ApiError } from "@/lib/api";
import { inr, isoDay } from "@/lib/format";
import { presetRange } from "@/components/finance/date-range";
import { categoryFilterGroups } from "@/lib/category-filter";
import type { DeleteResult, Transaction } from "@/types/api";

function useDebounced<T>(value: T, ms = 300) {
  const [v, setV] = useState(value);
  useEffect(() => {
    const id = setTimeout(() => setV(value), ms);
    return () => clearTimeout(id);
  }, [value, ms]);
  return v;
}

function TransactionsInner() {
  const params = useSearchParams();
  const [filters, setFilters] = useState<Record<string, string>>(() => {
    const init: Record<string, string> = {};
    for (const k of ["categoryId", "merchantId", "accountId", "from", "to", "direction", "provider", "paymentMethod"]) {
      const v = params.get(k);
      if (v) init[k] = v;
    }
    return init;
  });
  const [selected, setSelected] = useState<Set<string>>(new Set());
  const [selecting, setSelecting] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const { confirm, dialog } = useConfirm();
  const invalidate = useInvalidateMoney();
  const [q, setQ] = useState("");
  const [page, setPage] = useState(0);
  const [open, setOpen] = useState<Transaction | null>(null);
  const [adding, setAdding] = useState(false);
  const [exporting, setExporting] = useState(false);
  const debouncedQ = useDebounced(q);
  const effective = useMemo(() => ({ ...filters, q: debouncedQ, page, size: 50 }), [filters, debouncedQ, page]);
  const txns = useTransactions(effective);
  const accounts = useAccounts();
  const categories = useCategories();
  const usage = useCategoryUsage();
  const paymentApps = usePaymentApps();
  // Only categories this user actually has transactions in — the full seeded tree is noise here.
  // A deep-linked/selected category stays visible even before usage loads or if it is now empty.
  const { groups: filterGroups, counts: usedCounts } =
    categoryFilterGroups(categories.data ?? [], usage.data?.categories ?? [], filters.categoryId);

  const set = (k: string, v: string) => { setFilters((f) => ({ ...f, [k]: v })); setPage(0); };
  const selection: Selection = {
    selected,
    toggle: (id) => setSelected((s) => { const n = new Set(s); if (n.has(id)) n.delete(id); else n.add(id); return n; }),
    toggleAll: (ids) => setSelected((s) => (ids.every((i) => s.has(i)) ? new Set([...s].filter((i) => !ids.includes(i))) : new Set([...s, ...ids]))),
  };

  async function deleteSelected() {
    const ids = [...selected];
    const ok = await confirm({
      title: `Delete ${ids.length} transaction${ids.length === 1 ? "" : "s"}?`,
      body: <>They&apos;re removed from every total. Imported ones won&apos;t come back if you import the same statement again (you can undo that in Settings, Data). If one side of a transfer is deleted, the other side goes back to Needs Review.</>,
      confirmLabel: "Delete", danger: true,
    });
    if (!ok) return;
    setDeleting(true);
    try {
      const r = await api.post<DeleteResult>("/transactions/bulk-delete", { ids });
      toast.success(`Deleted ${r.deleted} transaction${r.deleted === 1 ? "" : "s"}`);
      setSelected(new Set());
      setSelecting(false);
      invalidate();
    } catch (e) {
      toast.error(e instanceof ApiError ? e.message : "Couldn't delete");
    } finally {
      setDeleting(false);
    }
  }
  async function exportCsv() {
    setExporting(true);
    try {
      // Pass every active filter, so the file matches what is on screen.
      await api.download("/transactions/export.csv", {
        from: filters.from, to: filters.to, accountId: filters.accountId, categoryId: filters.categoryId,
        merchantId: filters.merchantId, q: debouncedQ || undefined, direction: filters.direction,
        paymentMethod: filters.paymentMethod, provider: filters.provider,
        categorisationStatus: filters.categorisationStatus, uncategorised: filters.uncategorised || undefined,
      }, "arth-transactions.csv");
      toast.success("Transactions CSV downloaded");
    } catch (e) {
      toast.error(e instanceof ApiError ? e.message : "Couldn't download the CSV. Try again.");
    } finally {
      setExporting(false);
    }
  }
  const data = txns.data;
  const hasFilters = Object.values(filters).some(Boolean) || Boolean(q);
  const noAccounts = accounts.data !== undefined && accounts.data.filter((a) => !a.archived).length === 0;
  const pageOut = data?.content.filter((t) => t.direction === "DEBIT" && t.kind === "EXPENSE" && t.duplicateStatus === "NONE").reduce((a, t) => a + t.amount, 0) ?? 0;

  return (
    <>
      <PageHeader
        title="Transactions"
        subtitle={data ? `${data.totalElements.toLocaleString("en-IN")} transactions match` : undefined}
        actions={
          <>
            <Button variant="outline" size="sm" onClick={exportCsv} disabled={exporting}>
              <Download /> {exporting ? "Preparing…" : "Export CSV"}
            </Button>
            <Button size="sm" onClick={() => setAdding(true)} disabled={!accounts.data}><Plus /> Add transaction</Button>
          </>
        }
      />

      <div className="mb-5 space-y-3">
        <div className="relative">
          <Search className="pointer-events-none absolute left-3.5 top-1/2 size-4 -translate-y-1/2 text-ink-3" />
          <Input className="h-11 rounded-full pl-10" placeholder="Search merchant, description, note or reference" value={q}
            onChange={(e) => { setQ(e.target.value); setPage(0); }} aria-label="Search transactions" />
        </div>
        <div className="grid grid-cols-2 gap-2 sm:grid-cols-4 lg:grid-cols-8">
          <label className="block">
            <span className="mb-1 block text-[11px] font-semibold text-ink-3">From</span>
            <Input type="date" aria-label="From date" title="From date — click to pick" value={filters.from ?? ""} max={filters.to || undefined} onChange={(e) => set("from", e.target.value)} />
          </label>
          <label className="block">
            <span className="mb-1 block text-[11px] font-semibold text-ink-3">To</span>
            <Input type="date" aria-label="To date" title="To date — click to pick" value={filters.to ?? ""} min={filters.from || undefined} onChange={(e) => set("to", e.target.value)} />
          </label>
          <Select aria-label="Account" value={filters.accountId ?? ""} onChange={(e) => set("accountId", e.target.value)}>
            <option value="">All accounts</option>
            {accounts.data?.map((a) => <option key={a.id} value={a.id}>{a.name}</option>)}
          </Select>
          <Select aria-label="Category" value={filters.uncategorised ? "__uncategorised" : (filters.categoryId ?? "")}
            onChange={(e) => {
              const v = e.target.value;
              setFilters((f) => ({ ...f, categoryId: v === "__uncategorised" ? "" : v, uncategorised: v === "__uncategorised" ? "true" : "" }));
              setPage(0);
            }}>
            <option value="">All categories</option>
            {(usage.data?.uncategorised ?? 0) > 0 && <option value="__uncategorised">Uncategorised ({usage.data!.uncategorised})</option>}
            {filterGroups.map(({ parent, children, parentCount }) => (
              <optgroup key={parent.id} label={parent.name}>
                <option value={parent.id}>{parent.name}{parentCount ? ` (${parentCount})` : ""}</option>
                {children.map((c) => <option key={c.id} value={c.id}>&nbsp;&nbsp;{c.name}{usedCounts.get(c.id) ? ` (${usedCounts.get(c.id)})` : ""}</option>)}
              </optgroup>
            ))}
          </Select>
          <Select aria-label="Type" value={filters.direction ?? ""} onChange={(e) => set("direction", e.target.value)}>
            <option value="">In and out</option>
            <option value="DEBIT">Money out</option>
            <option value="CREDIT">Money in</option>
          </Select>
          <Select aria-label="Payment method" value={filters.paymentMethod ?? ""} onChange={(e) => set("paymentMethod", e.target.value)}>
            <option value="">Any method</option>
            {["UPI", "CARD", "IMPS", "NEFT", "ATM", "CASH", "NACH"].map((m) => <option key={m} value={m}>{m === "NACH" ? "Auto-debit" : m}</option>)}
          </Select>
          <Select aria-label="Payment app" value={filters.provider ?? ""} onChange={(e) => set("provider", e.target.value)}>
            <option value="">Any app</option>
            {(paymentApps.data ?? []).map((a) => a.provider
              ? <option key={a.provider} value={a.provider}>{a.provider} ({a.count})</option>
              : <option key="__unknown" value="__unknown">App not recorded ({a.count})</option>)}
            {filters.provider && !(paymentApps.data ?? []).some((a) => (a.provider ?? "__unknown") === filters.provider) && (
              <option value={filters.provider}>{filters.provider === "__unknown" ? "App not recorded" : filters.provider}</option>
            )}
          </Select>
          <Select aria-label="Categorisation" value={filters.categorisationStatus ?? ""} onChange={(e) => set("categorisationStatus", e.target.value)}>
            <option value="">Any status</option>
            <option value="PENDING">Needs review</option>
            <option value="CONFIRMED">Confirmed by you</option>
            <option value="AUTO">Automatic</option>
          </Select>
        </div>
        <div className="flex flex-wrap items-center gap-1.5" aria-label="Quick date ranges">
          {([
            ["This month", () => presetRange("this-month")],
            ["Last month", () => presetRange("last-month")],
            ["Last 30 days", () => ({ from: isoDay(new Date(Date.now() - 29 * 86400000)), to: isoDay(new Date()) })],
          ] as const).map(([label, range]) => {
            const r = range();
            const active = filters.from === r.from && filters.to === r.to;
            return (
              <button key={label} type="button" aria-pressed={active}
                onClick={() => { setFilters((f) => ({ ...f, from: r.from, to: r.to })); setPage(0); }}
                className={`rounded-full border px-3 py-1 text-[13px] font-medium ${active ? "border-peacock bg-peacock text-white dark:text-[#06201f]" : "border-line bg-surface text-ink-2 hover:text-ink"}`}>
                {label}
              </button>
            );
          })}
          {(filters.from || filters.to) && (
            <button type="button" onClick={() => { setFilters((f) => ({ ...f, from: "", to: "" })); setPage(0); }}
              className="rounded-full px-2 py-1 text-[13px] font-medium text-ink-3 hover:text-ink">
              Clear dates
            </button>
          )}
        </div>
      </div>

      {txns.isError ? (
        <ErrorState error={txns.error} retry={() => txns.refetch()} />
      ) : !data ? (
        <Skeleton className="h-96" />
      ) : data.content.length === 0 ? (
        <div className="rounded-3xl border border-line bg-surface">
          {noAccounts && !hasFilters ? (
            <EmptyState icon={<Landmark />} title="Add an account first"
              body="Transactions belong to a bank account or card. Add one, then import a statement or connect bank alerts and they'll appear here."
              action={<Button asChild><Link href="/accounts"><Plus /> Add account</Link></Button>} />
          ) : (
            <EmptyState icon={<ListOrdered />} title={hasFilters ? "Nothing matches these filters" : "No transactions yet"}
              body={hasFilters ? "Try a wider date range or clear the filters." : "Import a bank statement or connect SMS alerts from Integrations, or add a cash transaction yourself."}
              action={hasFilters
                ? <Button variant="outline" onClick={() => { setFilters({}); setQ(""); setPage(0); }}>Clear filters</Button>
                : <div className="flex flex-wrap justify-center gap-2"><Button asChild><Link href="/integrations">Import or connect alerts</Link></Button><Button variant="outline" onClick={() => setAdding(true)} disabled={!accounts.data}><Plus /> Add transaction</Button></div>} />
          )}
        </div>
      ) : (
        <>
          <div className="mb-3 flex min-h-9 items-center gap-2">
            <Button variant="outline" size="sm" className="md:hidden" onClick={() => { setSelecting(!selecting); if (selecting) setSelected(new Set()); }}>
              {selecting ? <><X /> Done</> : <><CheckSquare /> Select</>}
            </Button>
            {selected.size > 0 && (
              <>
                <span className="text-sm text-ink-2"><span className="num font-semibold text-ink">{selected.size}</span> selected</span>
                <Button variant="danger" size="sm" onClick={deleteSelected} disabled={deleting}><Trash2 /> Delete</Button>
                <Button variant="ghost" size="sm" onClick={() => setSelected(new Set())}>Clear</Button>
              </>
            )}
            {filters.merchantId && (
              <Button variant="ghost" size="sm" onClick={() => set("merchantId", "")}><X /> Merchant filter</Button>
            )}
          </div>
          <TransactionTable rows={data.content} onOpen={setOpen} selection={selection} />
          <TransactionCards rows={data.content} onOpen={setOpen} selection={selection} selecting={selecting} />
          <div className="mt-4 flex items-center justify-between text-sm text-ink-2">
            <span>Spending on this page: <span className="num font-semibold text-ink">{inr(pageOut)}</span></span>
            <div className="flex items-center gap-2">
              <Button variant="outline" size="sm" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</Button>
              <span className="num">{page + 1} / {Math.max(data.totalPages, 1)}</span>
              <Button variant="outline" size="sm" disabled={page + 1 >= data.totalPages} onClick={() => setPage(page + 1)}>Next</Button>
            </div>
          </div>
        </>
      )}

      {open && <TransactionDetailDialog key={open.id} txn={open} categories={categories.data ?? []} accounts={accounts.data ?? []} onClose={() => setOpen(null)} />}
      {dialog}
      {adding && accounts.data && (
        <ManualTransactionDialog accounts={accounts.data} categories={categories.data ?? []} open onOpenChange={setAdding}
          // Drill-down context (category/merchant/account panels land here filtered):
          // preselect what the filter already says, incl. a date inside a past range.
          initial={{
            accountId: filters.accountId || undefined,
            categoryId: filters.categoryId || undefined,
            direction: filters.direction === "CREDIT" ? "CREDIT" : filters.direction === "DEBIT" ? "DEBIT" : undefined,
            date: filters.to && filters.to < isoDay(new Date()) ? filters.to : undefined,
          }} />
      )}
    </>
  );
}

export default function TransactionsPage() {
  return (
    <Suspense fallback={<Skeleton className="h-96" />}>
      <TransactionsInner />
    </Suspense>
  );
}
