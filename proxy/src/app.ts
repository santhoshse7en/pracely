import type { Env } from "./types.js";
import { trackDtdc } from "./dtdc.js";
import type { RateLimiter } from "./rateLimit.js";

/**
 * Shared request handler — used by the Node server (no Cloudflare).
 *
 * Privacy: no shipment history DB · no user IDs · AWB in → JSON out.
 * There are no CORS headers on purpose: only the app calls this, never a website.
 */
export async function handleRequest(
  request: Request,
  env: Env,
  client: string,
  limiter: RateLimiter,
): Promise<Response> {
  const url = new URL(request.url);

  if (url.pathname === "/health" && request.method === "GET") {
    return json({ ok: true, service: "pracely-proxy" }, 200);
  }

  if (url.pathname === "/v1/track/dtdc" && request.method === "GET") {
    const waitSeconds = limiter.check(client);
    if (waitSeconds > 0) {
      return json({ ok: false, error: "rate_limited", message: "Too many requests" }, 429, {
        "retry-after": String(waitSeconds),
      });
    }
    const awb = url.searchParams.get("awb") ?? url.searchParams.get("trackingNumber") ?? "";
    return trackDtdc(awb, env);
  }

  return json({ ok: false, error: "not_found", message: "Unknown route" }, 404);
}

function json(data: unknown, status: number, headers: Record<string, string> = {}): Response {
  return new Response(JSON.stringify(data), {
    status,
    headers: { "content-type": "application/json; charset=utf-8", ...headers },
  });
}
