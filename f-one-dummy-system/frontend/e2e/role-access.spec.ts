import { expect, test } from "@playwright/test";

test.describe("Dummy role access", () => {
  test("USER cannot open admin pages or call admin APIs", async ({ page }) => {
    await page.goto("/login");
    await page.getByLabel("로그인 ID").fill("testuser");
    await page.getByLabel("비밀번호").fill("Test@1234!");
    await page.getByRole("button", { name: "로그인" }).click();
    await expect(
      page.getByText("테스트 사용자", { exact: true }),
    ).toBeVisible();
    await expect(
      page.getByRole("navigation").getByRole("button", { name: "사용자 관리" }),
    ).toHaveCount(0);

    const userListResponse = await page.request.get(
      "http://localhost:8090/api/users",
    );
    const adminConfigResponse = await page.request.get(
      "http://localhost:8090/api/test-config",
    );
    expect(userListResponse.status()).toBe(403);
    expect(adminConfigResponse.status()).toBe(403);

    await page.goto("/users");
    await expect(page.getByText("접근 권한이 없습니다")).toBeVisible();
    await page.goto("/api-test");
    await expect(page.getByText("접근 권한이 없습니다")).toBeVisible();
    await page.goto("/embed/users");
    await expect(page.getByText("접근 권한이 없습니다")).toBeVisible();
  });

  test("ADMIN can open admin pages and call admin APIs", async ({ page }) => {
    await page.goto("/login");
    await page.getByLabel("로그인 ID").fill("dummyadmin");
    await page.getByLabel("비밀번호").fill("Dummy@1234!");
    await page.getByRole("button", { name: "로그인" }).click();
    await expect(page.getByText("더미 관리자", { exact: true })).toBeVisible();
    await expect(
      page.getByRole("navigation").getByRole("button", { name: "사용자 관리" }),
    ).toBeVisible();

    const userListResponse = await page.request.get(
      "http://localhost:8090/api/users",
    );
    const adminConfigResponse = await page.request.get(
      "http://localhost:8090/api/test-config",
    );
    expect(userListResponse.status()).toBe(200);
    expect(adminConfigResponse.status()).toBe(200);

    await page.goto("/api-test");
    await expect(
      page.getByRole("heading", { name: "연동 테스트 제어판" }),
    ).toBeVisible();
    await expect(
      page.getByRole("heading", { name: "서버 동작 제어" }),
    ).toBeVisible();

    await page.goto("/users");
    try {
      const userRole = page.getByLabel("testuser 역할");
      await userRole.selectOption("ADMIN");
      await expect(userRole).toHaveValue("ADMIN");
      await userRole.selectOption("USER");
      await expect(userRole).toHaveValue("USER");

      const inactiveAccount = page.getByLabel("inactiveuser 활성 상태");
      await expect(inactiveAccount).not.toBeChecked();
      const activateResponse = page.waitForResponse(
        (response) =>
          response.url().endsWith("/api/admin/users/inactiveuser") &&
          response.request().method() === "PATCH",
      );
      await inactiveAccount.click();
      expect((await activateResponse).status()).toBe(200);
      await expect(inactiveAccount).toBeChecked();

      const deactivateResponse = page.waitForResponse(
        (response) =>
          response.url().endsWith("/api/admin/users/inactiveuser") &&
          response.request().method() === "PATCH",
      );
      await inactiveAccount.click();
      expect((await deactivateResponse).status()).toBe(200);
      await expect(inactiveAccount).not.toBeChecked();
    } finally {
      await page.request.patch(
        "http://localhost:8090/api/admin/users/testuser",
        {
          data: { role: "USER", active: true },
        },
      );
      await page.request.patch(
        "http://localhost:8090/api/admin/users/inactiveuser",
        { data: { role: "USER", active: false } },
      );
    }
  });

  test("inactive local account is rejected without preserving an old session", async ({
    page,
  }) => {
    await page.goto("/login");
    await page.getByLabel("로그인 ID").fill("dummyadmin");
    await page.getByLabel("비밀번호").fill("Dummy@1234!");
    await page.getByRole("button", { name: "로그인" }).click();
    await expect(page.getByText("더미 관리자", { exact: true })).toBeVisible();

    await page.getByRole("button", { name: "로그아웃" }).click();
    await page.getByLabel("로그인 ID").fill("inactiveuser");
    await page.getByLabel("비밀번호").fill("Test@1234!");
    await page.getByRole("button", { name: "로그인" }).click();
    await expect(
      page.getByText("로그인 정보가 올바르지 않습니다."),
    ).toBeVisible();
    const profileResponse = await page.request.get(
      "http://localhost:8090/api/auth/me",
    );
    expect(profileResponse.status()).toBe(401);
  });
});
