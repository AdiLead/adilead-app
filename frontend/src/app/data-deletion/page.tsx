import type { Metadata } from "next";
import Link from "next/link";
import { Logo } from "@/components/brand/Logo";
import {
  META_DATA_DELETION_CALLBACK_URL,
  META_DATA_DELETION_STATUS_URL,
  PRIVACY_EMAIL,
  PRIVACY_URL,
} from "@/lib/compliance";

export const metadata: Metadata = {
  title: "Data deletion — AdiLead",
  description:
    "How to delete Meta / Facebook connected data from AdiLead, and how automated Meta deletion callbacks work.",
};

export default function DataDeletionPage() {
  return (
    <main className="min-h-screen bg-orbit px-4 py-12">
      <article className="panel mx-auto max-w-2xl animate-rise p-8 leading-relaxed">
        <Logo height={36} />
        <h1 className="mt-4 font-display text-3xl font-bold tracking-tight">Data deletion</h1>
        <p className="mt-2 text-sm text-ink-mute">
          Use this page as the Meta App “Data deletion instructions URL”.
        </p>

        <h2 className="mt-8 font-display text-xl font-semibold">Delete Meta-linked data in AdiLead</h2>
        <ol className="mt-2 list-decimal space-y-2 pl-5 text-sm">
          <li>Sign in to AdiLead.</li>
          <li>
            Open <strong>Integrations → Meta</strong>.
          </li>
          <li>
            Click <strong>Disconnect</strong> (or <strong>Disconnect & reconnect Meta</strong> if
            tokens are unreadable).
          </li>
        </ol>
        <p className="mt-3 text-sm">
          That removes encrypted Meta access tokens and linked Business / Ad Account / Page / Pixel /
          Instant Form IDs for your organization. Your AdiLead login can remain unless you delete
          the account separately.
        </p>

        <h2 className="mt-8 font-display text-xl font-semibold">Delete via Facebook</h2>
        <p className="mt-2 text-sm">
          On Facebook → Settings → Apps and websites, remove AdiLead. Meta then POSTs a signed
          deletion request to our callback. We disconnect Meta data for that Facebook user and return
          a confirmation code with a status URL.
        </p>

        <h2 className="mt-8 font-display text-xl font-semibold">Technical callback (Meta servers)</h2>
        <p className="mt-2 break-all font-mono text-xs text-ink-mute">
          POST {META_DATA_DELETION_CALLBACK_URL}
        </p>
        <p className="mt-2 text-sm">
          Status:{" "}
          <code className="break-all text-xs">{META_DATA_DELETION_STATUS_URL}</code>
        </p>

        <h2 className="mt-8 font-display text-xl font-semibold">Contact</h2>
        <p className="mt-2 text-sm">
          Privacy questions:{" "}
          <a className="font-semibold text-signal-dim" href={`mailto:${PRIVACY_EMAIL}`}>
            {PRIVACY_EMAIL}
          </a>
        </p>

        <p className="mt-10 flex flex-wrap gap-4 text-sm">
          <a href={PRIVACY_URL} className="font-semibold text-signal-dim">
            Privacy Policy
          </a>
          <Link href="/terms" className="font-semibold text-signal-dim">
            Terms of Service
          </Link>
          <Link href="/" className="font-semibold text-signal-dim">
            ← Back to AdiLead
          </Link>
        </p>
      </article>
    </main>
  );
}
