const TIMEOUT_MS = 4000;

// 사용자의 브라우저에서 해당 주소로 연결이 되는지만 확인한다.
// 다른 출처라 응답 내용은 볼 수 없으므로(no-cors), 어떤 HTTP 응답이든 오면 접속 가능으로 본다.
export async function checkReachable(url: string): Promise<boolean> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), TIMEOUT_MS);
  try {
    await fetch(url, {
      mode: "no-cors",
      cache: "no-store",
      credentials: "omit",
      signal: controller.signal,
    });
    return true;
  } catch {
    return false;
  } finally {
    clearTimeout(timer);
  }
}
