import type { Env } from "./types.js";

/** Fetching a token and then the status should both fit inside the time the app waits. */
const DEFAULT_TIMEOUT_MS = 8_000;

/** Covers the whole exchange, including reading the body. */
export function upstreamTimeout(env: Env): AbortSignal {
  return AbortSignal.timeout(env.UPSTREAM_TIMEOUT_MS ?? DEFAULT_TIMEOUT_MS);
}
