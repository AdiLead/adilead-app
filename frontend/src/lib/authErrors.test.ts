import { describe, expect, it } from "vitest";
import { ApiError } from "./api";
import { isTransientAuthFailure } from "./authErrors";

describe("isTransientAuthFailure", () => {
  it("treats timeouts and temporary unavailability as retryable", () => {
    expect(isTransientAuthFailure(new ApiError(0, "Network error", "Could not reach the API."))).toBe(true);
    expect(isTransientAuthFailure(new ApiError(408, "Timeout", "API request timed out"))).toBe(true);
    expect(
      isTransientAuthFailure(
        new ApiError(503, "Service Unavailable", "Temporarily unavailable. Try again in a moment."),
      ),
    ).toBe(true);
  });

  it("does not treat an invalid session as a temporary outage", () => {
    expect(isTransientAuthFailure(new ApiError(401, "Unauthorized", "Authentication required"))).toBe(false);
    expect(isTransientAuthFailure(new ApiError(500, "Server Error", "Unexpected error"))).toBe(false);
    expect(isTransientAuthFailure(new Error("nope"))).toBe(false);
  });
});
