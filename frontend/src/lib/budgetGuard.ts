/** Money guard settings (GET/PUT /api/v1/orgs/{orgId}/budget-guard). Mirrors BudgetGuard.java. */
export type BudgetGuard = {
  enabled: boolean;
  autoPause: boolean;
  targetCostPerLead: number;
  pauseAfterSpend: number;
  recent: { campaignId: string; name: string; rule: "no_leads" | "costly_leads"; action: "paused" | "warned"; spend: number; at: string }[];
};

/** ₹ with Indian grouping, no decimals. */
export function rupees(n: number): string {
  return `₹${Math.round(n).toLocaleString("en-IN")}`;
}

/** The two rules in plain words, for the amount the dealer chose. */
export function guardSummary(g: { autoPause: boolean; targetCostPerLead: number }): string[] {
  const t = g.targetCostPerLead;
  return [
    `${g.autoPause ? "Pause" : "Warn me about"} a campaign that spends ${rupees(t * 3)} and gets no lead.`,
    `Warn me when leads cost more than ${rupees(t * 2.5)} each.`,
    "New campaigns get 2 days to settle in first, and you hear about each problem once.",
  ];
}
