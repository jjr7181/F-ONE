import { test, expect } from "@playwright/test";

test.describe("관리자 시나리오", () => {
  test.beforeEach(async ({ page }) => {
    await page.goto("/login");
    await page.getByLabel("로그인 ID").fill("admin");
    await page.getByLabel("비밀번호").fill("DevAdmin123x");
    await page.getByRole("button", { name: "로그인" }).click();
    await expect(page).toHaveURL("http://localhost:3000/");
  });

  test("사용자 목록을 조회할 수 있다", async ({ page }) => {
    await page.getByRole("link", { name: "사용자 관리" }).click();
    await expect(page).toHaveURL(/\/admin\/users$/);
    await expect(
      page.getByRole("cell", { name: "admin", exact: true }),
    ).toBeVisible();
  });

  test("시스템 목록을 조회할 수 있다", async ({ page }) => {
    await page.getByRole("link", { name: "등록 시스템 관리" }).click();
    await expect(page).toHaveURL(/\/admin\/systems$/);
    await expect(
      page.getByRole("heading", { name: "등록 시스템 관리" }),
    ).toBeVisible();
    await expect(page.getByRole("tab", { name: "시스템 관리" })).toBeVisible();
  });

  test("신청 승인 관리 화면에서 상태 탭을 전환할 수 있다", async ({ page }) => {
    await page.getByRole("link", { name: "신청 승인 관리" }).click();
    await expect(page).toHaveURL(/\/admin\/requests$/);
    await page.getByRole("tab", { name: "승인 완료" }).click();
    await expect(page.getByRole("tab", { name: "승인 완료" })).toHaveAttribute(
      "aria-selected",
      "true",
    );
  });

  test("공지사항을 등록하고 목록에서 확인할 수 있다", async ({ page }) => {
    await page.getByRole("link", { name: "공지사항 관리" }).click();
    await expect(page).toHaveURL(/\/admin\/notices$/);

    await page.getByRole("button", { name: "공지 등록" }).click();
    const title = `E2E 테스트 공지 ${Date.now()}`;
    await page.getByLabel("제목").fill(title);

    const contentEditor = page
      .getByTestId("notice-content-editor")
      .locator('[contenteditable="true"]');
    await contentEditor.click();
    await contentEditor.pressSequentially(
      "Playwright E2E 테스트로 생성된 공지입니다.",
    );
    await page.getByRole("button", { name: "저장" }).click();

    await expect(page.getByText(title)).toBeVisible();
  });
});
