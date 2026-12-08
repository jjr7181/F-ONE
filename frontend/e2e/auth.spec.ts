import { test, expect } from "@playwright/test";

test.describe("인증", () => {
  test("인증되지 않은 사용자는 보호된 페이지 접근 시 로그인 화면으로 이동한다", async ({
    page,
  }) => {
    await page.goto("/");
    await expect(page).toHaveURL(/\/login$/);
    await expect(page.getByText("금융운영통합포탈")).toBeVisible();
  });

  test("잘못된 비밀번호로 로그인하면 오류 메시지를 표시한다", async ({
    page,
  }) => {
    await page.goto("/login");
    await page.getByLabel("로그인 ID").fill("admin");
    await page.getByLabel("비밀번호").fill("wrong-password");
    await page.getByRole("button", { name: "로그인" }).click();
    await expect(
      page.getByText("로그인 정보가 올바르지 않습니다."),
    ).toBeVisible();
    await expect(page).toHaveURL(/\/login$/);
  });

  test("올바른 자격 증명으로 로그인하면 포탈 홈으로 이동한다", async ({
    page,
  }) => {
    await page.goto("/login");
    await page.getByLabel("로그인 ID").fill("testuser01");
    await page.getByLabel("비밀번호").fill("TestUserPass123!");
    await page.getByRole("button", { name: "로그인" }).click();
    await expect(page).toHaveURL("http://localhost:3000/");
    await expect(
      page.getByRole("heading", { name: /환영합니다/ }),
    ).toBeVisible();
  });

  test("로그아웃하면 로그인 화면으로 돌아간다", async ({ page }) => {
    await page.goto("/login");
    await page.getByLabel("로그인 ID").fill("testuser01");
    await page.getByLabel("비밀번호").fill("TestUserPass123!");
    await page.getByRole("button", { name: "로그인" }).click();
    await expect(page).toHaveURL("http://localhost:3000/");

    await page.getByRole("button", { name: /테스트 사용자/ }).click();
    await page.getByText("로그아웃").click();
    await expect(page).toHaveURL(/\/login$/);
  });
});
