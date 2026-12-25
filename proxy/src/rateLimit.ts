import { isIPv6 } from "node:net";

const WINDOW_MS = 60_000;

/**
 * Counts requests per minute, in memory only. The total limit protects the merchant account when
 * requests come from many addresses at once.
 */
export class RateLimiter {
  private windowStart = 0;
  private total = 0;
  private readonly perClient = new Map<string, number>();

  constructor(
    private readonly clientLimit: number,
    private readonly totalLimit: number,
  ) {}

  /** Returns 0 when the request may go ahead, otherwise the seconds to wait. */
  check(client: string, now = Date.now()): number {
    if (now - this.windowStart >= WINDOW_MS) {
      this.windowStart = now;
      this.total = 0;
      this.perClient.clear();
    }
    const used = this.perClient.get(client) ?? 0;
    if (used >= this.clientLimit || this.total >= this.totalLimit) {
      return Math.ceil((this.windowStart + WINDOW_MS - now) / 1000);
    }
    this.perClient.set(client, used + 1);
    this.total += 1;
    return 0;
  }
}

/**
 * The address to count against. X-Forwarded-For is only believed for the number of reverse proxies
 * we run ourselves, because callers can put anything in it.
 */
export function clientKey(
  socketAddress: string | undefined,
  forwardedFor: string | undefined,
  trustedHops: number,
): string {
  const forwarded = (forwardedFor ?? "").split(",").map((part) => part.trim()).filter(Boolean);
  const address = (trustedHops > 0 && forwarded.at(-trustedHops)) || socketAddress || "unknown";
  const ip = address.replace(/^::ffff:(?=\d+\.)/i, "");
  return isIPv6(ip) ? ipv6Network(ip) : ip;
}

/** One home or phone usually holds a whole /64, so its addresses count together. */
function ipv6Network(ip: string): string {
  const [head = "", tail] = ip.split("%")[0]!.split("::");
  const left = head.split(":").filter(Boolean);
  const right = (tail ?? "").split(":").filter(Boolean);
  const zeros = tail === undefined ? 0 : Math.max(0, 8 - left.length - right.length);
  const groups = [...left, ...Array<string>(zeros).fill("0"), ...right];
  return groups.slice(0, 4).map((group) => parseInt(group, 16).toString(16)).join(":");
}
