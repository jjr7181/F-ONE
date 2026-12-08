import "dotenv/config";
import express, {
  type Request,
  type Response,
  type NextFunction,
} from "express";
import cors from "cors";
import session from "express-session";
import multer from "multer";
import axios from "axios";
import crypto from "node:crypto";
import fs from "node:fs";
import path from "node:path";
import { isAllowedFOneBackendUrl } from "./f-one-transport.js";

type Role = "ADMIN" | "USER";
type User = {
  id: string;
  loginId: string;
  displayName: string;
  role: Role;
  active: boolean;
  menuCode?: string;
};
type Menu = {
  menuCode: string;
  parentCode: string | null;
  menuName: string;
  menuUrl: string;
  sortOrder: number;
  useYn: "Y" | "N";
};
type LogEntry = {
  at: string;
  method: string;
  path: string;
  status: number;
  durationMs: number;
  result: string;
  error?: string;
};

declare module "express-session" {
  interface SessionData {
    user?: User;
  }
}

const app = express();
const port = Number(process.env.PORT ?? 8090);
const host = process.env.HOST ?? "0.0.0.0";
const systemId = process.env.DUMMY_SYSTEM_ID ?? "DUMMY_EXTERNAL";
const fOneBackendUrl = process.env.F_ONE_BACKEND_URL ?? "http://localhost:8080";
const fOneIntegrationKey = process.env.FONE_SSO_SHARED_SECRET ?? "";
const allowInsecureFOneLoginForDev =
  process.env.NODE_ENV !== "production" &&
  process.env.ALLOW_INSECURE_F_ONE_LOGIN_FOR_DEV === "true";
const allowFOneBackendUrl = isAllowedFOneBackendUrl(
  fOneBackendUrl,
  process.env.NODE_ENV,
  process.env.ALLOW_INSECURE_F_ONE_BACKEND_FOR_DEV,
);
const allowedMenuSyncIps = () =>
  (process.env.MENU_API_ALLOWED_IPS ?? "")
    .split(",")
    .map((ip) => ip.trim())
    .filter(Boolean);
const frameAncestors = process.env.FRAME_ANCESTORS ?? "http://localhost:3000";
const uploadDir = path.resolve(process.env.UPLOAD_DIR ?? "./uploads");
fs.mkdirSync(uploadDir, { recursive: true });

const users: User[] = [
  {
    id: "dummy-admin-001",
    loginId: process.env.DUMMY_ADMIN_LOGIN ?? "dummyadmin",
    displayName: "더미 관리자",
    role: "ADMIN",
    active: true,
  },
  {
    id: "dummy-user-001",
    loginId: process.env.DUMMY_USER_LOGIN ?? "testuser",
    displayName: "테스트 사용자",
    role: "USER",
    active: true,
  },
  {
    id: "dummy-inactive-user-001",
    loginId: "inactiveuser",
    displayName: "비활성 사용자",
    role: "USER",
    active: false,
  },
  ...["1180540", "1180295", "1180485", "1180519"].map(
    (loginId, index): User => ({
      id: `dummy-requested-user-${index + 1}`,
      loginId,
      displayName: loginId,
      role: "USER",
      active: true,
    }),
  ),
];
const passwords = new Map([
  [users[0].loginId, process.env.DUMMY_ADMIN_PASSWORD ?? "Dummy@1234!"],
  [users[1].loginId, process.env.DUMMY_USER_PASSWORD ?? "Test@1234!"],
  ...users.slice(2).map((user) => [user.loginId, "Test@1234!"] as const),
]);
type Handoff = {
  user: User;
  menuCode: string;
  expiresAt: number;
};
const handoffs = new Map<string, Handoff>();
let menus: Menu[] = [
  {
    menuCode: "HOME",
    parentCode: null,
    menuName: "시스템 홈",
    menuUrl: "/embed/home",
    sortOrder: 1,
    useYn: "Y",
  },
  {
    menuCode: "USERS",
    parentCode: null,
    menuName: "사용자 관리",
    menuUrl: "/embed/users",
    sortOrder: 2,
    useYn: "Y",
  },
  {
    menuCode: "WORK",
    parentCode: null,
    menuName: "업무 관리",
    menuUrl: "/embed/work",
    sortOrder: 3,
    useYn: "Y",
  },
  {
    menuCode: "WORK_LIST",
    parentCode: "WORK",
    menuName: "업무 목록",
    menuUrl: "/embed/work/list",
    sortOrder: 1,
    useYn: "Y",
  },
  {
    menuCode: "FILES",
    parentCode: null,
    menuName: "파일 관리",
    menuUrl: "/embed/files",
    sortOrder: 4,
    useYn: "Y",
  },
  {
    menuCode: "API_TEST",
    parentCode: null,
    menuName: "연동 테스트",
    menuUrl: "/embed/api-test",
    sortOrder: 5,
    useYn: "Y",
  },
];
let workItems = [
  {
    id: "work-001",
    title: "장애 대응 훈련",
    status: "진행 중",
    owner: "testuser",
  },
];
let files: {
  id: string;
  name: string;
  size: number;
  path: string;
  uploadedAt: string;
}[] = [];
let logs: LogEntry[] = [];
let config = {
  forcedStatus: 0,
  delayMs: 0,
  loginMode: "success" as "success" | "failure",
  iframeMode: "allow" as "allow" | "deny",
  uploadEnabled: true,
};

app.use(cors({ origin: true, credentials: true }));
app.use(express.json({ limit: "2mb" }));
const sessionMiddleware = session({
  secret: process.env.SESSION_SECRET ?? "dummy-session-secret",
  resave: false,
  saveUninitialized: false,
  cookie: {
    httpOnly: true,
    secure: process.env.SESSION_SECURE === "true",
    sameSite:
      (process.env.SESSION_SAME_SITE as "lax" | "strict" | "none") ?? "lax",
    maxAge: 30 * 60 * 1000,
  },
});
app.use(sessionMiddleware);
app.use((req, res, next) => {
  const started = Date.now();
  res.on("finish", () =>
    logs.unshift({
      at: new Date().toISOString(),
      method: req.method,
      path: req.path,
      status: res.statusCode,
      durationMs: Date.now() - started,
      result: res.statusCode < 400 ? "success" : "failure",
    }),
  );
  next();
});
app.use((req, res, next) => {
  if (config.iframeMode === "deny") res.setHeader("X-Frame-Options", "DENY");
  else
    res.setHeader(
      "Content-Security-Policy",
      `frame-ancestors ${frameAncestors}`,
    );
  next();
});

function fail(res: Response, status: number, code: string, message: string) {
  return res.status(status).json({ success: false, code, message, data: null });
}
function ok(res: Response, data: unknown, message = "OK") {
  return res.json({ success: true, code: "SUCCESS", message, data });
}
function findActiveUser(loginId: string | undefined) {
  const user = users.find((item) => item.loginId === loginId);
  if (!user?.active || (user.role !== "USER" && user.role !== "ADMIN"))
    return undefined;
  return user;
}
function regenerateSession(req: Request) {
  return new Promise<void>((resolve, reject) => {
    req.session.regenerate((error) => (error ? reject(error) : resolve()));
  });
}
function destroySession(req: Request) {
  return new Promise<void>((resolve, reject) => {
    if (!req.session) return resolve();
    req.session.destroy((error) => (error ? reject(error) : resolve()));
  });
}
function saveSession(req: Request) {
  return new Promise<void>((resolve, reject) => {
    req.session.save((error) => (error ? reject(error) : resolve()));
  });
}
async function requireAuth(req: Request, res: Response, next: NextFunction) {
  const sessionUser = req.session.user;
  if (!sessionUser)
    return fail(res, 401, "AUTHENTICATION_REQUIRED", "인증이 필요합니다.");
  const account = findActiveUser(sessionUser.loginId);
  if (!account) {
    try {
      await destroySession(req);
    } catch {
      return fail(
        res,
        500,
        "SESSION_INVALIDATION_FAILED",
        "세션을 종료하지 못했습니다.",
      );
    }
    return fail(
      res,
      401,
      "ACCOUNT_INACTIVE",
      "사용자 계정이 없거나 비활성 상태입니다.",
    );
  }
  req.session.user = { ...account, menuCode: sessionUser.menuCode };
  next();
}
function requireAdmin(req: Request, res: Response, next: NextFunction) {
  void requireAuth(req, res, () => {
    if (req.session.user?.role !== "ADMIN")
      return fail(res, 403, "ACCESS_DENIED", "관리자 권한이 필요합니다.");
    next();
  });
}
function normalizedRemoteAddress(request: Request) {
  return request.socket.remoteAddress?.replace(/^::ffff:/, "");
}
function isLocalNetworkAddress(address: string) {
  if (["127.0.0.1", "::1"].includes(address)) return true;
  const v4 = address.match(/^(\d{1,3})\.(\d{1,3})\.\d{1,3}\.\d{1,3}$/);
  if (v4) {
    const [a, b] = [Number(v4[1]), Number(v4[2])];
    return (
      a === 10 ||
      a === 127 ||
      (a === 172 && b >= 16 && b <= 31) ||
      (a === 192 && b === 168) ||
      (a === 169 && b === 254)
    );
  }
  return /^(fc|fd|fe80)/i.test(address);
}
function isAllowedMenuSyncSource(request: Request) {
  const remoteAddress = normalizedRemoteAddress(request);
  return Boolean(remoteAddress && allowedMenuSyncIps().includes(remoteAddress));
}
async function maybeFault(res: Response) {
  if (config.delayMs > 0)
    await new Promise((resolve) => setTimeout(resolve, config.delayMs));
  if (config.forcedStatus) {
    const status = config.forcedStatus;
    config.forcedStatus = 0;
    return fail(
      res,
      status,
      `FORCED_${status}`,
      `테스트용 HTTP ${status} 오류입니다.`,
    );
  }
  return null;
}

app.get("/health", (_req, res) =>
  ok(res, { systemId, status: "UP" }, "더미 시스템 정상"),
);
app.get("/api/portal/menus", async (req, res) => {
  if (!isAllowedMenuSyncSource(req))
    return fail(
      res,
      403,
      "MENU_SOURCE_NOT_ALLOWED",
      "허용되지 않은 F-ONE 출발지입니다.",
    );
  if (await maybeFault(res)) return;
  return res.json({ systemId, version: 1, menus });
});
app.get("/api/test-error", (_req, res) =>
  fail(res, 500, "FORCED_500", "테스트용 서버 오류입니다."),
);
app.get("/api/demo/status", (_req, res) =>
  ok(res, { status: "UP", systemId, checkedAt: new Date().toISOString() }),
);
app.get("/api/demo/profile", requireAuth, (req, res) =>
  ok(res, {
    loginId: req.session.user!.loginId,
    displayName: req.session.user!.displayName,
    role: req.session.user!.role,
  }),
);
app.post("/api/demo/echo", requireAuth, (req, res) => {
  const message = req.body?.message;
  if (typeof message !== "string" || message.trim().length === 0)
    return fail(res, 400, "MESSAGE_REQUIRED", "message 값이 필요합니다.");
  return res.status(201).json({
    success: true,
    code: "SUCCESS",
    message: "요청을 처리했습니다.",
    data: {
      requestId: crypto.randomUUID(),
      message,
      loginId: req.session.user!.loginId,
      receivedAt: new Date().toISOString(),
    },
  });
});

app.post("/api/auth/login", async (req, res) => {
  if (await maybeFault(res)) return;
  const { loginId, password } = req.body ?? {};
  const user = users.find((item) => item.loginId === loginId);
  if (
    config.loginMode === "failure" ||
    !user?.active ||
    (user.role !== "USER" && user.role !== "ADMIN") ||
    passwords.get(loginId) !== password
  ) {
    try {
      await destroySession(req);
    } catch {
      return fail(
        res,
        500,
        "SESSION_INVALIDATION_FAILED",
        "세션을 종료하지 못했습니다.",
      );
    }
    return fail(
      res,
      401,
      "AUTHENTICATION_FAILED",
      "로그인 정보가 올바르지 않습니다.",
    );
  }
  try {
    await regenerateSession(req);
    req.session.user = user;
    await saveSession(req);
  } catch {
    try {
      await destroySession(req);
    } catch {
      // The response remains an authentication failure even if cleanup also fails.
    }
    return fail(
      res,
      500,
      "SESSION_CREATION_FAILED",
      "로그인 세션을 만들지 못했습니다.",
    );
  }
  return ok(res, user, "로그인했습니다.");
});
app.post("/api/auth/f-one/login", async (req, res) => {
  const suppliedKey = req.get("X-FONE-Integration-Key") ?? "";
  const expected = Buffer.from(fOneIntegrationKey);
  const supplied = Buffer.from(suppliedKey);
  const authorized =
    expected.length >= 32 &&
    supplied.length === expected.length &&
    crypto.timingSafeEqual(supplied, expected);
  const localNetwork = isLocalNetworkAddress(normalizedRemoteAddress(req) ?? "");
  if (!authorized || (!req.secure && !(allowInsecureFOneLoginForDev && localNetwork)))
    return fail(res, 401, "F_ONE_INTEGRATION_DENIED", "F-ONE 연동 요청이 거부되었습니다.");

  const { employeeNo, menuCode } = req.body ?? {};
  if (
    typeof employeeNo !== "string" ||
    employeeNo.length === 0 ||
    employeeNo.length > 100 ||
    typeof menuCode !== "string" ||
    !menus.some((menu) => menu.menuCode === menuCode && menu.useYn === "Y")
  )
    return fail(res, 400, "INVALID_HANDOFF_REQUEST", "연동 요청값이 올바르지 않습니다.");

  const user = findActiveUser(employeeNo);
  if (!user || config.loginMode === "failure")
    return fail(res, 403, "DUMMY_ACCOUNT_NOT_ALLOWED", "활성 사용자를 찾을 수 없습니다.");

  const now = Date.now();
  for (const [hash, handoff] of handoffs) {
    if (handoff.expiresAt <= now) handoffs.delete(hash);
  }
  const handoffCode = crypto.randomBytes(32).toString("base64url");
  const codeHash = crypto.createHash("sha256").update(handoffCode).digest("hex");
  handoffs.set(codeHash, {
    user,
    menuCode,
    expiresAt: now + 60_000,
  });
  return ok(
    res,
    { handoffCode, consumePath: "/sso/consume" },
    "세션 연결을 준비했습니다.",
  );
});
app.post("/api/auth/f-one/consume", async (req, res) => {
  const { handoffCode } = req.body ?? {};
  if (
    typeof handoffCode !== "string" ||
    !/^[A-Za-z0-9_-]{43}$/.test(handoffCode)
  )
    return fail(res, 400, "INVALID_HANDOFF_CODE", "세션 연결 코드가 올바르지 않습니다.");
  const codeHash = crypto.createHash("sha256").update(handoffCode).digest("hex");
  const handoff = handoffs.get(codeHash);
  handoffs.delete(codeHash);
  if (
    !handoff ||
    handoff.expiresAt <= Date.now() ||
    !findActiveUser(handoff.user.loginId)
  )
    return fail(res, 401, "HANDOFF_CODE_INVALID", "세션 연결 코드가 만료되었거나 올바르지 않습니다.");
  try {
    await regenerateSession(req);
    req.session.user = { ...handoff.user, menuCode: handoff.menuCode };
    await saveSession(req);
    return ok(res, req.session.user, "외부 시스템에 로그인했습니다.");
  } catch {
    try {
      await destroySession(req);
    } catch {
      // Do not retain an earlier identity if session creation fails.
    }
    return fail(res, 500, "SESSION_CREATION_FAILED", "로그인 세션을 만들지 못했습니다.");
  }
});
app.post("/api/auth/logout", (req, res) =>
  req.session.destroy((error) =>
    error
      ? fail(
          res,
          500,
          "SESSION_INVALIDATION_FAILED",
          "세션을 종료하지 못했습니다.",
        )
      : ok(res, null, "로그아웃했습니다."),
  ),
);
app.get("/api/auth/me", requireAuth, (req, res) => ok(res, req.session.user));
app.post("/api/auth/expire", requireAdmin, (req, res) => {
  req.session.destroy(() => ok(res, null, "테스트 세션을 만료했습니다."));
});

app.post("/api/sso/consume", (_req, res) => {
  return fail(
    res,
    410,
    "TICKET_LOGIN_REMOVED",
    "기존 티켓 로그인은 더 이상 지원하지 않습니다.",
  );
});

app.get("/api/users", requireAdmin, async (req, res) => {
  if (await maybeFault(res)) return;
  return ok(
    res,
    users.map(({ id, loginId, displayName, role, active }) => ({
      id,
      loginId,
      displayName,
      role,
      active,
    })),
  );
});
app.get("/api/users/:id", requireAdmin, (req, res) => {
  const user = users.find((item) => item.id === req.params.id);
  return user
    ? ok(res, user)
    : fail(res, 404, "NOT_FOUND", "사용자를 찾을 수 없습니다.");
});
app.patch("/api/admin/users/:loginId", requireAdmin, (req, res) => {
  const user = users.find((item) => item.loginId === req.params.loginId);
  if (!user) return fail(res, 404, "NOT_FOUND", "사용자를 찾을 수 없습니다.");
  const { role, active } = req.body ?? {};
  if (
    (role !== undefined && role !== "USER" && role !== "ADMIN") ||
    (active !== undefined && typeof active !== "boolean")
  )
    return fail(
      res,
      400,
      "INVALID_USER_UPDATE",
      "역할 또는 활성 상태가 올바르지 않습니다.",
    );
  if (role !== undefined) user.role = role;
  if (active !== undefined) user.active = active;
  return ok(
    res,
    {
      id: user.id,
      loginId: user.loginId,
      displayName: user.displayName,
      role: user.role,
      active: user.active,
    },
    "사용자 계정을 수정했습니다.",
  );
});
app.get("/api/work-items", requireAuth, (_req, res) => ok(res, workItems));
app.post("/api/work-items", requireAuth, (req, res) => {
  const item = {
    id: crypto.randomUUID(),
    title: String(req.body?.title ?? "새 업무"),
    status: "대기",
    owner: req.session.user!.loginId,
  };
  workItems.push(item);
  return res.status(201).json({
    success: true,
    code: "SUCCESS",
    message: "업무를 등록했습니다.",
    data: item,
  });
});
app.patch("/api/work-items/:id", requireAuth, (req, res) => {
  const item = workItems.find((value) => value.id === req.params.id);
  if (!item) return fail(res, 404, "NOT_FOUND", "업무를 찾을 수 없습니다.");
  item.title = String(req.body?.title ?? item.title);
  item.status = String(req.body?.status ?? item.status);
  return ok(res, item);
});

const upload = multer({
  dest: uploadDir,
  limits: { fileSize: 5 * 1024 * 1024 },
});
app.get("/api/files", requireAuth, (_req, res) =>
  ok(
    res,
    files.map(({ id, name, size, uploadedAt }) => ({
      id,
      name,
      size,
      uploadedAt,
    })),
  ),
);
app.post("/api/files", requireAuth, upload.single("file"), (req, res) => {
  if (!config.uploadEnabled)
    return fail(
      res,
      503,
      "UPLOAD_DISABLED",
      "파일 업로드가 비활성화되어 있습니다.",
    );
  if (!req.file)
    return fail(res, 400, "FILE_REQUIRED", "파일을 선택해 주세요.");
  const file = {
    id: crypto.randomUUID(),
    name: req.file.originalname,
    size: req.file.size,
    path: req.file.path,
    uploadedAt: new Date().toISOString(),
  };
  files.push(file);
  return res.status(201).json({
    success: true,
    code: "SUCCESS",
    message: "파일을 업로드했습니다.",
    data: {
      id: file.id,
      name: file.name,
      size: file.size,
      uploadedAt: file.uploadedAt,
    },
  });
});
app.get("/api/files/:id/download", requireAuth, (req, res) => {
  const file = files.find((value) => value.id === req.params.id);
  return file
    ? res.download(file.path, file.name)
    : fail(res, 404, "NOT_FOUND", "파일을 찾을 수 없습니다.");
});
app.delete("/api/files/:id", requireAdmin, (req, res) => {
  const index = files.findIndex((value) => value.id === req.params.id);
  if (index < 0) return fail(res, 404, "NOT_FOUND", "파일을 찾을 수 없습니다.");
  const [file] = files.splice(index, 1);
  fs.rmSync(file.path, { force: true });
  return ok(res, null, "파일을 삭제했습니다.");
});

app.get("/api/test-config", requireAdmin, (_req, res) => ok(res, config));
app.patch("/api/test-config", requireAdmin, (req, res) => {
  config = { ...config, ...req.body };
  return ok(res, config, "테스트 설정을 변경했습니다.");
});
app.get("/api/integration-logs", requireAdmin, (_req, res) =>
  ok(res, logs.slice(0, 100)),
);
app.get("/api/info", (_req, res) =>
  ok(res, {
    systemId,
    fOneBackendUrl,
    frameAncestors,
    menuCount: menus.length,
  }),
);
app.patch("/api/admin/menus", requireAdmin, (req, res) => {
  if (!Array.isArray(req.body?.menus))
    return fail(res, 400, "INVALID_MENU", "menus 배열이 필요합니다.");
  menus = req.body.menus;
  return ok(res, menus, "메뉴를 변경했습니다.");
});

app.use((error: unknown, _req: Request, res: Response, _next: NextFunction) => {
  const message = error instanceof Error ? error.message : "서버 오류";
  return fail(res, 500, "INTERNAL_ERROR", message);
});

if (process.env.NODE_ENV !== "test")
  app.listen(port, host, () =>
    console.log(`Dummy backend listening on http://${host}:${port}`),
  );
export { app };
