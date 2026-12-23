"use client";

/** Last-resort error page: replaces the root layout, so it carries its own html/body and inline styles. */
export default function GlobalError({ reset }: { error: Error & { digest?: string }; reset: () => void }) {
  return (
    <html lang="en-IN">
      <body style={{ fontFamily: "system-ui, sans-serif", margin: 0, padding: "3rem 1.5rem", lineHeight: 1.6 }}>
        <main style={{ maxWidth: "28rem", margin: "0 auto" }}>
          <h1 style={{ fontSize: "1.75rem", margin: "0 0 0.75rem" }}>Something went wrong</h1>
          <p style={{ margin: "0 0 1.5rem" }}>
            Arth hit an unexpected error. Your data is stored on the server and is not affected by this.
            Try reloading; if it keeps happening, wait a minute and try again.
          </p>
          <button
            onClick={reset}
            style={{
              fontSize: "1rem",
              fontWeight: 600,
              padding: "0.65rem 1.4rem",
              borderRadius: "999px",
              border: "none",
              cursor: "pointer",
            }}
          >
            Try again
          </button>
        </main>
      </body>
    </html>
  );
}
