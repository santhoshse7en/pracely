import { normalizeDtdc, type DtdcUpstreamPayload } from "./normalize.js";
import { upstreamTimeout } from "./timeout.js";
import { tokenManagerFor } from "./tokenManager.js";
import type { Env, ProxyTrackFailure, ProxyTrackResponse } from "./types.js";

const AWB_LOOSE = /^[A-Za-z0-9]{8,20}$/;

function json(data: unknown, status = 200): Response {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "no-store",
    },
  });
}

function fail(error: ProxyTrackFailure["error"], message: string, status: number): Response {
  const body: ProxyTrackFailure = { ok: false, error, message };
  return json(body, status);
}

function trackHeaders(token: string, env: Env): Record<string, string> {
  const headers: Record<string, string> = {
    "content-type": "application/json",
    accept: "application/json",
    "x-access-token": token,
  };
  const apiKey = env.DTDC_API_KEY?.trim();
  if (apiKey) headers["api-key"] = apiKey;
  return headers;
}

async function callDtdcTrack(
  trackingNumber: string,
  token: string,
  env: Env,
): Promise<Response> {
  return fetch(env.DTDC_TRACK_URL, {
    method: "POST",
    headers: trackHeaders(token, env),
    body: JSON.stringify({
      trkType: "cnno",
      strcnno: trackingNumber,
      addtnlDtl: "Y",
    }),
    signal: upstreamTimeout(env),
  });
}

/**
 * App sends AWB only. Merchant token never leaves this process.
 *
 * token = cache.get()
 * if missing/expired → refreshMerchantToken() → cache
 * call DTDC
 * if 401 → invalidate → refresh once → retry once → return
 */
export async function trackDtdc(awb: string, env: Env): Promise<Response> {
  const trackingNumber = awb.trim().toUpperCase();
  if (!trackingNumber || !AWB_LOOSE.test(trackingNumber)) {
    return fail("validation", "Invalid DTDC AWB", 400);
  }

  const tokens = tokenManagerFor(env);
  if (!tokens.isConfigured()) {
    return fail(
      "misconfigured",
      "DTDC merchant credentials are not configured on the proxy",
      503,
    );
  }

  let token: string;
  try {
    token = await tokens.getToken();
  } catch {
    return fail("misconfigured", "Couldn't obtain DTDC merchant token", 503);
  }

  let upstream: Response;
  try {
    upstream = await callDtdcTrack(trackingNumber, token, env);
  } catch {
    return fail("upstream", "Couldn't reach DTDC", 502);
  }

  // One refresh + retry on auth failure — never loop.
  if (upstream.status === 401 || upstream.status === 403) {
    tokens.invalidate();
    try {
      token = await tokens.refresh();
      upstream = await callDtdcTrack(trackingNumber, token, env);
    } catch {
      return fail("blocked", "DTDC rejected the merchant token", 502);
    }
    if (upstream.status === 401 || upstream.status === 403) {
      tokens.invalidate();
      return fail("blocked", "DTDC rejected the merchant token", 502);
    }
  }

  let bodyText: string;
  try {
    bodyText = await upstream.text();
  } catch {
    return fail("upstream", "DTDC stopped answering", 502);
  }
  if (upstream.status === 429) {
    return fail("rate_limited", "DTDC rate limited the proxy", 429);
  }
  if (!upstream.ok) {
    return fail("upstream", `DTDC HTTP ${upstream.status}`, 502);
  }

  let payload: DtdcUpstreamPayload;
  try {
    payload = JSON.parse(bodyText) as DtdcUpstreamPayload;
  } catch {
    return fail("upstream", "Invalid JSON from DTDC", 502);
  }

  const normalized = normalizeDtdc(trackingNumber, payload);
  if (normalized.kind === "not_found") {
    return fail("not_found", normalized.message, 404);
  }
  if (normalized.kind === "parse") {
    return fail("upstream", normalized.message, 502);
  }

  const response: ProxyTrackResponse = {
    ...normalized.value,
    fetchedAtEpochMillis: Date.now(),
  };
  return json(response, 200);
}
