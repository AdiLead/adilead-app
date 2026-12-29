import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { describe, expect, it } from "vitest";
import DataDeletionPage from "@/app/data-deletion/page";
import PrivacyPage from "@/app/privacy/page";
import TermsPage from "@/app/terms/page";
import { AuthLayout } from "@/components/auth/AuthLayout";

const pages = {
  "data deletion": renderToStaticMarkup(createElement(DataDeletionPage)),
  privacy: renderToStaticMarkup(createElement(PrivacyPage)),
  terms: renderToStaticMarkup(createElement(TermsPage)),
};

describe("public privacy and data deletion pages", () => {
  it.each(Object.entries(pages))("%s uses AdiLead branding and the official contact", (_, html) => {
    expect(html).toContain('href="mailto:info@adilead.com"');
    expect(html.toLowerCase()).not.toMatch(/leadorbit|onrender\.com|gmail\.com/);
  });

  it("shows the production Meta callback and status URLs", () => {
    const html = pages["data deletion"];
    expect(html).toContain("POST https://api.adilead.com/api/v1/meta/facebook/data-deletion<");
    expect(html).toContain(
      "https://api.adilead.com/api/v1/meta/facebook/data-deletion/status/{confirmation_code}",
    );
  });

  it("links to the public AdiLead privacy and data deletion pages", () => {
    const auth = renderToStaticMarkup(createElement(AuthLayout, { title: "Sign in" } as Parameters<typeof AuthLayout>[0], null));
    for (const html of [pages["data deletion"], pages.terms, auth]) {
      expect(html).toContain('href="https://adilead.com/privacy"');
      expect(html).not.toContain('href="/privacy"');
    }
    expect(pages.privacy).toContain('href="https://adilead.com/data-deletion"');
  });
});
