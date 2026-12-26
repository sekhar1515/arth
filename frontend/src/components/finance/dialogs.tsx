"use client";

import { Plus, Trash2 } from "lucide-react";
import Link from "next/link";
import { useEffect, useState } from "react";
import { toast } from "sonner";
import { api, ApiError } from "@/lib/api";
import { inr, isoDay, UPI_APPS } from "@/lib/format";
import type { Account, Category, CategoryKind, Transaction } from "@/types/api";
import { useCategoryUsage, useCreateTransaction, usePreferences, useInvalidateMoney, useMarkTransfer, useSplit } from "@/hooks/queries";
import { isMethodLocked, rememberedMethod, rememberMethod } from "@/lib/payment-method";
import { useQueryClient } from "@tanstack/react-query";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent } from "@/components/ui/dialog";
import { Field, Input, Select } from "@/components/ui/input";
import { CategoryPicker } from "./category-picker";
import { CategoryPreview, CategoryStylePicker } from "./category-style-picker";
import { knownCategoryFor, suggestCategoryStyles } from "./category-icon-suggestions";
import { AmountInput } from "@/components/ui/amount-input";

function errorText(e: unknown) {
  return e instanceof ApiError ? [e.message, ...e.details].join(". ") : "Something went wrong.";
}

export function SplitDialog({ txn, categories, open, onOpenChange, onDone }: {
  txn: Transaction; categories: Category[]; open: boolean; onOpenChange: (o: boolean) => void; onDone?: () => void;
}) {
  const kind: CategoryKind = txn.direction === "DEBIT" ? "EXPENSE" : "INCOME";
  const half = (Math.floor((txn.amount / 2) * 100) / 100).toFixed(2);
  const [lines, setLines] = useState([
    { categoryId: "", amount: half },
    { categoryId: "", amount: (txn.amount - Number(half)).toFixed(2) },
  ]);
  const [active, setActive] = useState(0);
  const split = useSplit();
  const total = lines.reduce((s, l) => s + Math.round(Number(l.amount || 0) * 100), 0) / 100;
  const remaining = Math.round((txn.amount - total) * 100) / 100;
  const valid = remaining === 0 && lines.every((l) => l.categoryId && Number(l.amount) > 0);
  const flat = categories.flatMap((c) => [c, ...c.children]);

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent title="Split transaction" description={`Divide ${inr(txn.amount, { paise: true })} across categories. Parts must add up exactly.`} wide>
        <div className="space-y-3">
          {lines.map((l, i) => (
            <div key={i} className={`rounded-2xl border p-3 ${active === i ? "border-peacock-2" : "border-line"}`} onClick={() => setActive(i)}>
              <div className="flex items-center gap-2">
                <span className="flex-1 text-sm font-semibold">{flat.find((c) => c.id === l.categoryId)?.path ?? "Choose a category"}</span>
                <div className="w-36">
                  <AmountInput
                    aria-label={`Amount for part ${i + 1}`}
                    className="num text-right"
                    value={l.amount}
                    onValueChange={(v) => setLines((prev) => prev.map((x, j) => (j === i ? { ...x, amount: v } : x)))}
                  />
                </div>
                {lines.length > 2 && (
                  <Button variant="ghost" size="icon" aria-label="Remove part" onClick={() => setLines(lines.filter((_, j) => j !== i))}>
                    <Trash2 />
                  </Button>
                )}
              </div>
              {active === i && (
                <div className="mt-3">
                  <CategoryPicker categories={categories} kind={kind} value={l.categoryId || null} compact
                    onChange={(id) => setLines(lines.map((x, j) => (j === i ? { ...x, categoryId: id } : x)))} />
                </div>
              )}
            </div>
          ))}
        </div>
        <div className="mt-4 flex items-center justify-between">
          <Button variant="ghost" size="sm" onClick={() => { setLines([...lines, { categoryId: "", amount: "0.00" }]); setActive(lines.length); }}>
            <Plus /> Add part
          </Button>
          <span className={`num text-sm ${remaining === 0 ? "text-in" : "text-out"}`}>
            {remaining === 0 ? "Adds up" : `${inr(Math.abs(remaining), { paise: true })} ${remaining > 0 ? "left to assign" : "over"}`}
          </span>
        </div>
        <Button className="mt-5 w-full" disabled={!valid || split.isPending}
          onClick={() => split.mutate({ id: txn.id, lines }, {
            onSuccess: () => { toast.success("Split saved"); onOpenChange(false); onDone?.(); },
            onError: (e) => toast.error(errorText(e)),
          })}>
          Save split
        </Button>
      </DialogContent>
    </Dialog>
  );
}

export function TransferDialog({ txn, accounts, open, onOpenChange, onDone }: {
  txn: Transaction; accounts: Account[]; open: boolean; onOpenChange: (o: boolean) => void; onDone?: () => void;
}) {
  const others = accounts.filter((a) => !a.archived && a.id !== txn.account?.id);
  const [target, setTarget] = useState<string>(others.find((a) => a.type === "CREDIT_CARD" && txn.suggestionReason?.includes("credit card"))?.id ?? "");
  const mark = useMarkTransfer();
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent title="Mark as transfer"
        description="Money moving between your own accounts isn't income or spending. Pick the other account so both balances stay right.">
        <Field label={txn.direction === "DEBIT" ? "Money went to" : "Money came from"} htmlFor="transfer-target">
          <Select id="transfer-target" value={target} onChange={(e) => setTarget(e.target.value)}>
            <option value="">An account I don&apos;t track in Arth</option>
            {others.map((a) => (
              <option key={a.id} value={a.id}>{a.name}{a.last4 ? ` ••${a.last4}` : ""}</option>
            ))}
          </Select>
        </Field>
        <p className="mt-2 text-xs text-ink-3">
          If the other side is already imported, Arth pairs them. Otherwise it records the other side for you.
        </p>
        <Button className="mt-5 w-full" disabled={mark.isPending}
          onClick={() => mark.mutate({ id: txn.id, counterpartAccountId: target || null }, {
            onSuccess: (r) => { toast.success(r.counterpartCreated ? "Marked as transfer, other side recorded" : "Marked as transfer"); onOpenChange(false); onDone?.(); },
            onError: (e) => toast.error(errorText(e)),
          })}>
          Mark as transfer
        </Button>
      </DialogContent>
    </Dialog>
  );
}

/** Finds an existing category by default path ("Groceries > Vegetables"), falling back to the parent. */
function resolveKnownCategory(categories: Category[], path: string, kind: CategoryKind): Category | null {
  const [parentName, childName] = path.split(" > ");
  const parent = categories.find((c) => c.kind === kind && !c.archived && c.name.toLowerCase() === parentName.toLowerCase());
  if (!parent) return null;
  if (childName) {
    const child = parent.children.find((c) => !c.archived && c.name.toLowerCase() === childName.toLowerCase());
    if (child) return child;
  }
  return parent;
}

export function NewCategoryDialog({ categories, kind, open, onOpenChange, onCreated }: {
  categories: Category[]; kind: CategoryKind; open: boolean; onOpenChange: (o: boolean) => void; onCreated?: (c: Category) => void;
}) {
  const qc = useQueryClient();
  const [name, setName] = useState("");
  const [parentId, setParentId] = useState("");
  const [color, setColor] = useState("#A855F7");
  const [icon, setIcon] = useState("sparkles");
  // Until the user picks an icon/colour themselves, the top name suggestion
  // (e.g. "Fruits" -> apple red, "Sabzi" -> carrot green) applies live.
  const [styleTouched, setStyleTouched] = useState(false);
  const [busy, setBusy] = useState(false);
  const parents = categories.filter((c) => c.kind === kind && !c.archived);
  const known = knownCategoryFor(name);
  const knownCategory = known ? resolveKnownCategory(categories, known.path, kind) : null;
  const knownParentId = knownCategory ? (knownCategory.parentId ?? knownCategory.id) : "";

  function onNameChange(value: string) {
    setName(value);
    if (!styleTouched) {
      const top = suggestCategoryStyles(value)[0];
      if (top) { setIcon(top.icon); setColor(top.color); }
    }
  }

  async function create() {
    setBusy(true);
    try {
      const c = await api.post<Category>("/categories", { name: name.trim(), parentId: parentId || null, kind, color, icon });
      await qc.invalidateQueries({ queryKey: ["categories"] });
      toast.success(`Created ${c.path}`);
      onCreated?.(c);
      onOpenChange(false);
      setName("");
      setStyleTouched(false);
    } catch (e) {
      toast.error(errorText(e));
    } finally {
      setBusy(false);
    }
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent title={kind === "EXPENSE" ? "New spending category" : "New income category"}>
        <div className="space-y-4">
          <Field label="Name" htmlFor="cat-name" hint="Type a name and Arth suggests a catchy icon and colour.">
            <Input id="cat-name" value={name} maxLength={60} onChange={(e) => onNameChange(e.target.value)} placeholder="e.g. Fruits, Sabzi, Pet care" />
          </Field>
          <CategoryPreview name={name} icon={icon} color={color} />
          {known && knownCategory && name.trim().toLowerCase() !== knownCategory.name.toLowerCase() && (
            <div className="rounded-2xl bg-peacock-soft p-3 text-sm">
              <p><span className="font-semibold capitalize">{known.item}</span> usually goes under{" "}
                <span className="font-semibold">{knownCategory.path}</span> — no need to create a new category.</p>
              <div className="mt-2 flex flex-wrap gap-2">
                <Button size="sm" onClick={() => { toast.success(`${name.trim()} goes under ${knownCategory.path}`); onCreated?.(knownCategory); onOpenChange(false); }}>
                  Use {knownCategory.path}
                </Button>
                <Button size="sm" variant="outline" onClick={() => setParentId(knownParentId)}>
                  Create under {knownCategory.path.split(" > ")[0]}
                </Button>
              </div>
            </div>
          )}
          <Field label="Inside" htmlFor="cat-parent" hint="Choose a parent to create a subcategory. It still gets its own icon.">
            <Select id="cat-parent" value={parentId} onChange={(e) => setParentId(e.target.value)}>
              <option value="">Top level</option>
              {parents.map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
            </Select>
          </Field>
          <CategoryStylePicker name={name} icon={icon} color={color}
            onPick={(style) => { setStyleTouched(true); setIcon(style.icon); setColor(style.color); }}
            onColor={(c) => { setStyleTouched(true); setColor(c); }} />
          <Button className="w-full" disabled={!name.trim() || busy} onClick={create}>Create category</Button>
        </div>
      </DialogContent>
    </Dialog>
  );
}

/** Context a caller already knows (statement account/month, active filters), preselected in the form. */
export interface ManualTransactionInitial {
  accountId?: string;
  date?: string;
  categoryId?: string;
  direction?: "DEBIT" | "CREDIT";
}

export function ManualTransactionDialog({ accounts, categories, open, onOpenChange, initial }: {
  accounts: Account[]; categories: Category[]; open: boolean; onOpenChange: (o: boolean) => void;
  initial?: ManualTransactionInitial;
}) {
  const create = useCreateTransaction();
  const usage = useCategoryUsage();
  const prefs = usePreferences();
  const defaultUpiApp = prefs.data?.defaultUpiApp ?? null;
  const active = accounts.filter((a) => !a.archived);
  const [form, setForm] = useState(() => {
    // A caller-supplied account (e.g. the statement being checked) wins over the bank default,
    // and its account-aware payment default applies exactly as if picked by hand.
    const first = active.find((a) => a.id === initial?.accountId)
      ?? active.find((a) => a.type === "BANK") ?? active[0];
    const remembered = first ? rememberedMethod(first.id, first.type) : { method: "UPI" as const, provider: "" };
    return {
      accountId: first?.id ?? "",
      direction: initial?.direction ?? ("DEBIT" as "DEBIT" | "CREDIT"),
      amount: "",
      date: initial?.date ?? isoDay(new Date()),
      time: "",
      merchant: "",
      paymentMethod: remembered.method as string,
      paymentProvider: remembered.provider,
      notes: "",
      categoryId: initial?.categoryId ?? "",
    };
  });
  // A manually chosen method sticks when switching accounts (unless the new
  // account locks it: card/cash accounts have exactly one possible method).
  const [methodTouched, setMethodTouched] = useState(false);
  // A preselected account is a deliberate context choice: switching to Money in must not steal it.
  const [accountTouched, setAccountTouched] = useState(Boolean(initial?.accountId));
  const account = active.find((a) => a.id === form.accountId);
  // Preselect the user's default UPI app (Settings) when UPI has no app yet.
  useEffect(() => {
    if (!methodTouched && defaultUpiApp && form.paymentMethod === "UPI" && !form.paymentProvider) {
      setForm((f) => ({ ...f, paymentProvider: defaultUpiApp }));
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [defaultUpiApp]);
  const methodLocked = isMethodLocked(account?.type);
  function pickAccount(id: string) {
    setAccountTouched(true);
    const next = active.find((a) => a.id === id);
    if (!next) { set({ accountId: id }); return; }
    if (methodLocked || isMethodLocked(next.type) || !methodTouched) {
      const remembered = rememberedMethod(next.id, next.type);
      set({ accountId: id, paymentMethod: remembered.method,
        paymentProvider: remembered.provider || (remembered.method === "UPI" ? defaultUpiApp ?? "" : "") });
    } else {
      set({ accountId: id });
    }
  }
  const set = (patch: Partial<typeof form>) => setForm({ ...form, ...patch });
  const [transfer, setTransfer] = useState(false);
  // Typing a known thing ("milk", "Amul", "petrol") preselects its category
  // until the user picks one themselves.
  const [categoryTouched, setCategoryTouched] = useState(Boolean(initial?.categoryId));
  const [autoCategoryPath, setAutoCategoryPath] = useState<string | null>(null);
  function autoSuggest(merchant: string, notes: string, direction: "DEBIT" | "CREDIT") {
    if (categoryTouched) return;
    const known = knownCategoryFor(`${merchant} ${notes}`);
    const cat = known ? resolveKnownCategory(categories, known.path, direction === "DEBIT" ? "EXPENSE" : "INCOME") : null;
    setAutoCategoryPath(cat ? cat.path : null);
    setForm((f) => ({ ...f, categoryId: cat ? cat.id : "" }));
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent title={transfer ? "Move money between your accounts" : "Add a transaction"}
        description={transfer ? "Money out of one account and into another. It's a transfer, so it isn't counted as spending or income." : "For cash and anything your bank alerts or statements don't cover."} wide>
        {active.length === 0 ? (
          <div className="rounded-2xl bg-surface-2 p-4 text-sm">
            <p className="font-semibold">Add an account first</p>
            <p className="mt-1 text-ink-2">A transaction belongs to a bank account, card or cash account. Add one and this form will have somewhere to put it.</p>
            <Button asChild className="mt-3"><Link href="/accounts">Go to Accounts</Link></Button>
          </div>
        ) : (<>
        <div className="mb-4 flex rounded-full bg-surface-2 p-1" role="radiogroup" aria-label="Type">
          {(["DEBIT", "CREDIT", "TRANSFER"] as const).map((d) => {
            const on = d === "TRANSFER" ? transfer : !transfer && form.direction === d;
            return (
              <button key={d} role="radio" aria-checked={on}
                onClick={() => { if (d === "TRANSFER") setTransfer(true); else { setTransfer(false); setCategoryTouched(false); setAutoCategoryPath(null);
                  // Money in (salary/rent/interest) usually lands in a bank, not Cash.
                  const bank = d === "CREDIT" && !accountTouched ? active.find((a) => a.type === "BANK") : undefined;
                  if (bank && bank.id !== form.accountId) { set({ direction: d, categoryId: "" }); pickAccount(bank.id); setAccountTouched(false); }
                  else set({ direction: d, categoryId: "" }); } }}
                className={`flex-1 rounded-full py-1.5 text-sm font-semibold ${on ? "bg-surface shadow-lift" : "text-ink-2"}`}>
                {d === "DEBIT" ? "Money out" : d === "CREDIT" ? "Money in" : "Transfer"}
              </button>
            );
          })}
        </div>
        {transfer ? <TransferFields accounts={active} defaultFrom={form.accountId} defaultDate={form.date} onDone={() => onOpenChange(false)} /> : (<>
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Amount (₹)" htmlFor="m-amount">
            <AmountInput id="m-amount" className="num text-lg" value={form.amount} placeholder="0.00 or a sum, e.g. 450+120"
              onValueChange={(v) => setForm((f) => ({ ...f, amount: v }))} />
          </Field>
          <Field label="Account" htmlFor="m-account">
            <Select id="m-account" value={form.accountId} onChange={(e) => pickAccount(e.target.value)}>
              {active.map((a) => <option key={a.id} value={a.id}>{a.name}</option>)}
            </Select>
          </Field>
          <Field label={form.direction === "DEBIT" ? "Paid to" : "Received from"} htmlFor="m-merchant">
            <Input id="m-merchant" value={form.merchant} onChange={(e) => { set({ merchant: e.target.value }); autoSuggest(e.target.value, form.notes, form.direction); }} placeholder={form.direction === "DEBIT" ? "e.g. Milk, Amul, Chai stall" : "e.g. Employer, Tenant, Bank interest"} />
          </Field>
          {methodLocked ? (
            <div>
              <span className="mb-1.5 block text-[13px] font-semibold text-ink-2">{form.direction === "DEBIT" ? "Paid with" : "Received via"}</span>
              <p className="flex h-11 items-center rounded-xl bg-surface-2 px-3 text-sm text-ink-2">
                Cash — automatic for this account
              </p>
            </div>
          ) : (
          <Field label={form.direction === "DEBIT" ? "Paid with" : "Received via"} htmlFor="m-method">
            <Select id="m-method" value={form.paymentProvider ? `UPI:${form.paymentProvider}` : form.paymentMethod}
              onChange={(e) => {
                setMethodTouched(true);
                const v = e.target.value;
                if (v.startsWith("UPI:")) set({ paymentMethod: "UPI", paymentProvider: v.slice(4) });
                else set({ paymentMethod: v, paymentProvider: "" });
              }}>
              {account?.type === "CREDIT_CARD" ? (<>
                <option value="CARD">Credit card</option>
                <optgroup label="UPI (RuPay credit card)">
                  <option value="UPI">UPI (any app)</option>
                  {UPI_APPS.map((app) => <option key={app} value={`UPI:${app}`}>{app}</option>)}
                </optgroup>
              </>) : (<>
                <optgroup label="UPI">
                  <option value="UPI">UPI (any app)</option>
                  {UPI_APPS.map((app) => <option key={app} value={`UPI:${app}`}>{app}</option>)}
                </optgroup>
                <option value="CARD">Debit card</option>
                <option value="IMPS">IMPS</option>
                <option value="NEFT">NEFT</option>
                <option value="NACH">Auto-debit (NACH)</option>
                <option value="CHEQUE">Cheque</option>
                <option value="OTHER">Other</option>
              </>)}
            </Select>
          </Field>
          )}
          {!defaultUpiApp && form.paymentMethod === "UPI" && (
            <p className="text-[13px] text-ink-2 sm:col-span-2">Pick your UPI app once — Arth will remember it as your default (change anytime in Settings → Payments).</p>
          )}
          <Field label="Date" htmlFor="m-date">
            <Input id="m-date" type="date" value={form.date} max={isoDay(new Date())} onChange={(e) => set({ date: e.target.value })} />
          </Field>
          <Field label="Time (optional)" htmlFor="m-time">
            <Input id="m-time" type="time" value={form.time} onChange={(e) => set({ time: e.target.value })} />
          </Field>
          <div className="sm:col-span-2">
            <span className="mb-1.5 block text-[13px] font-semibold text-ink-2">Category (optional: leave empty to review later)</span>
            <CategoryPicker categories={categories} kind={form.direction === "DEBIT" ? "EXPENSE" : "INCOME"} value={form.categoryId || null} compact usage={usage.data?.categories} suggestedId={autoCategoryPath ? form.categoryId : null}
              onChange={(id) => { setCategoryTouched(true); setAutoCategoryPath(null); set({ categoryId: id === form.categoryId ? "" : id }); }} />
            {autoCategoryPath && form.categoryId && (
              <p className="mt-1.5 text-[13px] text-ink-2">Arth knows this one: filed under <span className="font-semibold text-ink">{autoCategoryPath}</span>. Tap another category to change it.</p>
            )}
          </div>
          <Field label="Note" htmlFor="m-note">
            <Input id="m-note" placeholder={form.direction === "DEBIT" ? "e.g. Weekly sabzi" : "e.g. December salary"} value={form.notes} onChange={(e) => { set({ notes: e.target.value }); autoSuggest(form.merchant, e.target.value, form.direction); }} />
          </Field>
        </div>
        <Button className="mt-5 w-full" disabled={!form.amount || Number(form.amount) <= 0 || !form.accountId || create.isPending}
          onClick={() => create.mutate({
            ...form, time: form.time ? form.time + ":00" : null, categoryId: form.categoryId || null, merchant: form.merchant.trim() || null, notes: form.notes.trim() || null,
            paymentProvider: form.paymentProvider || null,
          }, {
            onSuccess: () => { rememberMethod(form.accountId, form.paymentMethod as never, form.paymentProvider);
              if (!defaultUpiApp && form.paymentMethod === "UPI" && form.paymentProvider) {
                api.put("/preferences", { defaultUpiApp: form.paymentProvider }).catch(() => undefined);
              }
              toast.success("Transaction added"); onOpenChange(false); set({ amount: "", merchant: "", notes: "", categoryId: "" }); },
            onError: (e) => toast.error(errorText(e)),
          })}>
          {form.direction === "DEBIT" ? "Add expense" : "Add income"}
        </Button>
        </>)}
        </>)}
      </DialogContent>
    </Dialog>
  );
}

/** Transfer between two of your own accounts: both sides are recorded and linked in one step. */
function TransferFields({ accounts, defaultFrom, defaultDate, onDone }: { accounts: Account[]; defaultFrom: string; defaultDate?: string; onDone: () => void }) {
  const invalidate = useInvalidateMoney();
  const banks = accounts;
  const firstOther = (id: string) => banks.find((a) => a.id !== id)?.id ?? "";
  const from0 = banks.some((a) => a.id === defaultFrom) && banks.find((a) => a.id === defaultFrom)?.type !== "CASH" ? defaultFrom : banks[0]?.id ?? "";
  const [f, setF] = useState({ from: from0, to: firstOther(from0), amount: "", date: defaultDate ?? isoDay(new Date()), time: "", method: "UPI", notes: "" });
  const [busy, setBusy] = useState(false);
  const set = (p: Partial<typeof f>) => setF((x) => ({ ...x, ...p }));
  const same = f.from === f.to;

  if (banks.length < 2) {
    return <p className="rounded-2xl bg-surface-2 p-4 text-sm text-ink-2">Add a second account first (Accounts), then you can move money between them.</p>;
  }

  async function save() {
    setBusy(true);
    try {
      const r = await api.post<{ matchedExisting: boolean }>("/transactions/transfer", {
        fromAccountId: f.from, toAccountId: f.to, amount: f.amount, date: f.date, time: f.time ? f.time + ":00" : null,
        paymentMethod: f.method, notes: f.notes || null,
      });
      invalidate();
      toast.success(r.matchedExisting ? "Transfer recorded and matched with the money-in already in the other account" : "Transfer recorded");
      onDone();
    } catch (e) {
      toast.error(errorText(e));
    } finally {
      setBusy(false);
    }
  }

  const name = (id: string) => banks.find((a) => a.id === id)?.name ?? "";
  return (
    <>
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="Amount (₹)" htmlFor="t-amount">
          <AmountInput id="t-amount" className="num text-lg" value={f.amount} placeholder="0.00" onValueChange={(v) => set({ amount: v })} />
        </Field>
        <Field label="Sent via" htmlFor="t-method">
          <Select id="t-method" value={f.method} onChange={(e) => set({ method: e.target.value })}>
            {[["UPI", "UPI"], ["IMPS", "IMPS"], ["NEFT", "NEFT"], ["RTGS", "RTGS"], ["CASH", "Cash (withdrawn or deposited)"], ["OTHER", "Other"]].map(([v, l]) => <option key={v} value={v}>{l}</option>)}
          </Select>
        </Field>
        <Field label="From" htmlFor="t-from">
          <Select id="t-from" value={f.from} onChange={(e) => set({ from: e.target.value, to: e.target.value === f.to ? firstOther(e.target.value) : f.to })}>
            {banks.map((a) => <option key={a.id} value={a.id}>{a.name}</option>)}
          </Select>
        </Field>
        <Field label="To" htmlFor="t-to">
          <Select id="t-to" value={f.to} onChange={(e) => set({ to: e.target.value })}>
            {banks.map((a) => <option key={a.id} value={a.id} disabled={a.id === f.from}>{a.name}</option>)}
          </Select>
        </Field>
        <Field label="Date" htmlFor="t-date">
          <Input id="t-date" type="date" value={f.date} max={isoDay(new Date())} onChange={(e) => set({ date: e.target.value })} />
        </Field>
        <Field label="Time (optional)" htmlFor="t-time">
          <Input id="t-time" type="time" value={f.time} onChange={(e) => set({ time: e.target.value })} />
        </Field>
        <div className="sm:col-span-2">
          <Field label="Note (optional)" htmlFor="t-note">
            <Input id="t-note" value={f.notes} onChange={(e) => set({ notes: e.target.value })} placeholder="e.g. to savings, card bill" />
          </Field>
        </div>
      </div>
      {f.amount && !same && (
        <p className="mt-4 rounded-2xl bg-surface-2 px-4 py-3 text-sm text-ink-2">
          <span className="num font-semibold text-out">−{inr(Number(f.amount))}</span> from {name(f.from)}, <span className="num font-semibold text-in">+{inr(Number(f.amount))}</span> to {name(f.to)}
        </p>
      )}
      <Button className="mt-5 w-full" disabled={busy || !f.amount || Number(f.amount) <= 0 || same || !f.from || !f.to} onClick={save}>
        {busy ? "Saving…" : "Record transfer"}
      </Button>
    </>
  );
}
