import { describe, expect, it } from "vitest";
import { ApiRequestError, unwrap, type ApiResponse } from "@/api/client";

describe("ApiRequestError", () => {
  it("stores code, message, and status", () => {
    const error = new ApiRequestError(
      "VALIDATION_FAILED",
      "입력값을 확인해 주세요.",
      400,
    );
    expect(error.code).toBe("VALIDATION_FAILED");
    expect(error.message).toBe("입력값을 확인해 주세요.");
    expect(error.status).toBe(400);
    expect(error.name).toBe("ApiRequestError");
  });
});

describe("unwrap", () => {
  it("extracts the data field from an ApiResponse envelope", async () => {
    const response: { data: ApiResponse<{ foo: string }> } = {
      data: {
        success: true,
        code: "SUCCESS",
        message: "ok",
        data: { foo: "bar" },
      },
    };
    const result = await unwrap(Promise.resolve(response));
    expect(result).toEqual({ foo: "bar" });
  });
});
