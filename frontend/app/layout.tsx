import "./globals.css";
import React from "react";

export const metadata = {
  title: "JobFlow",
  description: "Concurrent Task Processing System",
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en">
      <body className="min-h-screen bg-zinc-50 text-zinc-900">
        <div className="mx-auto max-w-6xl px-4 py-6">
          <header className="flex items-center justify-between gap-4">
            <div className="flex items-center gap-3">
              <div className="h-10 w-10 rounded-2xl bg-zinc-900" />
              <div>
                <div className="text-lg font-semibold">JobFlow</div>
                <div className="text-sm text-zinc-600">Async jobs • Workers • Live updates</div>
              </div>
            </div>
            <a
              className="text-sm text-zinc-700 hover:text-zinc-900"
              href="https://github.com/"
              target="_blank"
              rel="noreferrer"
              title="Replace with your repo URL"
            >
              GitHub ↗
            </a>
          </header>

          <main className="mt-6">{children}</main>

          <footer className="mt-10 border-t pt-6 text-xs text-zinc-500">
            Built for system design interviews: queue decoupling, backpressure, retries, idempotency, observability.
          </footer>
        </div>
      </body>
    </html>
  );
}
