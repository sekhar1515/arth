import type { Metadata } from "next";
import Link from "next/link";
import { LegalPage, LegalSection } from "@/components/legal-page";

export const metadata: Metadata = { title: "Terms" };

export default function TermsPage() {
  return (
    <LegalPage title="Terms of use">
      <p>
        Arth is a personal project run by an individual for themselves and a small number of invited
        family and friends. By creating an account you agree to these terms and the{" "}
        <Link href="/privacy" className="font-medium text-peacock hover:underline">privacy page</Link>.
        If you don&apos;t agree, please don&apos;t sign up — or delete your account from Settings.
      </p>

      <LegalSection heading="What Arth is — and isn't">
        <p>
          Arth helps you collect, categorise and understand your own money. It is not a bank, broker,
          payment service or financial adviser, and nothing in it is financial advice. Figures can be
          wrong or out of date: imports depend on the files and alerts you feed it, and fund/stock
          prices come from public AMFI, NSE and BSE files that may be delayed or missing. Always
          check anything that matters against your bank, card or broker statements before acting on it.
        </p>
      </LegalSection>

      <LegalSection heading="No warranty, limited availability">
        <p>
          Arth is provided &ldquo;as is&rdquo;, with no warranty of any kind. It runs on free hosting,
          so it may be slow, asleep, unavailable, or discontinued at any time, and data could be lost
          despite backups. Keep your own copies of anything important — Settings → Your data exports
          everything as JSON. To the extent the law permits, the operator is not liable for losses
          arising from using Arth, from errors in its figures, or from downtime or data loss.
        </p>
      </LegalSection>

      <LegalSection heading="Your responsibilities">
        <ul className="list-disc space-y-1 pl-5">
          <li>Keep your password (and invite code) to yourself; you&apos;re responsible for activity on your account. Turn on two-step sign-in if you can.</li>
          <li>Only add data that is yours, or that you have permission to add (for example, a parent&apos;s holdings they asked you to track).</li>
          <li>Don&apos;t misuse the server: no attacking, scraping, spamming, trying to access other people&apos;s data, or anything unlawful.</li>
          <li>You must be 18 or older, or use Arth only with a parent or guardian&apos;s involvement.</li>
        </ul>
      </LegalSection>

      <LegalSection heading="Accounts and ending use">
        <p>
          Sign-up is invite-only, and the operator may suspend or remove accounts — for misuse, or
          because the project is being wound down — ideally with notice and a chance to export first.
          You can delete your account at any time from Settings → Your data.
        </p>
      </LegalSection>

      <LegalSection heading="Changes and contact">
        <p>
          These terms may change; the date at the top will move, and the operator will try to flag
          material changes in the app or by e-mail. Continuing to use Arth after a change means you
          accept it. The laws of India apply. Questions go to the operator who invited you; software
          bugs can be reported on{" "}
          <a href="https://github.com/sekhar1515/arth/issues" className="font-medium text-peacock hover:underline">
            GitHub issues
          </a>{" "}
          (public — never post personal or financial details there).
        </p>
      </LegalSection>
    </LegalPage>
  );
}
