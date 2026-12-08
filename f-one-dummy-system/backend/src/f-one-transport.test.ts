import { describe, expect, it } from "vitest";
import { isAllowedFOneBackendUrl } from "./f-one-transport.js";

describe("F-ONE backend transport policy", () => {
  it.each([
    ["http://localhost:8080", "development", "true", true],
    ["http://localhost:8080", undefined, "true", false],
    ["http://127.0.0.1:8080", "development", "true", true],
    ["http://127.0.0.1:8080", "production", "true", false],
    ["http://localhost:8080", "development", undefined, false],
    ["http://localhost:8080", "development", "TRUE", false],
    ["http://localhost:8080", "production", "true", false],
    ["http://localhost:8080", "test", "true", true],
    ["http://localhost:8080", "test", undefined, false],
    ["http://localhost.example.com:8080", "development", "true", false],
    ["http://localhost.:8080", "development", "true", false],
    ["http://localhost@evil.example", "development", "true", false],
    ["http://127.0.0.1:8081", "development", "true", false],
    ["http://[::1]:8080", "development", "true", false],
    ["http://user:password@localhost:8080", "development", "true", false],
    ["http://@localhost:8080", "development", "true", false],
    ["https://user@example.com", "production", "true", false],
    ["https://@example.com", "production", undefined, false],
    ["https://example.com", "production", undefined, true],
    ["ftp://localhost", "development", "true", false],
    ["not a url", "development", "true", false],
  ])("validates %s in %s with opt-in %s", (url, nodeEnv, optIn, allowed) => {
    expect(isAllowedFOneBackendUrl(url, nodeEnv, optIn)).toBe(allowed);
  });
});
