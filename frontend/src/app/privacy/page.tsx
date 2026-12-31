import type { Metadata } from "next";
import { LegalPage, LegalSection } from "@/components/legal-page";

export const metadata: Metadata = { title: "Privacy" };

export default function PrivacyPage() {
  return (
    <LegalPage title="Privacy">
      <p>
        Arth is a personal project, run by an individual for themselves and a small number of invited
        family and friends — not by a company. This page explains, in plain language, what Arth stores
        and who else touches it. The person who gave you your invite is the operator of this server;
        questions about your data should go to them first.
      </p>

      <LegalSection heading="What Arth stores">
        <ul className="list-disc space-y-1 pl-5">
          <li>Your account: name, e-mail address, a hashed password (never the password itself), and, if you turn it on, your two-step sign-in secret, stored encrypted.</li>
          <li>The financial data you enter or import: accounts (names and last digits only), transactions, categories, budgets, holdings, loans, notes and the rules Arth learns from your answers.</li>
          <li>Your settings and notification preferences, plus in-app notifications.</li>
          <li>Security records: sign-in and password-reset events, and the IP address a password reset was requested from, used for rate limiting and abuse prevention.</li>
        </ul>
        <p>
          Arth never asks for or stores your UPI PIN, bank password, OTPs or full card numbers. If a
          statement or alert you import contains more than you meant to share, you can delete those
          rows in the app.
        </p>
      </LegalSection>

      <LegalSection heading="Why">
        <p>
          Only to run Arth for you: showing and categorising your money, refreshing prices, sending
          alerts you asked for, and keeping accounts secure. Your data is not sold, not used for
          advertising, and Arth includes no third-party analytics or advertising trackers. A session
          cookie keeps you signed in, and your light/dark theme choice is kept in your browser.
        </p>
      </LegalSection>

      <LegalSection heading="Who else processes it">
        <p>On the standard free hosting setup, these providers handle data on the operator&apos;s behalf:</p>
        <ul className="list-disc space-y-1 pl-5">
          <li><strong className="text-ink">Vercel</strong> — hosts the web app and passes requests to the API; keeps standard request logs.</li>
          <li><strong className="text-ink">Render</strong> — hosts the API server; keeps server logs.</li>
          <li><strong className="text-ink">Neon</strong> — hosts the PostgreSQL database where your data lives (Singapore region in the standard setup).</li>
          <li><strong className="text-ink">Brevo</strong> — sends e-mail (password resets and alerts you enable), so it sees your e-mail address and the message content.</li>
          <li><strong className="text-ink">OpenAI</strong> — only when configured and you opt in, receives your assistant question and Arth&apos;s local answer, which may include financial details. Review the operator&apos;s and OpenAI&apos;s current data-handling terms before enabling it.</li>
        </ul>
        <p>
          Fund NAVs and stock closing prices are downloaded from AMFI, NSE and BSE public files; no
          personal data is sent to them. If this server is self-hosted instead, the operator can tell
          you what replaces the providers above.
        </p>
      </LegalSection>

      <LegalSection heading="Your control">
        <ul className="list-disc space-y-1 pl-5">
          <li><strong className="text-ink">See and export:</strong> everything is visible in the app, and Settings → Your data downloads a full JSON export.</li>
          <li><strong className="text-ink">Correct:</strong> edit or delete transactions, accounts and holdings in the app at any time.</li>
          <li><strong className="text-ink">Delete:</strong> Settings → Your data deletes your account and its data. Copies in the operator&apos;s backups disappear as those backups are rotated; provider logs expire on the providers&apos; schedules.</li>
          <li><strong className="text-ink">Stop:</strong> you can stop using Arth at any time, and ask the operator to delete your account if you can no longer sign in.</li>
        </ul>
        <p>
          This is written with India&apos;s Digital Personal Data Protection Act in mind: your data is
          used for the purpose you signed up for, and you can ask the operator to access, correct or
          erase it, or raise a grievance with them. Arth is not directed at children.
        </p>
      </LegalSection>

      <LegalSection heading="Security, honestly">
        <p>
          Passwords are hashed, sign-in uses an httpOnly cookie over HTTPS, sign-ups are invite-only,
          and two-step sign-in is available. That said, this is a personal project on free hosting —
          no system is perfectly secure, so don&apos;t put anything in Arth you couldn&apos;t afford to
          have exposed, and use a password you don&apos;t reuse elsewhere.
        </p>
      </LegalSection>

      <LegalSection heading="Changes and contact">
        <p>
          If this page changes in a way that matters, the operator will try to tell you in the app or
          by e-mail. For bugs and questions about the software, use{" "}
          <a href="https://github.com/sekhar1515/arth/issues" className="font-medium text-peacock hover:underline">
            GitHub issues
          </a>{" "}
          — but never post personal or financial details there, as issues are public. For anything
          about your own data, contact the operator directly.
        </p>
      </LegalSection>
    </LegalPage>
  );
}
