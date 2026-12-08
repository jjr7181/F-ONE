import { expect, test, type Page } from "@playwright/test";

const testPassword = process.env.FONE_SSO_TEST_PASSWORD;

async function openDummyMenu(page: Page, loginId: string) {
  await page.goto("/login");
  await page.getByLabel("로그인 ID").fill(loginId);
  await page.getByLabel("비밀번호").fill(testPassword ?? "");
  await page.getByRole("button", { name: "로그인" }).click();
  await expect(page).toHaveURL("http://localhost:3000/");
  await page.getByRole("link", { name: "연동 테스트" }).click();
  await expect(page).toHaveURL(/\/systems\/DUMMY_EXTERNAL\/API_TEST$/);
}

test.describe("F-ONE to Dummy SSO role mapping", () => {
  test("USER SSO maps to local USER and blocks admin surfaces", async ({
    page,
    context,
  }) => {
    test.skip(
      !testPassword,
      "Set FONE_SSO_TEST_PASSWORD after provisioning F-ONE test users.",
    );
    await openDummyMenu(page, "testuser");

    const dummyFrame = page.frameLocator('iframe[title="외부 업무 시스템"]');
    await expect(dummyFrame.getByText("현재 세션: testuser")).toBeVisible();
    await dummyFrame.getByRole("button", { name: "GET 세션 사용자" }).click();
    await expect(dummyFrame.locator("pre")).toContainText('"role": "USER"');

    const dummyPage = await context.newPage();
    await dummyPage.goto("http://localhost:3100/users");
    await expect(dummyPage.getByText("접근 권한이 없습니다")).toBeVisible();
    expect(
      (
        await dummyPage.request.get("http://localhost:8090/api/test-config")
      ).status(),
    ).toBe(403);
  });

  test("ADMIN SSO maps to local ADMIN and allows admin surfaces", async ({
    page,
    context,
  }) => {
    test.skip(
      !testPassword,
      "Set FONE_SSO_TEST_PASSWORD after provisioning F-ONE test users.",
    );
    await openDummyMenu(page, "dummyadmin");

    const dummyFrame = page.frameLocator('iframe[title="외부 업무 시스템"]');
    await expect(dummyFrame.getByText("현재 세션: dummyadmin")).toBeVisible();
    await dummyFrame.getByRole("button", { name: "GET 세션 사용자" }).click();
    await expect(dummyFrame.locator("pre")).toContainText('"role": "ADMIN"');

    const dummyPage = await context.newPage();
    await dummyPage.goto("http://localhost:3100/api-test");
    await expect(
      dummyPage.getByRole("heading", { name: "서버 동작 제어" }),
    ).toBeVisible();
    expect(
      (
        await dummyPage.request.get("http://localhost:8090/api/test-config")
      ).status(),
    ).toBe(200);
  });

  for (const loginId of ["fail", "inactiveuser"]) {
    test(`${loginId} is rejected by Dummy account policy`, async ({ page }) => {
      test.skip(
        !testPassword,
        "Set FONE_SSO_TEST_PASSWORD after provisioning F-ONE test users.",
      );
      await openDummyMenu(page, loginId);
      const dummyFrame = page.frameLocator('iframe[title="외부 업무 시스템"]');
      await expect(
        dummyFrame.getByRole("heading", { name: "외부 시스템 인증 실패" }),
      ).toBeVisible();
    });
  }
});
