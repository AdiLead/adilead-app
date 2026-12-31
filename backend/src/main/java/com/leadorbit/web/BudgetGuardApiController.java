package com.leadorbit.web;

import com.leadorbit.meta.BudgetGuard;
import com.leadorbit.security.AuthorizationService;
import com.leadorbit.store.BudgetGuardStore;
import com.leadorbit.store.LeadStore;
import com.leadorbit.store.UserStore;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Money guard settings (Settings → Money guard) and what it did lately. */
@RestController
public class BudgetGuardApiController {

  static final double MIN_TARGET = 50;
  static final double MAX_TARGET = 100_000;

  private final AuthorizationService authz;
  private final BudgetGuardStore store;
  private final LeadStore leads;
  private final UserStore users;

  public BudgetGuardApiController(
      AuthorizationService authz, BudgetGuardStore store, LeadStore leads, UserStore users) {
    this.authz = authz;
    this.store = store;
    this.leads = leads;
    this.users = users;
  }

  @GetMapping("/api/v1/orgs/{orgId}/budget-guard")
  public Map<String, Object> get(@PathVariable String orgId) {
    authz.requirePermission(orgId, "organization.view");
    return view(orgId, store.settings(orgId));
  }

  /** Owners, admins and anyone allowed to pause ads. */
  @PutMapping("/api/v1/orgs/{orgId}/budget-guard")
  public Map<String, Object> put(@PathVariable String orgId, @RequestBody Map<String, Object> body) {
    String userId =
        authz.requireAnyPermission(orgId, "organization.settings.manage", "ads.pause").userId();
    BudgetGuardStore.Settings current = store.settings(orgId);
    boolean enabled = flag(body.get("enabled"), current.enabled());
    boolean autoPause = flag(body.get("autoPause"), current.autoPause());
    double target = current.targetCostPerLead();
    if (body.get("targetCostPerLead") != null) {
      try {
        target = Double.parseDouble(String.valueOf(body.get("targetCostPerLead")).trim());
      } catch (NumberFormatException e) {
        throw new IllegalArgumentException("Enter the cost of a good lead in rupees, e.g. 600.");
      }
      if (target < MIN_TARGET || target > MAX_TARGET) {
        throw new IllegalArgumentException("Enter an amount between ₹50 and ₹1,00,000.");
      }
    }
    BudgetGuardStore.Settings saved =
        store.save(orgId, new BudgetGuardStore.Settings(enabled, autoPause, Math.round(target * 100) / 100.0), userId);
    users.audit(
        orgId,
        userId,
        "org.budget_guard.save",
        (enabled ? "on" : "off") + (autoPause ? ", auto-pause" : ", warn only") + ", target " + target);
    return view(orgId, saved);
  }

  private Map<String, Object> view(String orgId, BudgetGuardStore.Settings s) {
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("enabled", s.enabled());
    out.put("autoPause", s.autoPause());
    out.put("targetCostPerLead", s.targetCostPerLead());
    out.put("pauseAfterSpend", s.targetCostPerLead() * 3);
    Map<String, String> names = new HashMap<>();
    for (LeadStore.LaunchPlan p : leads.listLaunchPlans(orgId)) {
      if (p.metaCampaignId() != null) names.put(p.metaCampaignId(), p.name());
    }
    List<Map<String, Object>> recent = new ArrayList<>();
    for (BudgetGuardStore.Event e : store.recent(orgId, 5)) {
      Map<String, Object> r = new LinkedHashMap<>();
      r.put("campaignId", e.campaignId());
      r.put("name", names.getOrDefault(e.campaignId(), "A deleted campaign"));
      r.put("rule", e.rule());
      r.put("action", e.action());
      r.put("spend", e.spendAt());
      r.put("at", e.at().toString());
      recent.add(r);
    }
    out.put("recent", recent);
    out.put("rules", BudgetGuard.NO_LEADS + "," + BudgetGuard.COSTLY);
    return out;
  }

  private static boolean flag(Object v, boolean fallback) {
    if (v == null) return fallback;
    if (v instanceof Boolean b) return b;
    return "true".equalsIgnoreCase(String.valueOf(v).trim());
  }
}
