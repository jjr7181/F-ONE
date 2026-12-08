import { test, expect } from "@playwright/test";

test.describe("일반 사용자 시나리오", () => {
  test.beforeEach(async ({ page }) => {
    await page.goto("/login");
    await page.getByLabel("로그인 ID").fill("testuser01");
    await page.getByLabel("비밀번호").fill("TestUserPass123!");
    await page.getByRole("button", { name: "로그인" }).click();
    await expect(page).toHaveURL("http://localhost:3000/");
  });

  test("포탈 홈에서 공지사항과 바로가기를 확인할 수 있다", async ({ page }) => {
    await expect(page.getByText("최근 공지사항")).toBeVisible();
    await page.getByRole("link", { name: "시스템 이용 신청" }).first().click();
    await expect(page).toHaveURL(/\/requests\/new$/);
  });

  test("나의 신청 내역 페이지로 이동할 수 있다", async ({ page }) => {
    await page
      .getByRole("navigation")
      .getByRole("link", { name: "나의 신청 내역" })
      .click();
    await expect(page).toHaveURL(/\/requests\/me$/);
    await expect(
      page.getByRole("heading", { name: "나의 신청 내역" }),
    ).toBeVisible();
  });

  test("공지사항 목록을 조회하고 상세로 이동할 수 있다", async ({ page }) => {
    await page.getByRole("link", { name: "공지사항" }).click();
    await expect(page).toHaveURL(/\/notices$/);
    const noticeLink = page.getByRole("link", { name: /시스템 점검 안내/ });
    if (await noticeLink.count()) {
      await noticeLink.first().click();
      await expect(page).toHaveURL(/\/notices\/.+/);
    }
  });

  test("내 정보 관리에서 내 정보를 확인할 수 있다", async ({ page }) => {
    await page.getByRole("link", { name: "내 정보 관리" }).click();
    await expect(page).toHaveURL(/\/profile$/);
    await expect(page.getByText("testuser01")).toBeVisible();

    await expect(
      page.getByRole("tab", { name: "외부 시스템 계정" }),
    ).toHaveCount(0);
  });
});
