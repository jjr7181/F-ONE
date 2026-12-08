import { test, expect } from "@playwright/test";
test("dummy system login and dashboard", async ({ page }) => {
  await page.goto("/");
  await page.getByLabel("로그인 ID").fill("dummyadmin");
  await page.getByLabel("비밀번호").fill("Dummy@1234!");
  await page.getByRole("button", { name: "로그인" }).click();
  await expect(page.getByText("더미 업무 시스템")).toBeVisible();
  await expect(page.getByText("SESSION")).toBeVisible();
});

test("removes a failed handoff code from the URL", async ({ page }) => {
  await page.route("**/api/auth/f-one/consume", (route) => route.abort());
  await page.goto(
    "/sso/consume#code=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA",
  );
  await expect(page.getByText("외부 시스템 인증 실패")).toBeVisible();
  expect(new URL(page.url()).hash).toBe("");
});

test("does not call the backend when a handoff code is missing", async ({
  page,
}) => {
  let consumeRequests = 0;
  page.on("request", (request) => {
    if (request.url().includes("/api/auth/f-one/consume")) consumeRequests += 1;
  });
  await page.goto("/sso/consume");
  await expect(page.getByText("외부 시스템 인증 실패")).toBeVisible();
  expect(consumeRequests).toBe(0);
});
