import axios from "axios";
import session from "express-session";
import request from "supertest";
import { afterEach, describe, expect, it, vi } from "vitest";
import { app } from "./server.js";

vi.hoisted(() => {
  process.env.F_ONE_BACKEND_URL = "http://localhost:8080";
  process.env.ALLOW_INSECURE_F_ONE_BACKEND_FOR_DEV = "true";
  process.env.FONE_SSO_SHARED_SECRET = "test-only-fone-integration-key-123456";
  process.env.ALLOW_INSECURE_F_ONE_LOGIN_FOR_DEV = "true";
  process.env.NODE_ENV = "test";
});

describe("dummy external contract", () => {
  const originalMenuAllowlist = process.env.MENU_API_ALLOWED_IPS;
  afterEach(() => {
    vi.restoreAllMocks();
    if (originalMenuAllowlist === undefined)
      delete process.env.MENU_API_ALLOWED_IPS;
    else process.env.MENU_API_ALLOWED_IPS = originalMenuAllowlist;
  });

  it("serves menu metadata to an allowlisted network source without HMAC", async () => {
    process.env.MENU_API_ALLOWED_IPS = "127.0.0.1,::1";
    const response = await request(app).get("/api/portal/menus");
    expect(response.status).toBe(200);
    expect(response.body.systemId).toBe("DUMMY_EXTERNAL");
    expect(response.body.version).toBe(1);
    expect(response.body.menus).toHaveLength(6);
    expect(response.body.menus[0]).toEqual({
      menuCode: "HOME",
      parentCode: null,
      menuName: "시스템 홈",
      menuUrl: "/embed/home",
      sortOrder: 1,
      useYn: "Y",
    });
  });

  it("denies menu access when the source IP allowlist is empty", async () => {
    delete process.env.MENU_API_ALLOWED_IPS;
    const response = await request(app).get("/api/portal/menus");
    expect(response.status).toBe(403);
    expect(response.body.code).toBe("MENU_SOURCE_NOT_ALLOWED");
  });

  it("does not trust spoofed forwarded IP headers for menu access", async () => {
    delete process.env.MENU_API_ALLOWED_IPS;
    const response = await request(app)
      .get("/api/portal/menus")
      .set("X-Forwarded-For", "127.0.0.1");
    expect(response.status).toBe(403);
    expect(response.body.code).toBe("MENU_SOURCE_NOT_ALLOWED");
  });

  it("creates and clears an independent session", async () => {
    const agent = request.agent(app);
    const login = await agent
      .post("/api/auth/login")
      .send({ loginId: "dummyadmin", password: "Dummy@1234!" });
    expect(login.status).toBe(200);
    const me = await agent.get("/api/auth/me");
    expect(me.body.data.loginId).toBe("dummyadmin");
    expect((await agent.post("/api/auth/logout")).status).toBe(200);
    expect((await agent.get("/api/auth/me")).status).toBe(401);
  });

  it("creates requested user sessions and serves demo APIs", async () => {
    const ids = ["1180540", "1180295", "1180485", "1180519"];
    for (const loginId of ids) {
      const agent = request.agent(app);
      const login = await agent
        .post("/api/auth/login")
        .send({ loginId, password: "Test@1234!" });
      expect(login.status).toBe(200);
      expect(login.body.data.loginId).toBe(loginId);

      const profile = await agent.get("/api/demo/profile");
      expect(profile.status).toBe(200);
      expect(profile.body.data.loginId).toBe(loginId);

      const echo = await agent
        .post("/api/demo/echo")
        .send({ message: `hello ${loginId}` });
      expect(echo.status).toBe(201);
      expect(echo.body.data.message).toBe(`hello ${loginId}`);
      expect(echo.body.data.loginId).toBe(loginId);
    }
  });

  it("exposes demo status and protects session APIs", async () => {
    const status = await request(app).get("/api/demo/status");
    expect(status.status).toBe(200);
    expect(status.body.data.status).toBe("UP");
    expect((await request(app).get("/api/demo/profile")).status).toBe(401);
    expect(
      (await request(app).post("/api/demo/echo").send({ message: "hello" }))
        .status,
    ).toBe(401);
  });

  it("creates an authenticated short-lived handoff and consumes it once", async () => {
    const login = await request(app)
      .post("/api/auth/f-one/login")
      .set("X-FONE-Integration-Key", "test-only-fone-integration-key-123456")
      .send({
        employeeNo: "testuser",
        systemId: "SYS_ANYTHING",
        menuCode: "WORK_LIST",
      });
    expect(login.status).toBe(200);
    expect(login.body.data.consumePath).toBe("/sso/consume");
    const { handoffCode } = login.body.data;
    expect(handoffCode).toMatch(/^[A-Za-z0-9_-]{43}$/);

    const agent = request.agent(app);
    const consume = await agent
      .post("/api/auth/f-one/consume")
      .send({ handoffCode });
    expect(consume.status).toBe(200);
    expect(consume.headers["set-cookie"]?.[0]).toMatch(/HttpOnly/i);
    expect(consume.body.data).toMatchObject({
      loginId: "testuser",
      role: "USER",
      menuCode: "WORK_LIST",
    });
    expect((await agent.get("/api/auth/me")).status).toBe(200);
    expect((await request(app).post("/api/auth/f-one/consume").send({ handoffCode })).status).toBe(401);
  });

  it("rejects unauthorized callers and unknown or inactive employees", async () => {
    const payload = {
      employeeNo: "testuser",
      menuCode: "WORK_LIST",
    };
    const unauthorized = await request(app).post("/api/auth/f-one/login").send(payload);
    expect(unauthorized.status).toBe(401);

    for (const employeeNo of ["missing-user", "inactiveuser"]) {
      const response = await request(app)
        .post("/api/auth/f-one/login")
        .set("X-FONE-Integration-Key", "test-only-fone-integration-key-123456")
        .send({ ...payload, employeeNo });
      expect(response.status).toBe(403);
    }

    const invalidCode = await request(app)
      .post("/api/auth/f-one/consume")
      .send({ handoffCode: "A".repeat(43) });
    expect(invalidCode.status).toBe(401);
    expect((await request(app).get("/api/auth/me")).status).toBe(401);
  });

  it("rejects the removed browser ticket-login endpoint", async () => {
    const localLogin = await request(app)
      .post("/api/sso/consume")
      .send({ ticket: "T".repeat(43) });
    expect(localLogin.status).toBe(410);
    expect(localLogin.body.code).toBe("TICKET_LOGIN_REMOVED");
    expect((await request(app).get("/api/auth/me")).status).toBe(401);
  });

  it("rejects inactive accounts for ordinary login", async () => {
    const login = await request(app)
      .post("/api/auth/login")
      .send({ loginId: "inactiveuser", password: "Test@1234!" });
    expect(login.status).toBe(401);
  });

  it("rejects a malformed session handoff without creating a session", async () => {
    const exchange = await request(app)
      .post("/api/sso/consume")
      .send({ ticket: "T".repeat(43) });
    expect(exchange.status).toBe(410);
    expect((await request(app).get("/api/auth/me")).status).toBe(401);
  });

  it("rejects local login for an inactive account and clears the old session", async () => {
    const agent = request.agent(app);
    await agent
      .post("/api/auth/login")
      .send({ loginId: "dummyadmin", password: "Dummy@1234!" });

    const login = await agent
      .post("/api/auth/login")
      .send({ loginId: "inactiveuser", password: "Test@1234!" });
    expect(login.status).toBe(401);
    expect((await agent.get("/api/auth/me")).status).toBe(401);
  });

  it("allows local ADMIN access to admin APIs while USER gets 403", async () => {
    const user = request.agent(app);
    await user
      .post("/api/auth/login")
      .send({ loginId: "testuser", password: "Test@1234!" });
    expect((await user.get("/api/users")).status).toBe(403);
    expect((await user.get("/api/test-config")).status).toBe(403);

    const admin = request.agent(app);
    await admin
      .post("/api/auth/login")
      .send({ loginId: "dummyadmin", password: "Dummy@1234!" });
    expect((await admin.get("/api/users")).status).toBe(200);
    expect((await admin.get("/api/test-config")).status).toBe(200);
  });

  it("revalidates role changes and account deactivation on existing sessions", async () => {
    const admin = request.agent(app);
    await admin
      .post("/api/auth/login")
      .send({ loginId: "dummyadmin", password: "Dummy@1234!" });
    const user = request.agent(app);
    await user
      .post("/api/auth/login")
      .send({ loginId: "testuser", password: "Test@1234!" });

    expect((await user.get("/api/users")).status).toBe(403);
    const promoted = await admin
      .patch("/api/admin/users/testuser")
      .send({ role: "ADMIN" });
    expect(promoted.status).toBe(200);
    expect((await user.get("/api/users")).status).toBe(200);

    const deactivated = await admin
      .patch("/api/admin/users/testuser")
      .send({ active: false });
    expect(deactivated.status).toBe(200);
    expect((await user.get("/api/auth/me")).status).toBe(401);
    expect((await user.get("/api/test-config")).status).toBe(401);

    await admin
      .patch("/api/admin/users/testuser")
      .send({ role: "USER", active: true });
  });

  it("rejects invalid roles in account administration", async () => {
    const admin = request.agent(app);
    await admin
      .post("/api/auth/login")
      .send({ loginId: "dummyadmin", password: "Dummy@1234!" });
    const response = await admin
      .patch("/api/admin/users/testuser")
      .send({ role: "SUPERADMIN" });
    expect(response.status).toBe(400);
    expect(response.body.code).toBe("INVALID_USER_UPDATE");
  });
});
