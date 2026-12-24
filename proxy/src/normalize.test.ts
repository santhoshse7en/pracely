import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { describe, it } from "node:test";
import { normalizeDtdc, parseDtdcTime } from "./normalize.js";
import { mapDtdcStatus } from "./status.js";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");

function fixture(name: string): unknown {
  return JSON.parse(readFileSync(join(root, "fixtures", name), "utf8"));
}

describe("mapDtdcStatus", () => {
  it("maps delivered and OFD", () => {
    assert.equal(mapDtdcStatus("Delivered"), "DELIVERED");
    assert.equal(mapDtdcStatus("Out for Delivery"), "OUT_FOR_DELIVERY");
    assert.equal(mapDtdcStatus("In Transit"), "IN_TRANSIT");
    assert.equal(mapDtdcStatus("Booked"), "CREATED");
  });
});

describe("parseDtdcTime", () => {
  it("parses dd-MM-yyyy HH:mm as IST", () => {
    const ms = parseDtdcTime("23-07-2026", "14:30");
    assert.ok(ms != null);
    // 2026-07-23 14:30 IST = 09:00 UTC
    assert.equal(new Date(ms!).toISOString(), "2026-07-23T09:00:00.000Z");
  });
});

describe("normalizeDtdc", () => {
  it("maps delivered fixture", () => {
    const result = normalizeDtdc("D1005560078", fixture("dtdc_success_delivered.json") as never);
    assert.equal(result.kind, "ok");
    if (result.kind !== "ok") return;
    assert.equal(result.value.status, "DELIVERED");
    assert.equal(result.value.events.length, 4);
    assert.equal(result.value.events[0]?.status, "CREATED");
    assert.equal(result.value.events[3]?.status, "DELIVERED");
    assert.ok(result.value.etaEpochMillis != null);
  });

  it("maps not found fixture", () => {
    const result = normalizeDtdc("X00000000", fixture("dtdc_not_found.json") as never);
    assert.equal(result.kind, "not_found");
  });
});
