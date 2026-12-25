import assert from "node:assert/strict";
import { afterEach, describe, it, mock } from "node:test";
import { handleRequest } from "./app.js";
import { RateLimiter, clientKey } from "./rateLimit.js";
import { resetTokenManagerForTests } from "./tokenManager.js";
import type { Env } from "./types.js";

const env: Env = {
  DTDC_TRACK_URL: "https://example.test/track",
  DTDC_AUTH_URL: "https://example.test/authenticate",
  DTDC_X_ACCESS_TOKEN: "test-token",
  UPSTREAM_TIMEOUT_MS: 50,
};

function track(limiter = new RateLimiter(10, 10), client = "192.0.2.1"): Promise<Response> {
  return handleRequest(
    new Request("http://proxy.test/v1/track/dtdc?awb=D00000000"),
    env,
    client,
    limiter,
  );
}

afterEach(() => {
  resetTokenManagerForTests();
  mock.restoreAll();
});

describe("handleRequest", () => {
  it("stops one client at its limit and leaves others alone", async () => {
    const upstream = mock.method(globalThis, "fetch", async () => new Response("", { status: 500 }));
    const limiter = new RateLimiter(1, 10);

    assert.equal((await track(limiter)).status, 502);
    const limited = await track(limiter);
    assert.equal(limited.status, 429);
    assert.ok(Number(limited.headers.get("retry-after")) > 0);
    assert.equal(((await limited.json()) as { error: string }).error, "rate_limited");
    assert.equal((await track(limiter, "192.0.2.2")).status, 502);
    assert.equal(upstream.mock.callCount(), 2);
  });

  it("does not count health checks", async () => {
    const limiter = new RateLimiter(0, 0);
    const health = await handleRequest(
      new Request("http://proxy.test/health"),
      env,
      "192.0.2.1",
      limiter,
    );
    assert.equal(health.status, 200);
  });

  it("gives up when DTDC does not answer", async () => {
    mock.method(globalThis, "fetch", (_url: string, init: RequestInit) => {
      return new Promise((_resolve, reject) => {
        init.signal!.addEventListener("abort", () => reject(init.signal!.reason));
      });
    });
    // AbortSignal timers do not keep Node running on their own.
    const keepAlive = setTimeout(() => {}, 5_000);
    assert.equal((await track()).status, 502);
    clearTimeout(keepAlive);
  });

  it("gives up when DTDC stops halfway through its answer", async () => {
    mock.method(globalThis, "fetch", async () => {
      const body = new ReadableStream({ start: (c) => c.error(new Error("cut off")) });
      return new Response(body, { status: 200 });
    });
    assert.equal((await track()).status, 502);
  });

  it("gives websites no access", async () => {
    mock.method(globalThis, "fetch", async () => new Response("", { status: 500 }));
    assert.equal((await track()).headers.get("access-control-allow-origin"), null);
  });
});

describe("RateLimiter", () => {
  it("starts again after a minute", () => {
    const limiter = new RateLimiter(1, 10);
    assert.equal(limiter.check("a", 100_000), 0);
    assert.equal(limiter.check("a", 130_000), 30);
    assert.equal(limiter.check("a", 160_000), 0);
  });

  it("limits all clients together", () => {
    const limiter = new RateLimiter(5, 2);
    assert.equal(limiter.check("a", 100_000), 0);
    assert.equal(limiter.check("b", 100_000), 0);
    assert.equal(limiter.check("c", 100_000), 60);
  });
});

describe("clientKey", () => {
  it("ignores X-Forwarded-For unless we run a reverse proxy", () => {
    assert.equal(clientKey("192.0.2.1", "198.51.100.9", 0), "192.0.2.1");
  });

  it("takes the entry our own reverse proxy added, not the caller's", () => {
    assert.equal(clientKey("10.0.0.1", "203.0.113.5, 198.51.100.9", 1), "198.51.100.9");
  });

  it("counts an IPv6 network and mapped IPv4 addresses once", () => {
    assert.equal(clientKey("2001:db8::1", undefined, 0), "2001:db8:0:0");
    assert.equal(clientKey("2001:0db8:0:0:ffff::2", undefined, 0), "2001:db8:0:0");
    assert.equal(clientKey("::ffff:192.0.2.1", undefined, 0), "192.0.2.1");
  });
});
