import { describe, expect, it, vi } from "vitest";
import {
  COMBINED_API_PROXY_TARGET,
  LOCAL_API_PROXY_FALLBACK,
  resolveApiProxyTarget,
} from "./apiProxyTarget";

describe("resolveApiProxyTarget", () => {
  it("prefers an explicit API_PROXY_TARGET and strips a trailing slash", () => {
    expect(
      resolveApiProxyTarget({
        API_PROXY_TARGET: "https://api.adilead.com/",
        NEXT_PUBLIC_API_BASE_URL: "/api-proxy",
        RENDER: "true",
      }),
    ).toBe("https://api.adilead.com");
  });

  it("uses an absolute NEXT_PUBLIC_API_BASE_URL when API_PROXY_TARGET is unset", () => {
    expect(
      resolveApiProxyTarget({
        NEXT_PUBLIC_API_BASE_URL: "http://127.0.0.1:43127/",
      }),
    ).toBe("http://127.0.0.1:43127");
  });

  it("keeps the local fallback for laptop builds", () => {
    expect(
      resolveApiProxyTarget({
        NEXT_PUBLIC_API_BASE_URL: "/api-proxy",
        NODE_ENV: "development",
      }),
    ).toBe(LOCAL_API_PROXY_FALLBACK);
  });

  it("fails loudly on Render when the proxy target is missing", () => {
    const error = vi.spyOn(console, "error").mockImplementation(() => {});
    expect(() =>
      resolveApiProxyTarget({
        NEXT_PUBLIC_API_BASE_URL: "/api-proxy",
        NODE_ENV: "production",
        RENDER: "true",
      }),
    ).toThrow(/API_PROXY_TARGET is unset/);
    expect(error).toHaveBeenCalled();
    error.mockRestore();
  });

  it("fails when API_PROXY_REQUIRE_TARGET is set", () => {
    const error = vi.spyOn(console, "error").mockImplementation(() => {});
    expect(() =>
      resolveApiProxyTarget({
        NEXT_PUBLIC_API_BASE_URL: "/api-proxy",
        API_PROXY_REQUIRE_TARGET: "1",
      }),
    ).toThrow(/https:\/\/api\.adilead\.com/);
    error.mockRestore();
  });

  it("still accepts the combined-image loopback target when it is explicit", () => {
    expect(
      resolveApiProxyTarget({
        API_PROXY_TARGET: COMBINED_API_PROXY_TARGET,
        NEXT_PUBLIC_API_BASE_URL: "/api-proxy",
        RENDER: "true",
      }),
    ).toBe(COMBINED_API_PROXY_TARGET);
  });
});
