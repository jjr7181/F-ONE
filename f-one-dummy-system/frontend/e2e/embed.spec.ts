import { expect, test, type Page } from "@playwright/test";

async function login(page: Page, loginId: string, password: string) {
  await page.goto("/login");
  await page.getByLabel("로그인 ID").fill(loginId);
  await page.getByLabel("비밀번호").fill(password);
  await page.getByRole("button", { name: "로그인" }).click();
}

test.describe("Embed layout", () => {
  test("normal routes show Top, Left and Main", async ({ page }) => {
    await login(page, "dummyadmin", "Dummy@1234!");
    await expect(page.locator("header.topbar")).toBeVisible();
    await expect(page.locator("aside.sidebar")).toBeVisible();
    await page.goto("/work");
    await expect(page.locator("main.content")).toContainText("업무 목록");
    await expect(page.locator("header.topbar")).toBeVisible();
  });

  test("embed routes render only Main with shared business pages", async ({
    page,
  }) => {
    await login(page, "dummyadmin", "Dummy@1234!");
    const cases: [string, string][] = [
      ["/embed", "더미 업무 시스템"],
      ["/embed/work", "업무 목록"],
      ["/embed/files", "파일 관리"],
      ["/embed/users", "사용자 조회"],
    ];
    for (const [path, heading] of cases) {
      await page.goto(path);
      await expect(page.getByRole("heading", { name: heading })).toBeVisible();
      await expect(page.locator("header.topbar")).toHaveCount(0);
      await expect(page.locator("aside.sidebar")).toHaveCount(0);
      await page.reload();
      await expect(page).toHaveURL(new RegExp(`${path}$`));
      await expect(page.getByRole("heading", { name: heading })).toBeVisible();
    }
  });

  test("embed content scrolls inside the viewport", async ({ page }) => {
    await login(page, "dummyadmin", "Dummy@1234!");
    await page.setViewportSize({ width: 800, height: 200 });
    await page.goto("/embed/users");
    const metrics = await page.locator(".embed-root").evaluate((el) => ({
      client: el.clientHeight,
      scroll: el.scrollHeight,
      overflowY: getComputedStyle(el).overflowY,
    }));
    expect(metrics.client).toBeLessThanOrEqual(200);
    expect(metrics.overflowY).toBe("auto");
    expect(metrics.scroll).toBeGreaterThan(metrics.client);
  });

  test("handoff consume moves to the embed path of the menuCode", async ({
    page,
  }) => {
    const user = (menuCode: string) => ({
      success: true,
      data: {
        id: "u1",
        loginId: "dummyadmin",
        displayName: "더미 관리자",
        role: "ADMIN",
        menuCode,
      },
    });
    await page.route("**/api/auth/f-one/consume", (route) => {
      const code = route.request().postDataJSON().handoffCode.startsWith("good")
        ? "WORK_LIST"
        : "UNKNOWN";
      return route.fulfill({ json: user(code) });
    });
    await page.goto("/sso/consume#code=good");
    await expect(page).toHaveURL(/\/embed\/work\/list$/);
    await expect(page.getByRole("heading", { name: "업무 목록" })).toBeVisible();
    await expect(page.locator("header.topbar")).toHaveCount(0);

    await page.goto("/sso/consume#code=bad");
    await expect(page.getByText("허용되지 않은 업무 메뉴입니다.")).toBeVisible();
  });
});
