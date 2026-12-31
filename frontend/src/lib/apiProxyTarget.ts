/** Local Spring default used by split `next dev` / `next start` on a laptop. */
export const LOCAL_API_PROXY_FALLBACK = "http://127.0.0.1:43127";

/** Combined Render Docker image proxies to Spring on the same container. */
export const COMBINED_API_PROXY_TARGET = "http://127.0.0.1:8081";

type EnvLike = Record<string, string | undefined>;

function trimSlash(value: string | undefined): string {
  return (value || "").trim().replace(/\/$/, "");
}

function isAbsoluteHttpUrl(value: string): boolean {
  return value.startsWith("http://") || value.startsWith("https://");
}

function isHostedProduction(env: EnvLike): boolean {
  return (
    env.RENDER === "true" ||
    Boolean(env.RENDER_SERVICE_ID) ||
    Boolean(env.RENDER_EXTERNAL_URL) ||
    env.API_PROXY_REQUIRE_TARGET === "1"
  );
}

/**
 * Resolve the Next.js rewrite destination for `/api-proxy/*`.
 *
 * Hosted production must not silently fall back to localhost: the split
 * `app.adilead.com` service has no Spring on 43127, and Next answers that
 * failure with a bare 500 `Internal Server Error`.
 */
export function resolveApiProxyTarget(env: EnvLike = process.env): string {
  const explicit = trimSlash(env.API_PROXY_TARGET);
  if (explicit) {
    return explicit;
  }

  const publicApi = trimSlash(env.NEXT_PUBLIC_API_BASE_URL);
  if (isAbsoluteHttpUrl(publicApi)) {
    return publicApi;
  }

  if (isHostedProduction(env)) {
    const message =
      "API_PROXY_TARGET is unset and NEXT_PUBLIC_API_BASE_URL is not an absolute URL. " +
      "Refusing to proxy /api-proxy to " +
      LOCAL_API_PROXY_FALLBACK +
      ". Set API_PROXY_TARGET to the backend origin " +
      "(split production frontend: https://api.adilead.com; combined Docker: " +
      COMBINED_API_PROXY_TARGET +
      ") and NEXT_PUBLIC_API_BASE_URL=/api-proxy.";
    console.error(message);
    throw new Error(message);
  }

  if (env.NODE_ENV === "production") {
    console.warn(
      "API_PROXY_TARGET is unset; using local fallback " +
        LOCAL_API_PROXY_FALLBACK +
        ". Hosted production must set API_PROXY_TARGET.",
    );
  }

  return LOCAL_API_PROXY_FALLBACK;
}
