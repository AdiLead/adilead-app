import { ApiError } from "./api";

/** Network loss, browser timeout, or a temporary database outage. Not an invalid session. */
export function isTransientAuthFailure(err: unknown): boolean {
  if (!(err instanceof ApiError)) return false;
  if (err.status === 0 || err.status === 408 || err.status === 503) return true;
  return err.message.toLowerCase().includes("temporarily unavailable");
}
