import { createServer } from "node:http";
import { loadEnvFile } from "node:process";
import { handleRequest } from "./app.js";
import { RateLimiter, clientKey } from "./rateLimit.js";
import type { Env } from "./types.js";

/** Load `.env` if present (Node 20.12+). Ignore missing file. */
try {
  loadEnvFile(".env");
} catch {
  // optional
}

function envFromProcess(): Env {
  return {
    DTDC_TRACK_URL:
      process.env.DTDC_TRACK_URL?.trim() ||
      "https://blktracksvc.dtdc.com/dtdc-api/rest/JSONCnTrk/getTrackDetails",
    DTDC_AUTH_URL:
      process.env.DTDC_AUTH_URL?.trim() ||
      "https://blktracksvc.dtdc.com/dtdc-api/api/dtdc/authenticate",
    DTDC_X_ACCESS_TOKEN: process.env.DTDC_X_ACCESS_TOKEN,
    DTDC_API_KEY: process.env.DTDC_API_KEY,
    DTDC_USERNAME: process.env.DTDC_USERNAME,
    DTDC_PASSWORD: process.env.DTDC_PASSWORD,
  };
}

function wholeNumber(name: string, fallback: number): number {
  const raw = process.env[name]?.trim();
  if (!raw) return fallback;
  const value = Number(raw);
  if (!Number.isInteger(value) || value < 0) throw new Error(`${name} must be a whole number`);
  return value;
}

const port = Number(process.env.PORT || 8787);
const env = envFromProcess();
const trustedHops = wholeNumber("TRUSTED_PROXY_HOPS", 0);
const limiter = new RateLimiter(
  wholeNumber("RATE_LIMIT_PER_CLIENT", 60),
  wholeNumber("RATE_LIMIT_TOTAL", 600),
);

const server = createServer(async (req, res) => {
  try {
    const url = new URL(req.url ?? "/", `http://127.0.0.1:${port}`);
    const headers = new Headers();
    for (const [key, value] of Object.entries(req.headers)) {
      if (value == null) continue;
      if (Array.isArray(value)) value.forEach((v) => headers.append(key, v));
      else headers.set(key, value);
    }

    const request = new Request(url, {
      method: req.method,
      headers,
    });

    const forwardedFor = headers.get("x-forwarded-for") ?? undefined;
    const client = clientKey(req.socket.remoteAddress, forwardedFor, trustedHops);
    const response = await handleRequest(request, env, client, limiter);
    res.statusCode = response.status;
    response.headers.forEach((value, key) => {
      res.setHeader(key, value);
    });
    const buf = Buffer.from(await response.arrayBuffer());
    res.end(buf);
  } catch (err) {
    // The message can hold the request URL, and with it a tracking number.
    console.error("proxy error", err instanceof Error ? err.name : "unknown");
    res.statusCode = 500;
    res.setHeader("content-type", "application/json; charset=utf-8");
    res.end(JSON.stringify({ ok: false, error: "upstream", message: "Internal proxy error" }));
  }
});

server.listen(port, "0.0.0.0", () => {
  const hasUserPass = Boolean(env.DTDC_USERNAME?.trim() && env.DTDC_PASSWORD?.trim());
  const hasStatic = Boolean(env.DTDC_X_ACCESS_TOKEN?.trim());
  console.log(`pracely-proxy listening on http://127.0.0.1:${port}`);
  if (hasUserPass) {
    console.log("DTDC credentials: username/password (TokenManager will mint + cache)");
  } else if (hasStatic) {
    console.log("DTDC credentials: static token fallback (server-only)");
  } else {
    console.log("DTDC credentials: missing — set DTDC_USERNAME + DTDC_PASSWORD in .env");
  }
});

// Slow or stuck callers should not hold connections open.
server.requestTimeout = 10_000;
server.headersTimeout = 5_000;

// Node ignores the stop signal when it is the container's main process, unless we handle it.
process.on("SIGTERM", () => server.close());
