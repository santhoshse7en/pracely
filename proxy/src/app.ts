import type { Env } from "./types.js";
import { trackDtdc } from "./dtdc.js";

/**
 * Shared request handler — used by the Node server (no Cloudflare).
 *
 * Privacy: no shipment history DB · no user IDs · AWB in → JSON out.
 */
export async function handleRequest(request: Request, env: Env): Promise<Response> {
  const url = new URL(request.url);

  if (request.method === "OPTIONS") {
    return new Response(null, { status: 204, headers: corsHeaders() });
  }

  if (url.pathname === "/health" && request.method === "GET") {
    return withCors(
      new Response(JSON.stringify({ ok: true, service: "pracely-proxy" }), {
        headers: { "content-type": "application/json; charset=utf-8" },
      }),
    );
  }

  if (url.pathname === "/v1/track/dtdc" && request.method === "GET") {
    const awb = url.searchParams.get("awb") ?? url.searchParams.get("trackingNumber") ?? "";
    return withCors(await trackDtdc(awb, env));
  }

  return withCors(
    new Response(JSON.stringify({ ok: false, error: "not_found", message: "Unknown route" }), {
      status: 404,
      headers: { "content-type": "application/json; charset=utf-8" },
    }),
  );
}

function corsHeaders(): Record<string, string> {
  return {
    "access-control-allow-origin": "*",
    "access-control-allow-methods": "GET, OPTIONS",
    "access-control-allow-headers": "content-type, accept",
    "access-control-max-age": "86400",
  };
}

function withCors(response: Response): Response {
  const headers = new Headers(response.headers);
  for (const [k, v] of Object.entries(corsHeaders())) {
    headers.set(k, v);
  }
  return new Response(response.body, {
    status: response.status,
    statusText: response.statusText,
    headers,
  });
}
