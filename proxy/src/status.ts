import type { CanonicalStatus } from "./types.js";

/**
 * Maps DTDC status / action strings into CanonicalStatus names.
 * Keep keyword tables aligned with courier/.../dtdc/DtdcStatusMapper.kt.
 */
export function mapDtdcStatus(raw: string | null | undefined): CanonicalStatus {
  if (!raw || !raw.trim()) return "UNKNOWN";
  const s = raw.trim().toLowerCase();

  if (s.includes("cancel")) return "CANCELLED";
  if (s.includes("lost")) return "LOST";

  if (
    s.includes("rto") ||
    s.includes("return to origin") ||
    (s.includes("return") && (s.includes("transit") || s.includes("process") || s.includes("initiated")))
  ) {
    return "RETURN_IN_PROGRESS";
  }
  if (s.includes("returned") || s.includes("return delivered") || s.includes("reverse delivered")) {
    return "RETURNED";
  }

  if (s.includes("delivered") && !s.includes("undeliver")) return "DELIVERED";

  if (
    s.includes("out for delivery") ||
    s.includes("ofd") ||
    s.includes("dispatched for delivery") ||
    s.includes("with delivery associate")
  ) {
    return "OUT_FOR_DELIVERY";
  }

  if (
    s.includes("failed") ||
    s.includes("undeliver") ||
    s.includes("not delivered") ||
    s.includes("delivery attempt") ||
    s.includes("consignee unavailable") ||
    s.includes("attempt missed")
  ) {
    return s.includes("attempt") ? "ATTEMPT_MISSED" : "FAILED";
  }

  if (s.includes("reschedul")) return "RESCHEDULED";
  if (s.includes("reroute") || s.includes("rebook")) return "REROUTED";
  if (s.includes("delay")) return "DELAYED";
  if (s.includes("exception") || s.includes("on hold") || (s.includes("address") && s.includes("issue"))) {
    return "EXCEPTION";
  }

  if (s.includes("hub") || s.includes("facility") || s.includes("warehouse") || s.includes("arrived at")) {
    return "AT_HUB";
  }
  if (s.includes("picked") || s.includes("pickup") || s.includes("collected")) return "PICKED_UP";
  if (
    s.includes("in transit") ||
    s.includes("transit") ||
    s.includes("dispatched") ||
    s.includes("departed") ||
    s.includes("connected")
  ) {
    return "IN_TRANSIT";
  }
  if (
    s.includes("manifest") ||
    s.includes("created") ||
    s.includes("booked") ||
    s.includes("shipment information") ||
    s.includes("pending pickup") ||
    s.includes("soft data") ||
    s.includes("uploaded")
  ) {
    return "CREATED";
  }

  return "UNKNOWN";
}
