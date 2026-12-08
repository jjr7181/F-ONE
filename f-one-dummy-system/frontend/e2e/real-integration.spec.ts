import { expect, test, type Page } from "@playwright/test";

// 실제 F-ONE(3000/8080) + Dummy(3100/8090) 서버가 떠 있어야 한다. API 모킹 없음.
const FONE = "http://localhost:3000";
const ADMIN_ID = process.env.FONE_TEST_ID ?? "1180540";
const ADMIN_PW = process.env.FONE_TEST_PW ?? "";

test.skip(!ADMIN_PW, "FONE_TEST_PW 환경변수 필요");
test.describe.configure({ mode: "serial" });

async function foneLogin(page: Page) {
  await page.goto(`${FONE}/login`);
  await page.getByLabel("로그인 ID").fill(ADMIN_ID);
  await page.getByLabel("비밀번호").fill(ADMIN_PW);
  await page.getByRole("button", { name: "로그인" }).click();
  await expect(page).not.toHaveURL(/\/login/);
}

test("real SSO: F-ONE menu click → backend handoff → Dummy session → iframe", async ({
  page,
}) => {
  const log: string[] = [];
  const consoleErrors: string[] = [];
  page.on("console", (m) => m.type() === "error" && consoleErrors.push(m.text()));
  page.on("response", (r) => {
    if (r.status() >= 400) log.push(`ERR ${r.request().method()} ${r.url()} -> ${r.status()}`);
    const u = r.url();
    if (/\/api\/v1\/sso\/handoff|\/api\/auth\/f-one\/consume/.test(u))
      log.push(`${r.request().method()} ${u} -> ${r.status()}`);
  });
  const frameUrls: string[] = [];
  page.on("framenavigated", (f) => f !== page.mainFrame() && frameUrls.push(f.url()));

  await foneLogin(page);
  await page.getByRole("link", { name: "연동 테스트" }).click();

  const frame = page.frameLocator("iframe[title='외부 업무 시스템']");
  await expect(frame.getByText("외부 API 연동 테스트")).toBeVisible({ timeout: 15000 });
  await expect(frame.locator("header.topbar")).toHaveCount(0);
  await expect(frame.locator("aside.sidebar")).toHaveCount(0);
  await page.screenshot({ path: "test-results/real-sso-iframe.png" });

  console.log(log.join("\n"));
  console.log(
    "frame navigations:",
    frameUrls.map((url) => url.replace(/#code=[\w-]+$/, "#code=<redacted>")).join(" | "),
  );
  console.log("console errors:", consoleErrors.join(" | "));
  expect(log.some((l) => /handoff -> 200/.test(l))).toBeTruthy();
  expect(log.some((l) => /f-one\/consume -> 200/.test(l))).toBeTruthy();
  expect(frameUrls[0]).toMatch(/\/sso\/consume#code=[\w-]{43}$/);
  expect(frameUrls.some((u) => /[?&](ticket|employeeNo)=/.test(u))).toBeFalsy();
  expect(frameUrls.at(-1)).toBe("http://localhost:3100/embed/api-test");
});

const IFRAME = "iframe[title='외부 업무 시스템']";

test("real iframe: sub menu, reload, size, scroll, permissions", async ({ page }) => {
  await foneLogin(page);
  await page.setViewportSize({ width: 1280, height: 600 });
  const frame = page.frameLocator(IFRAME);

  await page.getByRole("link", { name: "업무 목록" }).click();
  await expect(frame.getByRole("heading", { name: "업무 목록" })).toBeVisible({ timeout: 15000 });
  await expect(frame.locator("header.topbar, aside.sidebar")).toHaveCount(0);
  await expect(page.locator("aside").first()).toBeVisible(); // F-ONE Left 유지
  await expect(page.locator("header").first()).toBeVisible(); // F-ONE Top 유지

  // 크기: iframe이 F-ONE 콘텐츠 영역을 채우고, 내부 .embed-root가 iframe 높이에 맞음
  const box = await page.locator(IFRAME).boundingBox();
  const main = await page.locator("main").boundingBox();
  expect(Math.abs(box!.width - main!.width)).toBeLessThan(2);
  expect(Math.abs(box!.height - main!.height)).toBeLessThan(2);
  const inner = await frame.locator(".embed-root").evaluate((el) => ({
    w: el.clientWidth, h: el.clientHeight, win: window.innerHeight, docScroll: document.documentElement.scrollHeight,
  }));
  expect(inner.h).toBe(inner.win);
  expect(inner.w).toBeGreaterThan(box!.width - 20);
  await page.screenshot({ path: "test-results/real-iframe-worklist.png" });

  // 내부 업무 기능 동작(실제 API): 조회
  await expect(frame.locator("table tbody tr").first()).toBeVisible();

  // 새로고침(F-ONE 전체) → 새 handoff로 같은 화면 복원
  await page.reload();
  await expect(frame.getByRole("heading", { name: "업무 목록" })).toBeVisible({ timeout: 15000 });

  // iframe 내부 새로고침 → Dummy 세션 쿠키로 /embed/work/list 유지
  const inFrame = page.frames().find((f) => f.url().includes(":3100"))!;
  await inFrame.evaluate(() => location.reload());
  await expect(frame.getByRole("heading", { name: "업무 목록" })).toBeVisible({ timeout: 15000 });
  expect(page.frames().find((f) => f.url().includes(":3100"))!.url()).toBe("http://localhost:3100/embed/work/list");

  // 파일 메뉴
  await page.getByRole("link", { name: "파일 관리" }).click();
  await expect(frame.getByRole("heading", { name: "파일 관리" })).toBeVisible({ timeout: 15000 });

  // 화면 작게: 레이아웃 깨짐 없음(가로 스크롤 없음)
  await page.setViewportSize({ width: 900, height: 400 });
  const overflowX = await frame.locator(".embed-root").evaluate((el) => el.scrollWidth - el.clientWidth);
  expect(overflowX).toBeLessThanOrEqual(1);

  // Dummy USER 권한: 사용자 관리 차단
  await page.locator("a[href='/systems/DUMMY_EXTERNAL/USERS']").click();
  await expect(frame.getByText("접근 권한이 없습니다")).toBeVisible({ timeout: 15000 });
});

test("real: Dummy blocks embedding from non-allowed origin and stores no handoff data", async ({ page, context }) => {
  // 허용 출처(localhost:3000)가 아닌 localhost:3100 에서 Dummy 화면을 iframe으로 삽입
  await page.goto("http://localhost:3100/login");
  await page.evaluate(() => {
    const f = document.createElement("iframe");
    f.id = "evil";
    f.src = "http://localhost:3100/embed";
    document.body.appendChild(f);
  });
  await page.waitForTimeout(2000);
  const evil = page.frames().find((f) => f !== page.mainFrame());
  expect(evil?.url() ?? "").toMatch(/chrome-error|about:blank/);

  // 허용 출처 로그인 후 SSO 진입 → 사번이나 연결 코드가 저장되지 않음
  await foneLogin(page);
  await page.getByRole("link", { name: "연동 테스트" }).click();
  await expect(page.frameLocator(IFRAME).getByText("외부 API 연동 테스트")).toBeVisible({ timeout: 15000 });
  const dummyFrame = page.frames().find((f) => f.url().includes(":3100"))!;
  const stored = await dummyFrame.evaluate(() => JSON.stringify({ l: { ...localStorage }, s: { ...sessionStorage } }));
  expect(stored).not.toMatch(/ticket|employeeNo|handoffCode/i);
  const cookies = await context.cookies("http://localhost:3100");
  const sid = cookies.find((c) => c.name === "connect.sid")!;
  console.log("dummy cookie:", { httpOnly: sid.httpOnly, sameSite: sid.sameSite, secure: sid.secure });
  expect(sid.httpOnly).toBe(true);
});
