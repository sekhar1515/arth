import type { AccountType, PaymentMethod } from "@/types/api";

/**
 * Sensible payment method per account type. A credit-card account is always
 * paid by card and a cash account always in cash — asking is redundant, so
 * those are locked. Bank/wallet default to UPI (how most payments happen).
 */
export function defaultMethodForAccount(type: AccountType | undefined): PaymentMethod {
  switch (type) {
    case "CREDIT_CARD": return "CARD";
    case "CASH": return "CASH";
    default: return "UPI";
  }
}

/**
 * Cash accounts have exactly one possible method; hide the picker.
 * Credit cards keep options: Card, or UPI for RuPay credit cards.
 */
export function isMethodLocked(type: AccountType | undefined): boolean {
  return type === "CASH";
}

export interface RememberedMethod { method: PaymentMethod; provider: string }

const key = (accountId: string) => `arth:last-payment:${accountId}`;

/** Last method+app used for this account, so repeat entry is zero-tap. */
export function rememberedMethod(accountId: string, type: AccountType | undefined): RememberedMethod {
  const fallback = { method: defaultMethodForAccount(type), provider: "" };
  if (isMethodLocked(type)) return fallback;
  try {
    const raw = localStorage.getItem(key(accountId));
    if (!raw) return fallback;
    const parsed = JSON.parse(raw) as Partial<RememberedMethod>;
    if (!parsed.method || parsed.method === "CASH") return fallback;
    if (type === "CREDIT_CARD" && parsed.method !== "CARD" && parsed.method !== "UPI") return fallback;
    return { method: parsed.method, provider: parsed.provider ?? "" };
  } catch {
    return fallback;
  }
}

export function rememberMethod(accountId: string, method: PaymentMethod, provider: string) {
  try {
    localStorage.setItem(key(accountId), JSON.stringify({ method, provider }));
  } catch {
    // Private mode etc. — remembering is a nicety, never block entry.
  }
}
