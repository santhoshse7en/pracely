import assert from "node:assert/strict";
import { afterEach, describe, it, mock } from "node:test";
import { TokenManager, resetTokenManagerForTests } from "./tokenManager.js";
import type { Env } from "./types.js";

afterEach(() => {
  resetTokenManagerForTests();
  mock.reset();
});

function env(partial: Partial<Env> = {}): Env {
  return {
    DTDC_TRACK_URL: "https://example.test/track",
    DTDC_AUTH_URL: "https://example.test/authenticate",
    ...partial,
  };
}

describe("TokenManager", () => {
  it("mints and caches authenticate token", async () => {
    let authCalls = 0;
    mock.method(globalThis, "fetch", async () => {
      authCalls += 1;
      return new Response(JSON.stringify({ token: "minted-1", expires_in: 3600 }), {
        status: 200,
        headers: { "content-type": "application/json" },
      });
    });

    const mgr = new TokenManager(
      env({ DTDC_USERNAME: "u", DTDC_PASSWORD: "p" }),
    );
    const a = await mgr.getToken();
    const b = await mgr.getToken();
    assert.equal(a, "minted-1");
    assert.equal(b, "minted-1");
    assert.equal(authCalls, 1);
    assert.equal(mgr.debugState().source, "authenticate");
  });

  it("refreshes after invalidate", async () => {
    let authCalls = 0;
    mock.method(globalThis, "fetch", async () => {
      authCalls += 1;
      return new Response(JSON.stringify({ token: `minted-${authCalls}` }), {
        status: 200,
      });
    });

    const mgr = new TokenManager(
      env({ DTDC_USERNAME: "u", DTDC_PASSWORD: "p" }),
    );
    assert.equal(await mgr.getToken(), "minted-1");
    mgr.invalidate();
    assert.equal(await mgr.getToken(), "minted-2");
    assert.equal(authCalls, 2);
  });

  it("prefers authenticate over static token", async () => {
    mock.method(globalThis, "fetch", async () => {
      return new Response(JSON.stringify({ token: "from-auth" }), { status: 200 });
    });

    const mgr = new TokenManager(
      env({
        DTDC_USERNAME: "u",
        DTDC_PASSWORD: "p",
        DTDC_X_ACCESS_TOKEN: "static-should-not-win",
      }),
    );
    assert.equal(await mgr.getToken(), "from-auth");
    assert.equal(mgr.debugState().source, "authenticate");
  });

  it("falls back to static when no username/password", async () => {
    const mgr = new TokenManager(env({ DTDC_X_ACCESS_TOKEN: "static-only" }));
    assert.equal(await mgr.getToken(), "static-only");
    assert.equal(mgr.debugState().source, "static");
  });

  it("isConfigured is false without credentials", () => {
    const mgr = new TokenManager(env());
    assert.equal(mgr.isConfigured(), false);
  });
});
