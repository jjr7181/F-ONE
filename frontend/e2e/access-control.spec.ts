import { test, expect } from "@playwright/test";

test.describe("권한 검증", () => {
  test("일반 사용자는 관리자 메뉴가 보이지 않고 admin URL 직접 접근 시 홈으로 리다이렉트된다", async ({
    page,
  }) => {
    await page.goto("/login");
    await page.getByLabel("로그인 ID").fill("testuser01");
    await page.getByLabel("비밀번호").fill("TestUserPass123!");
    await page.getByRole("button", { name: "로그인" }).click();
    await expect(page).toHaveURL("http://localhost:3000/");

    await expect(page.getByRole("heading", { name: "포탈 관리" })).toHaveCount(
      0,
    );

    await page.goto("/admin/users");
    await expect(page).toHaveURL("http://localhost:3000/");
  });

  test("미인증 상태에서 공지사항 등 보호된 페이지에 직접 접근하면 로그인 화면으로 이동한다", async ({
    page,
  }) => {
    await page.goto("/notices");
    await expect(page).toHaveURL(/\/login$/);
  });

  test("관리자는 포탈 관리 메뉴와 admin 화면에 접근할 수 있다", async ({
    page,
  }) => {
    await page.goto("/login");
    await page.getByLabel("로그인 ID").fill("admin");
    await page.getByLabel("비밀번호").fill("DevAdmin123x");
    await page.getByRole("button", { name: "로그인" }).click();
    await expect(page).toHaveURL("http://localhost:3000/");

    await expect(
      page.getByRole("heading", { name: "포탈 관리" }),
    ).toBeVisible();
    await page.goto("/admin/users");
    await expect(page).toHaveURL(/\/admin\/users$/);
    await expect(
      page.getByRole("heading", { name: "사용자 관리" }),
    ).toBeVisible();
  });
});
