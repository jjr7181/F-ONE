export function isAllowedFOneBackendUrl(
  value: string,
  nodeEnv: string | undefined,
  allowInsecure: string | undefined,
): boolean {
  try {
    const authority = /^https?:\/\/([^/?#\\]*)/i.exec(value)?.[1];
    const url = new URL(value);
    if (
      authority === undefined ||
      authority.includes("@") ||
      url.username ||
      url.password
    )
      return false;
    if (url.protocol === "https:") return true;
    return (
      url.protocol === "http:" &&
      (authority === "localhost:8080" || authority === "127.0.0.1:8080") &&
      (nodeEnv === "development" || nodeEnv === "test") &&
      allowInsecure === "true"
    );
  } catch {
    return false;
  }
}
