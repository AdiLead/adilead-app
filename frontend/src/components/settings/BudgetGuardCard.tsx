"use client";

import { useEffect, useState } from "react";
import { api, ApiError } from "@/lib/api";
import { ErrorBanner } from "@/components/ui";
import { type BudgetGuard, guardSummary, rupees } from "@/lib/budgetGuard";

/**
 * Money guard: one switch, one choice (pause or just warn) and one number. AdiLead pauses a live
 * campaign that spends 3× a normal lead's cost with no lead, and warns when leads get costly.
 */
export function BudgetGuardCard({ orgId, token, canEdit }: { orgId: string; token: string; canEdit: boolean }) {
  const [saved, setSaved] = useState<BudgetGuard | null>(null);
  const [form, setForm] = useState<{ enabled: boolean; autoPause: boolean; target: string } | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [done, setDone] = useState(false);

  useEffect(() => {
    let cancelled = false;
    api<BudgetGuard>(`/api/v1/orgs/${orgId}/budget-guard`, { token })
      .then((g) => {
        if (!cancelled) setSaved(g);
      })
      .catch((e) => {
        if (!cancelled) setError(e instanceof ApiError ? e.message : "Couldn't load the money guard.");
      });
    return () => {
      cancelled = true;
    };
  }, [orgId, token]);

  const f = form ?? (saved ? { enabled: saved.enabled, autoPause: saved.autoPause, target: String(saved.targetCostPerLead) } : null);
  const dirty =
    !!form &&
    !!saved &&
    (form.enabled !== saved.enabled || form.autoPause !== saved.autoPause || Number(form.target) !== saved.targetCostPerLead);
  const target = Number(f?.target);

  function patch(p: Partial<NonNullable<typeof f>>) {
    if (!f) return;
    setDone(false);
    setForm({ ...f, ...p });
  }

  async function save() {
    if (!f) return;
    setBusy(true);
    setError("");
    try {
      const out = await api<BudgetGuard>(`/api/v1/orgs/${orgId}/budget-guard`, {
        method: "PUT",
        token,
        body: { enabled: f.enabled, autoPause: f.autoPause, targetCostPerLead: f.target },
      });
      setSaved(out);
      setForm(null);
      setDone(true);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "Couldn't save. Try again.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <section className="panel space-y-4 p-5" aria-labelledby="money-guard-title">
      <div>
        <h2 id="money-guard-title" className="font-display text-xl font-semibold">
          Money guard
        </h2>
        <p className="muted mt-0.5 text-sm">AdiLead watches your live campaigns so money isn&apos;t wasted on ads that bring no leads.</p>
      </div>
      {error ? <ErrorBanner message={error} /> : null}
      {!f ? (
        <p className="text-sm text-ink-mute">Loading…</p>
      ) : (
        <>
          <label className="flex items-start gap-2 text-sm">
            <input type="checkbox" className="mt-0.5" checked={f.enabled} disabled={!canEdit} onChange={(e) => patch({ enabled: e.target.checked })} />
            <span>Watch my campaigns</span>
          </label>

          {f.enabled ? (
            <>
              <label className="block text-sm">
                <span className="label">A good lead costs me about</span>
                <span className="mt-1 flex items-center gap-2">
                  <span className="text-ink-mute">₹</span>
                  <input
                    type="number"
                    inputMode="numeric"
                    min={50}
                    step={50}
                    className="field w-32"
                    value={f.target}
                    disabled={!canEdit}
                    onChange={(e) => patch({ target: e.target.value })}
                  />
                </span>
                <span className="mt-1 block text-xs text-ink-mute">Property ads usually get leads for ₹150–600.</span>
              </label>

              <label className="flex items-start gap-2 text-sm">
                <input type="checkbox" className="mt-0.5" checked={f.autoPause} disabled={!canEdit} onChange={(e) => patch({ autoPause: e.target.checked })} />
                <span>
                  Pause automatically
                  <span className="block text-xs text-ink-mute">Untick to get a warning instead, and decide yourself.</span>
                </span>
              </label>

              {target > 0 ? (
                <ul className="list-disc space-y-1 pl-5 text-sm text-ink">
                  {guardSummary({ autoPause: f.autoPause, targetCostPerLead: target }).map((line) => (
                    <li key={line}>{line}</li>
                  ))}
                </ul>
              ) : null}
            </>
          ) : (
            <p className="text-sm text-ink-mute">Off. Campaigns keep spending until you pause them yourself.</p>
          )}

          {saved?.recent.length ? (
            <div>
              <p className="label">Recently</p>
              <ul className="mt-1 space-y-1 text-sm">
                {saved.recent.map((r) => (
                  <li key={`${r.campaignId}-${r.rule}`} className="text-ink">
                    {r.action === "paused" ? "Paused" : "Warned about"} <b>{r.name}</b>{" "}
                    <span className="text-ink-mute">
                      · {r.rule === "no_leads" ? `${rupees(r.spend)} spent, no leads` : "costly leads"} ·{" "}
                      {new Date(r.at).toLocaleDateString("en-IN", { day: "numeric", month: "short" })}
                    </span>
                  </li>
                ))}
              </ul>
            </div>
          ) : null}

          <div className="flex flex-wrap items-center gap-3">
            <button type="button" className="btn-signal" disabled={!canEdit || busy || !dirty} onClick={() => void save()}>
              {busy ? "Saving…" : "Save money guard"}
            </button>
            {done && !dirty ? <span className="text-sm text-emerald-700">✓ Saved.</span> : null}
            {!canEdit ? <span className="text-sm text-ink-mute">Ask an owner or manager to change this.</span> : null}
          </div>
        </>
      )}
    </section>
  );
}
