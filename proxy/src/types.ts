/** Canonical status names — must match STATUS_SYSTEM.md / CanonicalStatus.kt */
export type CanonicalStatus =
  | "UNKNOWN"
  | "CREATED"
  | "PICKED_UP"
  | "IN_TRANSIT"
  | "AT_HUB"
  | "OUT_FOR_DELIVERY"
  | "DELIVERED"
  | "FAILED"
  | "DELAYED"
  | "EXCEPTION"
  | "REROUTED"
  | "ATTEMPT_MISSED"
  | "RESCHEDULED"
  | "RETURN_IN_PROGRESS"
  | "RETURNED"
  | "LOST"
  | "CANCELLED";

export type ProxyErrorCode =
  | "validation"
  | "not_found"
  | "blocked"
  | "upstream"
  | "misconfigured"
  | "rate_limited";

export interface ProxyTrackEvent {
  eventTimeEpochMillis: number | null;
  status: CanonicalStatus;
  statusRaw: string | null;
  description: string;
  location: string | null;
}

export interface ProxyTrackSuccess {
  ok: true;
  courier: "dtdc";
  trackingNumber: string;
  status: CanonicalStatus;
  statusRaw: string | null;
  etaEpochMillis: number | null;
  events: ProxyTrackEvent[];
  fetchedAtEpochMillis: number;
}

export interface ProxyTrackFailure {
  ok: false;
  error: ProxyErrorCode;
  message: string;
}

export type ProxyTrackResponse = ProxyTrackSuccess | ProxyTrackFailure;

export interface Env {
  DTDC_TRACK_URL: string;
  DTDC_AUTH_URL: string;
  DTDC_X_ACCESS_TOKEN?: string;
  DTDC_API_KEY?: string;
  DTDC_USERNAME?: string;
  DTDC_PASSWORD?: string;
  /** How long to wait for DTDC before giving up. */
  UPSTREAM_TIMEOUT_MS?: number;
}
