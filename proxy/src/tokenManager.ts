import type { Env } from "./types.js";
import { upstreamTimeout } from "./timeout.js";

const DEFAULT_TTL_MS = 55 * 60 * 1000; // DTDC tokens are typically ~1h; refresh early
const SKEW_MS = 60_000;

export type TokenSource = "static" | "authenticate";

/**
 * Server-side only. Never expose tokens to the app.
 *
 * Flow:
 *   getToken() → cache hit → return
 *            → miss/expired → refreshMerchantToken() → cache → return
 *   invalidate() on upstream 401 before a single retry
 */
export class TokenManager {
  private token: string | null = null;
  private expiresAtMs = 0;
  private source: TokenSource | null = null;
  private refreshInFlight: Promise<string> | null = null;

  constructor(private readonly env: Env) {}

  /** True when proxy can obtain a merchant token somehow. */
  isConfigured(): boolean {
    return Boolean(
      this.env.DTDC_X_ACCESS_TOKEN?.trim() ||
        (this.env.DTDC_USERNAME?.trim() && this.env.DTDC_PASSWORD?.trim()),
    );
  }

  async getToken(): Promise<string> {
    if (this.token && Date.now() < this.expiresAtMs - SKEW_MS) {
      return this.token;
    }
    return this.refresh();
  }

  /** Drop cache so the next getToken() forces authenticate (or re-reads static). */
  invalidate(): void {
    this.token = null;
    this.expiresAtMs = 0;
    this.source = null;
  }

  async refresh(): Promise<string> {
    if (this.refreshInFlight) return this.refreshInFlight;

    this.refreshInFlight = this.refreshMerchantToken()
      .then((value) => {
        this.refreshInFlight = null;
        return value;
      })
      .catch((err) => {
        this.refreshInFlight = null;
        throw err;
      });

    return this.refreshInFlight;
  }

  private async refreshMerchantToken(): Promise<string> {
    // Prefer username/password so tokens are short-lived and rotatable.
    const username = this.env.DTDC_USERNAME?.trim();
    const password = this.env.DTDC_PASSWORD?.trim();
    if (username && password) {
      const minted = await this.fetchFromAuthenticate(username, password);
      this.token = minted.token;
      this.expiresAtMs = minted.expiresAtMs;
      this.source = "authenticate";
      return this.token;
    }

    // Fallback: long-lived merchant token (still server-only; never sent to app).
    const staticToken = this.env.DTDC_X_ACCESS_TOKEN?.trim();
    if (staticToken) {
      this.token = staticToken;
      // No known expiry — treat as long-lived; invalidate() still clears on 401.
      this.expiresAtMs = Date.now() + 24 * 60 * 60_000;
      this.source = "static";
      return this.token;
    }

    throw new Error("DTDC merchant credentials are not configured on the proxy");
  }

  private async fetchFromAuthenticate(
    username: string,
    password: string,
  ): Promise<{ token: string; expiresAtMs: number }> {
    const url = new URL(this.env.DTDC_AUTH_URL);
    url.searchParams.set("username", username);
    url.searchParams.set("password", password);

    const res = await fetch(url.toString(), {
      method: "GET",
      headers: { accept: "application/json" },
      signal: upstreamTimeout(this.env),
    });
    const text = await res.text();
    if (!res.ok) {
      throw new Error(`DTDC authenticate HTTP ${res.status}`);
    }

    const parsed = parseAuthBody(text);
    if (!parsed.token) {
      throw new Error("DTDC authenticate returned no token");
    }

    const ttlMs =
      parsed.expiresInSeconds != null && parsed.expiresInSeconds > 0
        ? parsed.expiresInSeconds * 1000
        : DEFAULT_TTL_MS;

    return {
      token: parsed.token,
      expiresAtMs: Date.now() + ttlMs,
    };
  }

  /** Test/observability — never log the token value. */
  debugState(): { hasToken: boolean; source: TokenSource | null; expiresInMs: number } {
    return {
      hasToken: this.token != null,
      source: this.source,
      expiresInMs: Math.max(0, this.expiresAtMs - Date.now()),
    };
  }
}

/** Module-level manager per process (stateless proxy: memory only, no DB). */
let sharedManager: TokenManager | null = null;
let sharedEnvKey = "";

export function tokenManagerFor(env: Env): TokenManager {
  const key = [
    env.DTDC_AUTH_URL,
    env.DTDC_USERNAME ?? "",
    env.DTDC_PASSWORD ?? "",
    env.DTDC_X_ACCESS_TOKEN ?? "",
  ].join("|");
  if (!sharedManager || sharedEnvKey !== key) {
    sharedManager = new TokenManager(env);
    sharedEnvKey = key;
  }
  return sharedManager;
}

/** Test helper — reset singleton between cases. */
export function resetTokenManagerForTests(): void {
  sharedManager = null;
  sharedEnvKey = "";
}

function parseAuthBody(text: string): { token: string | null; expiresInSeconds: number | null } {
  try {
    const parsed = JSON.parse(text) as Record<string, unknown>;
    const token =
      (typeof parsed.token === "string" && parsed.token) ||
      (typeof parsed.accessToken === "string" && parsed.accessToken) ||
      (typeof parsed.access_token === "string" && parsed.access_token) ||
      (typeof parsed["x-access-token"] === "string" && parsed["x-access-token"]) ||
      null;

    const expiresRaw =
      parsed.expiresIn ?? parsed.expires_in ?? parsed.expiry ?? parsed.ttl ?? null;
    let expiresInSeconds: number | null = null;
    if (typeof expiresRaw === "number" && Number.isFinite(expiresRaw)) {
      expiresInSeconds = expiresRaw;
    } else if (typeof expiresRaw === "string" && expiresRaw.trim()) {
      const n = Number(expiresRaw);
      expiresInSeconds = Number.isFinite(n) ? n : null;
    }

    return { token, expiresInSeconds };
  } catch {
    const trimmed = text.trim();
    if (trimmed && !trimmed.startsWith("{") && trimmed.length < 512) {
      return { token: trimmed, expiresInSeconds: null };
    }
    return { token: null, expiresInSeconds: null };
  }
}
