import Link from "next/link";

/** Shared shell for the public /privacy and /terms pages (reachable without signing in). */
export function LegalPage({ title, children }: { title: string; children: React.ReactNode }) {
  return (
    <main className="mx-auto w-full max-w-2xl px-6 py-12">
      <Link href="/login" className="text-sm font-semibold text-peacock hover:underline">
        ← Arth
      </Link>
      <h1 className="mt-6 font-display text-3xl font-semibold tracking-tight">{title}</h1>
      <p className="mt-1 text-sm text-ink-3">Last updated 22 December 2026</p>
      <div className="mt-8 space-y-8 text-[15px] leading-relaxed text-ink-2">{children}</div>
      <footer className="mt-12 border-t border-line pt-6 text-sm text-ink-3">
        <Link href="/privacy" className="font-medium text-peacock hover:underline">Privacy</Link>
        {" · "}
        <Link href="/terms" className="font-medium text-peacock hover:underline">Terms</Link>
        {" · "}
        <Link href="/login" className="font-medium text-peacock hover:underline">Sign in</Link>
      </footer>
    </main>
  );
}

export function LegalSection({ heading, children }: { heading: string; children: React.ReactNode }) {
  return (
    <section>
      <h2 className="font-display text-lg font-semibold text-ink">{heading}</h2>
      <div className="mt-2 space-y-3">{children}</div>
    </section>
  );
}
