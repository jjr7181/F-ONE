import { useEffect, useRef, useState, type FormEvent } from "react";
import {
  Navigate,
  Outlet,
  Route,
  Routes,
  useLocation,
  useNavigate,
} from "react-router-dom";
import { api, dataOf } from "./api";

type User = {
  id: string;
  loginId: string;
  displayName: string;
  role: "ADMIN" | "USER";
  active?: boolean;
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
// F-ONE 메뉴 API(/api/portal/menus)의 menuCode/menuUrl과 동일하게 유지한다.
const menuItems = [
  { code: "HOME", label: "시스템 홈", path: "/embed/home" },
  { code: "USERS", label: "사용자 관리", path: "/embed/users" },
  { code: "WORK", label: "업무 관리", path: "/embed/work" },
  { code: "WORK_LIST", label: "업무 목록", path: "/embed/work/list", hidden: true },
  { code: "FILES", label: "파일 관리", path: "/embed/files" },
  { code: "API_TEST", label: "연동 테스트", path: "/embed/api-test" },
];
const embedPathOf = (menuCode?: string) =>
  menuItems.find((item) => item.code === menuCode)?.path;

function ErrorBox({ message }: { message: string }) {
  return <div className="error">{message}</div>;
}
function AccessDenied() {
  return (
    <div className="iframe-page">
      <p className="eyebrow">ACCESS CONTROL</p>
      <h1 className="title">접근 권한이 없습니다</h1>
      <p className="lead">관리자 계정으로 로그인해 주세요.</p>
    </div>
  );
}
function SsoError({ message }: { message: string }) {
  return (
    <div className="login">
      <div className="login-card">
        <p className="eyebrow">DUMMY EXTERNAL SYSTEM</p>
        <h1>외부 시스템 인증 실패</h1>
        <p>{message}</p>
        <a className="btn" href="/">
          로그인 화면으로
        </a>
      </div>
    </div>
  );
}
function Login({ onLogin }: { onLogin: (user: User) => void }) {
  const [loginId, setLoginId] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const submit = async (event: FormEvent) => {
    event.preventDefault();
    setError("");
    try {
      const result = await api.post("/api/auth/login", { loginId, password });
      onLogin(dataOf<User>(result));
    } catch (e: any) {
      setError(e.response?.data?.message ?? "로그인에 실패했습니다.");
    }
  };
  return (
    <div className="login">
      <form className="login-card" onSubmit={submit}>
        <p className="eyebrow">DUMMY EXTERNAL SYSTEM</p>
        <h1>업무 시스템 로그인</h1>
        <p>F-ONE 연동 테스트용 독립 시스템</p>
        <div className="field">
          <label className="label" htmlFor="login-id">
            로그인 ID
          </label>
          <input
            id="login-id"
            className="input"
            value={loginId}
            onChange={(e) => setLoginId(e.target.value)}
            autoComplete="username"
            required
          />
        </div>
        <div className="field">
          <label className="label" htmlFor="login-password">
            비밀번호
          </label>
          <input
            id="login-password"
            className="input"
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            autoComplete="current-password"
            required
          />
        </div>
        {error && <ErrorBox message={error} />}
        <button className="btn" type="submit">
          로그인
        </button>
        <div className="notice">개발 계정: dummyadmin / Dummy@1234!</div>
      </form>
    </div>
  );
}

function Dashboard({ user }: { user: User }) {
  return (
    <>
      <p className="eyebrow">OPERATIONS / DASHBOARD</p>
      <h1 className="title">더미 업무 시스템</h1>
      <p className="lead">
        F-ONE 메뉴 동기화와 서버 간 SSO handoff를 확인하는 외부 업무
        공간입니다.
      </p>
      <div className="grid">
        <div className="card">
          <p className="eyebrow">SESSION</p>
          <div className="metric">ACTIVE</div>
          <p>{user.displayName}님으로 인증됨</p>
        </div>
        <div className="card">
          <p className="eyebrow">SYSTEM ID</p>
          <div className="metric">DUMMY</div>
          <p>DUMMY_EXTERNAL</p>
        </div>
        <div className="card">
          <p className="eyebrow">TEST MODE</p>
          <div className="metric">READY</div>
          <p>장애 제어판에서 응답을 조절할 수 있습니다.</p>
        </div>
        <div className="card wide">
          <h3>연동 테스트 순서</h3>
          <p className="lead">
            F-ONE에서 시스템 연동 승인을 완료하고, 외부 메뉴 API를 내부망 및
            허용 출발지 IP로 제한한 뒤 메뉴 동기화를 실행하세요.
          </p>
          <div className="actions">
            <button
              className="btn secondary"
              onClick={() => window.open("/embed/api-test", "_blank")}
            >
              API 테스트 열기
            </button>
            <button
              className="btn secondary"
              onClick={() => window.open("/embed/work/list", "_blank")}
            >
              업무 화면 새 창
            </button>
          </div>
        </div>
      </div>
    </>
  );
}
function UsersPage() {
  const [users, setUsers] = useState<User[]>([]);
  const [error, setError] = useState("");
  const [savingLoginId, setSavingLoginId] = useState<string | null>(null);
  const load = () =>
    api
      .get("/api/users")
      .then((result) => setUsers(dataOf<User[]>(result)))
      .catch(() => setError("사용자 목록을 불러오지 못했습니다."));
  useEffect(() => {
    load();
  }, []);
  const updateUser = async (
    user: User,
    changes: { role?: User["role"]; active?: boolean },
  ) => {
    setSavingLoginId(user.loginId);
    setError("");
    try {
      await api.patch(
        `/api/admin/users/${encodeURIComponent(user.loginId)}`,
        changes,
      );
      await load();
    } catch (requestError: any) {
      setError(
        requestError.response?.data?.message ??
          "사용자 정보를 수정하지 못했습니다.",
      );
    } finally {
      setSavingLoginId(null);
    }
  };
  return (
    <>
      <p className="eyebrow">DIRECTORY</p>
      <h1 className="title">사용자 조회</h1>
      <div className="card">
        <table className="table">
          <thead>
            <tr>
              <th>로그인 ID</th>
              <th>표시명</th>
              <th>역할</th>
              <th>상태</th>
            </tr>
          </thead>
          <tbody>
            {users.map((user) => (
              <tr key={user.id}>
                <td>{user.loginId}</td>
                <td>{user.displayName}</td>
                <td>
                  <select
                    aria-label={`${user.loginId} 역할`}
                    value={user.role}
                    disabled={savingLoginId === user.loginId}
                    onChange={(event) =>
                      updateUser(user, {
                        role: event.target.value as User["role"],
                      })
                    }
                  >
                    <option value="USER">USER</option>
                    <option value="ADMIN">ADMIN</option>
                  </select>
                </td>
                <td>
                  <label>
                    <input
                      aria-label={`${user.loginId} 활성 상태`}
                      type="checkbox"
                      checked={user.active ?? true}
                      disabled={savingLoginId === user.loginId}
                      onChange={(event) =>
                        updateUser(user, { active: event.target.checked })
                      }
                    />
                    {user.active === false ? "비활성" : "활성"}
                  </label>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {error && <ErrorBox message={error} />}
    </>
  );
}
function WorkPage() {
  const [items, setItems] = useState<
    { id: string; title: string; status: string; owner: string }[]
  >([]);
  const [title, setTitle] = useState("");
  const load = () =>
    api
      .get("/api/work-items")
      .then((result) => setItems(dataOf<typeof items>(result)));
  useEffect(() => {
    load();
  }, []);
  const add = async () => {
    if (!title.trim()) return;
    await api.post("/api/work-items", { title });
    setTitle("");
    load();
  };
  return (
    <>
      <p className="eyebrow">WORK MANAGEMENT</p>
      <h1 className="title">업무 목록</h1>
      <div className="card">
        <div className="actions">
          <input
            className="input"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder="테스트 업무명"
          />
          <button className="btn" onClick={add}>
            업무 등록
          </button>
        </div>
        <table className="table">
          <thead>
            <tr>
              <th>업무명</th>
              <th>상태</th>
              <th>담당</th>
            </tr>
          </thead>
          <tbody>
            {items.map((item) => (
              <tr key={item.id}>
                <td>{item.title}</td>
                <td>{item.status}</td>
                <td>{item.owner}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </>
  );
}
function FilesPage() {
  const [files, setFiles] = useState<
    { id: string; name: string; size: number }[]
  >([]);
  const load = () =>
    api
      .get("/api/files")
      .then((result) => setFiles(dataOf<typeof files>(result)));
  useEffect(() => {
    load();
  }, []);
  const upload = async (event: React.ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    if (!file) return;
    const body = new FormData();
    body.append("file", file);
    await api.post("/api/files", body);
    load();
  };
  return (
    <>
      <p className="eyebrow">FILE OPERATIONS</p>
      <h1 className="title">파일 관리</h1>
      <div className="card">
        <label className="btn secondary">
          파일 업로드
          <input hidden type="file" onChange={upload} />
        </label>
        <table className="table">
          <thead>
            <tr>
              <th>파일명</th>
              <th>크기</th>
              <th>동작</th>
            </tr>
          </thead>
          <tbody>
            {files.map((file) => (
              <tr key={file.id}>
                <td>{file.name}</td>
                <td>{file.size} bytes</td>
                <td>
                  <a
                    className="btn secondary"
                    href={`${import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8090"}/api/files/${file.id}/download`}
                  >
                    다운로드
                  </a>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </>
  );
}
function ApiTestPage({ user }: { user: User }) {
  const [result, setResult] = useState("아직 요청하지 않았습니다.");
  const call = async (url: string) => {
    const started = Date.now();
    try {
      const response = await api.get(url);
      setResult(
        `${response.status} (${Date.now() - started}ms)\n${JSON.stringify(response.data, null, 2)}`,
      );
    } catch (e: any) {
      setResult(
        `${e.response?.status ?? "NETWORK"} (${Date.now() - started}ms)\n${JSON.stringify(e.response?.data ?? { message: e.message }, null, 2)}`,
      );
    }
  };
  return (
    <>
      <p className="eyebrow">INTEGRATION CONTROL</p>
      <h1 className="title">연동 테스트 제어판</h1>
      <p className="lead">
        현재 사용자: {user.loginId}. 민감정보는 표시하지 않습니다.
      </p>
      <div className="grid">
        <div className="card">
          <h3>API 응답</h3>
          <div className="actions">
            <button className="btn" onClick={() => call("/health")}>
              Health 200
            </button>
            <button
              className="btn secondary"
              onClick={() => call("/api/test-error")}
            >
              오류 요청
            </button>
          </div>
          <pre className="mono">{result}</pre>
        </div>
        {user.role === "ADMIN" && <AdminControls />}
      </div>
    </>
  );
}
function EmbeddedApiTestPage({ user }: { user: User }) {
  const [message, setMessage] = useState("F-ONE iframe API test");
  const [result, setResult] = useState("요청 결과가 여기에 표시됩니다.");
  const call = async (method: "get" | "post", path: string, body?: object) => {
    const started = Date.now();
    try {
      const response = await api[method](path, ...(body ? [body] : []));
      setResult(
        `${response.status} ${method.toUpperCase()} ${path} (${Date.now() - started}ms)\n${JSON.stringify(response.data, null, 2)}`,
      );
    } catch (error: any) {
      setResult(
        `${error.response?.status ?? "NETWORK"} ${method.toUpperCase()} ${path} (${Date.now() - started}ms)\n${JSON.stringify(error.response?.data ?? { message: error.message }, null, 2)}`,
      );
    }
  };
  return (
    <div className="iframe-page">
      <p className="eyebrow">INTEGRATION / API CHECK</p>
      <h1 className="title">외부 API 연동 테스트</h1>
      <p className="lead">현재 세션: {user.loginId}</p>
      <div className="grid">
        <div className="card">
          <h3>호출할 API</h3>
          <div className="actions">
            <button
              className="btn secondary"
              onClick={() => call("get", "/api/demo/status")}
            >
              GET 상태 확인
            </button>
            <button
              className="btn secondary"
              onClick={() => call("get", "/api/demo/profile")}
            >
              GET 세션 사용자
            </button>
          </div>
          <div className="field">
            <label className="label" htmlFor="api-test-message">
              전송할 메시지
            </label>
            <input
              id="api-test-message"
              className="input"
              value={message}
              onChange={(event) => setMessage(event.target.value)}
            />
          </div>
          <button
            className="btn"
            onClick={() => call("post", "/api/demo/echo", { message })}
          >
            POST 메시지 전송
          </button>
        </div>
        <div className="card">
          <h3>응답</h3>
          <pre className="mono">{result}</pre>
        </div>
      </div>
    </div>
  );
}
function AdminControls() {
  const [config, setConfig] = useState<any>(null);
  const load = () =>
    api.get("/api/test-config").then((result) => setConfig(dataOf(result)));
  useEffect(() => {
    load();
  }, []);
  const patch = async (value: object) => {
    await api.patch("/api/test-config", value);
    load();
  };
  return (
    <div className="card">
      <h3>서버 동작 제어</h3>
      <p className="lead">다음 요청에 적용되는 테스트 설정입니다.</p>
      {config && <pre className="mono">{JSON.stringify(config, null, 2)}</pre>}
      <div className="actions">
        <button
          className="btn secondary"
          onClick={() => patch({ forcedStatus: 500 })}
        >
          다음 요청 500
        </button>
        <button
          className="btn secondary"
          onClick={() => patch({ forcedStatus: 403 })}
        >
          다음 요청 403
        </button>
        <button
          className="btn secondary"
          onClick={() => patch({ delayMs: 2000 })}
        >
          2초 지연
        </button>
        <button
          className="btn danger"
          onClick={() =>
            patch({
              iframeMode: config?.iframeMode === "deny" ? "allow" : "deny",
            })
          }
        >
          iframe 허용 전환
        </button>
      </div>
    </div>
  );
}

function AdminOnly({ user, children }: { user: User; children: JSX.Element }) {
  return user.role === "ADMIN" ? children : <AccessDenied />;
}

type SessionProps = { user: User; setUser: (user: User | null) => void };

function businessRoutes(user: User, embedded: boolean) {
  return (
    <>
      <Route index element={<Dashboard user={user} />} />
      <Route path="work" element={<WorkPage />} />
      <Route path="files" element={<FilesPage />} />
      <Route
        path="users"
        element={
          <AdminOnly user={user}>
            <UsersPage />
          </AdminOnly>
        }
      />
      {embedded ? (
        <Route path="api-test" element={<EmbeddedApiTestPage user={user} />} />
      ) : (
        <Route
          path="api-test"
          element={
            <AdminOnly user={user}>
              <ApiTestPage user={user} />
            </AdminOnly>
          }
        />
      )}
    </>
  );
}

function FullLayout({ user, setUser }: SessionProps) {
  const location = useLocation();
  const navigate = useNavigate();
  const path = location.pathname;
  const logout = async () => {
    await api.post("/api/auth/logout");
    setUser(null);
  };
  return (
    <div className="app">
      <header className="topbar">
        <div className="brand">
          <div className="brand-mark">D</div>
          <strong>F-ONE Dummy External</strong>
        </div>
        <div className="status">
          <i /> DEV INTEGRATION SERVER
        </div>
      </header>
      <div className="shell">
        <aside className="sidebar">
          <div>
            <p className="nav-label">Workspace</p>
            <nav className="nav">
              {menuItems
                .filter(
                  (item) =>
                    !item.hidden && (item.code !== "USERS" || user.role === "ADMIN"),
                )
                .map((item) => (
                  <button
                    key={item.code}
                    className={
                      path.includes(item.code.toLowerCase().replace("_", "-"))
                        ? "active"
                        : ""
                    }
                    onClick={() =>
                      navigate(
                        item.code === "HOME"
                          ? "/"
                          : `/${item.code.toLowerCase().replace("_", "-")}`,
                      )
                    }
                  >
                    {item.label}
                  </button>
                ))}
            </nav>
          </div>
          {user.role === "ADMIN" && (
            <div>
              <p className="nav-label">Admin</p>
              <nav className="nav">
                <button onClick={() => navigate("/api-test")}>
                  테스트 제어판
                </button>
              </nav>
            </div>
          )}
          <div className="user-card">
            <div>
              <b>{user.displayName}</b>
              <small>{user.loginId}</small>
            </div>
            <button className="logout" onClick={logout}>
              로그아웃
            </button>
          </div>
        </aside>
        <main className="content">
          <Outlet />
        </main>
      </div>
    </div>
  );
}

function EmbedLayout() {
  return (
    <div className="embed-root">
      <Outlet />
    </div>
  );
}

function Shell({ user, setUser }: SessionProps) {
  return (
    <Routes>
      <Route element={<FullLayout user={user} setUser={setUser} />}>
        {businessRoutes(user, false)}
        <Route path="*" element={<Dashboard user={user} />} />
      </Route>
      <Route path="/embed" element={<EmbedLayout />}>
        {businessRoutes(user, true)}
        <Route path="home" element={<Dashboard user={user} />} />
        <Route path="work/list" element={<WorkPage />} />
        <Route path="*" element={<Navigate to="/embed" replace />} />
      </Route>
    </Routes>
  );
}

export function App() {
  const [user, setUser] = useState<User | null>(null);
  const [ssoError, setSsoError] = useState<string | null>(null);
  const [ready, setReady] = useState(false);
  const location = useLocation();
  const navigate = useNavigate();
  const initializedRef = useRef(false);
  useEffect(() => {
    if (initializedRef.current) return;
    initializedRef.current = true;
    const handoffCode = new URLSearchParams(
      location.hash.replace(/^#/, ""),
    ).get("code");
    const isSsoEntry = location.pathname === "/sso/consume";
    const run = async () => {
      try {
        if (handoffCode) {
          window.history.replaceState(
            {},
            "",
            location.pathname + location.search,
          );
          const result = await api.post("/api/auth/f-one/consume", {
            handoffCode,
          });
          const nextUser = dataOf<User>(result);
          const nextPath = embedPathOf(nextUser.menuCode);
          if (!nextPath) {
            setSsoError("허용되지 않은 업무 메뉴입니다.");
            return;
          }
          setUser(nextUser);
          navigate(nextPath, { replace: true });
        } else if (isSsoEntry) {
          setSsoError("세션 연결 코드가 없습니다.");
        } else {
          const result = await api.get("/api/auth/me");
          setUser(dataOf<User>(result));
        }
      } catch {
        if (handoffCode || isSsoEntry) {
          setSsoError("외부 시스템 세션 연결에 실패했습니다.");
        } else {
          setUser(null);
        }
      } finally {
        setReady(true);
      }
    };
    run();
  }, []);
  if (!ready)
    return (
      <div className="login">
        <div className="card">외부 시스템 세션 확인 중...</div>
      </div>
    );
  if (ssoError) return <SsoError message={ssoError} />;
  return user ? (
    <Shell user={user} setUser={setUser} />
  ) : (
    <Login onLogin={setUser} />
  );
}
