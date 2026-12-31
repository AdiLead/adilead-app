import { describe, expect, it } from "vitest";
import { guardSummary, rupees } from "./budgetGuard";

describe("money guard", () => {
  it("explains the rules for the dealer's own amount", () => {
    const lines = guardSummary({ autoPause: true, targetCostPerLead: 600 });
    expect(lines[0]).toBe("Pause a campaign that spends ₹1,800 and gets no lead.");
    expect(lines[1]).toBe("Warn me when leads cost more than ₹1,500 each.");
    expect(guardSummary({ autoPause: false, targetCostPerLead: 1000 })[0]).toBe(
      "Warn me about a campaign that spends ₹3,000 and gets no lead.",
    );
  });

  it("formats rupees the Indian way", () => {
    expect(rupees(125000)).toBe("₹1,25,000");
    expect(rupees(1799.6)).toBe("₹1,800");
  });
});
