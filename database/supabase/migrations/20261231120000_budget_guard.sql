-- Money guard: pauses a live campaign that spends without getting leads, and warns when leads
-- get too expensive. One settings row per org (no row = defaults: on, auto-pause, ₹600 a lead).
-- lo_budget_guard_events remembers what was already done per campaign and rule, so a problem is
-- acted on once (and again only after the same amount of new spend), never on every check.

CREATE TABLE IF NOT EXISTS lo_budget_guard (
  org_id TEXT PRIMARY KEY REFERENCES lo_orgs(id) ON DELETE CASCADE,
  enabled BOOLEAN NOT NULL DEFAULT TRUE,
  auto_pause BOOLEAN NOT NULL DEFAULT TRUE,
  target_cost_per_lead NUMERIC(12, 2) NOT NULL DEFAULT 600,
  updated_by TEXT,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS lo_budget_guard_events (
  org_id TEXT NOT NULL REFERENCES lo_orgs(id) ON DELETE CASCADE,
  campaign_id TEXT NOT NULL,
  rule TEXT NOT NULL,
  action TEXT NOT NULL,
  spend_at NUMERIC(12, 2) NOT NULL,
  results_at INTEGER NOT NULL DEFAULT 0,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  PRIMARY KEY (org_id, campaign_id, rule)
);

-- Backend access only (service role bypasses RLS); PostgREST client roles get nothing.
ALTER TABLE lo_budget_guard ENABLE ROW LEVEL SECURITY;
ALTER TABLE lo_budget_guard_events ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON TABLE lo_budget_guard FROM PUBLIC;
REVOKE ALL ON TABLE lo_budget_guard FROM anon;
REVOKE ALL ON TABLE lo_budget_guard FROM authenticated;
REVOKE ALL ON TABLE lo_budget_guard_events FROM PUBLIC;
REVOKE ALL ON TABLE lo_budget_guard_events FROM anon;
REVOKE ALL ON TABLE lo_budget_guard_events FROM authenticated;
GRANT ALL ON TABLE lo_budget_guard TO postgres;
GRANT ALL ON TABLE lo_budget_guard TO service_role;
GRANT ALL ON TABLE lo_budget_guard_events TO postgres;
GRANT ALL ON TABLE lo_budget_guard_events TO service_role;
