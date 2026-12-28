"use client";

import { Logo } from "@/components/brand/Logo";
export function SessionCheckScreen({ label = "Checking session…" }: { label?: string }) {
  return (
    <div
      className="flex min-h-screen flex-col items-center justify-center bg-orbit px-6 text-ink"
      role="status"
      aria-live="polite"
    >
      <div className="flex flex-col items-center gap-4">
        <Logo height={40} />
        <div className="flex items-center gap-2.5 text-sm text-slate-mute">
          <span
            aria-hidden
            className="inline-block h-4 w-4 animate-spin rounded-full border-2 border-slate-line border-t-electric"
          />
          <span>{label}</span>
        </div>
      </div>
    </div>
  );
}
