import { mapDtdcStatus } from "./status.js";
import type { CanonicalStatus, ProxyTrackEvent, ProxyTrackSuccess } from "./types.js";

/** Loose DTDC JSONCnTrk payload — field names drift across accounts. */
export interface DtdcUpstreamPayload {
  statusCode?: number | string;
  statusFlag?: boolean | string;
  status?: string;
  errorDetails?: string | null;
  message?: string | null;
  trackHeader?: Record<string, unknown> | null;
  trackDetails?: Array<Record<string, unknown>> | null;
  TrackHeader?: Record<string, unknown> | null;
  TrackDetails?: Array<Record<string, unknown>> | null;
}

const IST_OFFSET_MS = 5.5 * 60 * 60 * 1000;

function str(obj: Record<string, unknown> | null | undefined, ...keys: string[]): string | null {
  if (!obj) return null;
  for (const key of keys) {
    const v = obj[key];
    if (typeof v === "string" && v.trim()) return v.trim();
    if (typeof v === "number" && Number.isFinite(v)) return String(v);
  }
  return null;
}

/**
 * Parses DTDC local date/time strings as Asia/Kolkata wall time → epoch millis.
 * Supports dd-MM-yyyy, dd/MM/yyyy, yyyy-MM-dd with optional HH:mm[:ss].
 */
export function parseDtdcTime(date?: string | null, time?: string | null): number | null {
  const d = (date ?? "").trim();
  if (!d) return null;
  const t = (time ?? "").trim();

  let day: number;
  let month: number;
  let year: number;

  const dmy = d.match(/^(\d{1,2})[-/](\d{1,2})[-/](\d{4})$/);
  const ymd = d.match(/^(\d{4})[-/](\d{1,2})[-/](\d{1,2})$/);
  if (dmy) {
    day = Number(dmy[1]);
    month = Number(dmy[2]);
    year = Number(dmy[3]);
  } else if (ymd) {
    year = Number(ymd[1]);
    month = Number(ymd[2]);
    day = Number(ymd[3]);
  } else {
    // Combined "dd-MM-yyyy HH:mm:ss"
    const combo = d.match(/^(\d{1,2})[-/](\d{1,2})[-/](\d{4})\s+(\d{1,2}):(\d{2})(?::(\d{2}))?$/);
    if (!combo) return null;
    day = Number(combo[1]);
    month = Number(combo[2]);
    year = Number(combo[3]);
    const hh = Number(combo[4]);
    const mm = Number(combo[5]);
    const ss = Number(combo[6] ?? "0");
    return Date.UTC(year, month - 1, day, hh, mm, ss) - IST_OFFSET_MS;
  }

  let hh = 0;
  let mm = 0;
  let ss = 0;
  if (t) {
    const tm = t.match(/^(\d{1,2}):(\d{2})(?::(\d{2}))?$/);
    if (tm) {
      hh = Number(tm[1]);
      mm = Number(tm[2]);
      ss = Number(tm[3] ?? "0");
    }
  }

  return Date.UTC(year, month - 1, day, hh, mm, ss) - IST_OFFSET_MS;
}

function headerOf(payload: DtdcUpstreamPayload): Record<string, unknown> | null {
  const h = payload.trackHeader ?? payload.TrackHeader;
  return h && typeof h === "object" ? h : null;
}

function detailsOf(payload: DtdcUpstreamPayload): Array<Record<string, unknown>> {
  const d = payload.trackDetails ?? payload.TrackDetails;
  return Array.isArray(d) ? d : [];
}

function isNotFound(payload: DtdcUpstreamPayload): boolean {
  const code = Number(payload.statusCode);
  if (code === 404) return true;
  const flag = payload.statusFlag;
  if (flag === false || flag === "false" || flag === "N" || flag === "0") {
    const msg = `${payload.errorDetails ?? ""} ${payload.message ?? ""} ${payload.status ?? ""}`.toLowerCase();
    if (msg.includes("not found") || msg.includes("no data") || msg.includes("invalid") || !headerOf(payload)) {
      return true;
    }
  }
  const header = headerOf(payload);
  if (!header && detailsOf(payload).length === 0) return true;
  return false;
}

function mapEvent(row: Record<string, unknown>): ProxyTrackEvent {
  const action = str(row, "strAction", "strStatus", "sStat", "status", "Action");
  const remarks = str(row, "strRemarks", "strRemarks1", "dtlDesc", "remarks", "Remarks");
  const location =
    str(row, "strOrigin", "strDestination", "strLocation", "location", "Origin") ?? null;
  const date = str(row, "strActionDate", "strDate", "actionDate", "Date");
  const time = str(row, "strActionTime", "strTime", "actionTime", "Time");
  const combined = str(row, "strActionDateTime", "strDateTime");
  const eventTime = combined
    ? parseDtdcTime(combined)
    : parseDtdcTime(date, time);

  const statusRaw = action ?? remarks;
  const status = mapDtdcStatus(statusRaw);
  const description = (remarks ?? action ?? "Update").trim() || "Update";

  return {
    eventTimeEpochMillis: eventTime,
    status,
    statusRaw: statusRaw ?? null,
    description,
    location: location?.trim() || null,
  };
}

export type NormalizeResult =
  | { kind: "ok"; value: Omit<ProxyTrackSuccess, "fetchedAtEpochMillis"> }
  | { kind: "not_found"; message: string }
  | { kind: "parse"; message: string };

export function normalizeDtdc(
  trackingNumber: string,
  payload: DtdcUpstreamPayload,
): NormalizeResult {
  if (isNotFound(payload)) {
    return {
      kind: "not_found",
      message: payload.errorDetails || payload.message || "Shipment not found on DTDC",
    };
  }

  const header = headerOf(payload);
  const rows = detailsOf(payload);
  const events = rows.map(mapEvent).sort((a, b) => {
    const ta = a.eventTimeEpochMillis ?? Number.MAX_SAFE_INTEGER;
    const tb = b.eventTimeEpochMillis ?? Number.MAX_SAFE_INTEGER;
    return ta - tb;
  });

  const statusRaw =
    str(header, "strStatus", "strCurrentStatus", "status", "Status") ??
    events[events.length - 1]?.statusRaw ??
    null;
  const rollup = mapDtdcStatus(statusRaw);
  const lastEventStatus = events[events.length - 1]?.status ?? "UNKNOWN";
  const status: CanonicalStatus = rollup !== "UNKNOWN" ? rollup : lastEventStatus;

  if (events.length === 0 && status === "UNKNOWN" && !statusRaw) {
    return { kind: "not_found", message: "No shipment data for this AWB" };
  }

  const etaRaw = str(
    header,
    "strExpectedDeliveryDate",
    "strExpectedDelivery",
    "expectedDeliveryDate",
    "EDD",
  );
  const etaEpochMillis = parseDtdcTime(etaRaw);

  const synthetic: ProxyTrackEvent[] =
    events.length > 0
      ? events
      : [
          {
            eventTimeEpochMillis: null,
            status,
            statusRaw,
            description: statusRaw?.trim() || status,
            location: str(header, "strDestination", "strOrigin") ?? null,
          },
        ];

  return {
    kind: "ok",
    value: {
      ok: true,
      courier: "dtdc",
      trackingNumber,
      status,
      statusRaw,
      etaEpochMillis,
      events: synthetic,
    },
  };
}
