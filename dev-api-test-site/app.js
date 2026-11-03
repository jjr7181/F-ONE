const state = {
  spec: null,
  operations: [],
  selectedTag: "전체",
  csrfToken: "",
};

const elements = {
  apiStatus: document.querySelector("#api-status"),
  baseUrl: document.querySelector("#base-url"),
  connect: document.querySelector("#connect-api"),
  reload: document.querySelector("#reload-spec"),
  search: document.querySelector("#api-search"),
  showAll: document.querySelector("#show-all"),
  tagNav: document.querySelector("#tag-nav"),
  apiList: document.querySelector("#api-list"),
  emptyState: document.querySelector("#empty-state"),
  specSummary: document.querySelector("#spec-summary"),
  loginId: document.querySelector("#login-name"),
  loginPassword: document.querySelector("#login-password"),
  login: document.querySelector("#login"),
  logout: document.querySelector("#logout"),
  checkMe: document.querySelector("#check-me"),
  sessionState: document.querySelector("#session-state"),
};

const supportedMethods = new Set(["get", "post", "put", "patch", "delete"]);
const stateChangingMethods = new Set(["POST", "PUT", "PATCH", "DELETE"]);

function apiBase() {
  const configured = new URL(elements.baseUrl.value.trim(), location.origin);
  if (configured.origin !== location.origin || configured.pathname.replace(/\/+$/, "") !== "/__backend") {
    throw new Error("API 프록시 주소는 현재 테스트 사이트의 /__backend 경로여야 합니다.");
  }
  return `${configured.origin}/__backend`;
}

function setStatus(message, kind) {
  elements.apiStatus.textContent = message;
  elements.apiStatus.className = `status-pill status-${kind}`;
}

function addField(parent, labelText, options = {}) {
  const wrapper = document.createElement("label");
  wrapper.className = `field${options.full ? " full" : ""}`;
  const label = document.createElement("span");
  label.className = "field-label";
  label.textContent = labelText;
  const input = document.createElement(options.multiline ? "textarea" : "input");
  if (!options.multiline) input.type = options.type || "text";
  if (options.multiline) input.className = options.className || "";
  if (options.placeholder) input.placeholder = options.placeholder;
  if (options.value !== undefined) input.value = options.value;
  if (options.required) input.required = true;
  if (options.autocomplete) input.autocomplete = options.autocomplete;
  if (options.spellcheck === false) input.spellcheck = false;
  if (options.name) input.dataset.name = options.name;
  wrapper.append(label, input);
  parent.append(wrapper);
  return input;
}

function addButton(parent, text, className, handler) {
  const button = document.createElement("button");
  button.type = "button";
  button.className = className;
  button.textContent = text;
  button.addEventListener("click", handler);
  parent.append(button);
  return button;
}

function resolveSchema(schema, depth = 0) {
  if (!schema || depth > 12) return {};
  if (schema.$ref) {
    const name = schema.$ref.split("/").pop();
    return resolveSchema(state.spec.components?.schemas?.[name] || {}, depth + 1);
  }
  if (schema.allOf) {
    return schema.allOf.reduce(
      (combined, item) => ({ ...combined, ...resolveSchema(item, depth + 1) }),
      { ...schema },
    );
  }
  return schema;
}

function sampleValue(inputSchema, propertyName = "", depth = 0) {
  const schema = resolveSchema(inputSchema, depth);
  if (depth > 8) return null;
  if (/password|secret|ticket|token|credential/i.test(propertyName)) return "";
  if (schema.example !== undefined) return schema.example;
  if (schema.default !== undefined) return schema.default;
  if (schema.enum?.length) return schema.enum[0];
  if (schema.type === "array") return [];
  if (schema.type === "object" || schema.properties) {
    const required = new Set(schema.required || []);
    const result = {};
    for (const [name, property] of Object.entries(schema.properties || {})) {
      if (required.has(name)) result[name] = sampleValue(property, name, depth + 1);
    }
    return result;
  }
  if (schema.type === "integer" || schema.type === "number") {
    return schema.minimum ?? 1;
  }
  if (schema.type === "boolean") return false;
  if (schema.format === "uuid") return "00000000-0000-0000-0000-000000000001";
  return "";
}

function bodySchema(operation) {
  const content = operation.requestBody?.content || {};
  const jsonContent = content["application/json"] || Object.values(content)[0];
  return jsonContent?.schema;
}

function operationAuth(operation) {
  const path = operation.path;
  if (path === "/api/v1/auth/csrf" || path === "/api/v1/auth/login") return "공개";
  if (path === "/api/v1/sso/tickets/exchange") return "HMAC";
  if (
    path.includes("/admin/") ||
    path.startsWith("/api/v1/users") ||
    path.startsWith("/api/v1/systems") ||
    path.startsWith("/api/v1/menus")
  ) return "ADMIN";
  return "세션";
}

function operationText(operation) {
  return [
    operation.path,
    operation.summary || "",
    operation.description || "",
    ...(operation.tags || []),
  ].join(" ").toLocaleLowerCase("ko");
}

async function loadSpec() {
  setStatus("명세 연결 중", "pending");
  const url = `${apiBase()}/v3/api-docs`;
  try {
    const response = await fetch(url, { credentials: "include" });
    if (!response.ok) throw new Error(`OpenAPI 명세 요청 실패 (HTTP ${response.status})`);
    const spec = await response.json();
    const operations = [];
    for (const [path, pathItem] of Object.entries(spec.paths || {})) {
      for (const [method, operation] of Object.entries(pathItem)) {
        if (!supportedMethods.has(method.toLowerCase())) continue;
        operations.push({
          path,
          method: method.toUpperCase(),
          operation,
          tag: operation.tags?.[0] || "기타",
        });
      }
    }
    state.spec = spec;
    state.operations = operations.sort((a, b) =>
      a.tag.localeCompare(b.tag, "ko") ||
      a.path.localeCompare(b.path) ||
      a.method.localeCompare(b.method),
    );
    state.selectedTag = "전체";
    elements.specSummary.textContent =
      `${spec.info?.title || "API"} · ${spec.info?.version || ""} · ${operations.length}개 작업`;
    setStatus("API 연결됨", "ok");
    renderNavigation();
    renderOperations();
  } catch (error) {
    state.spec = null;
    state.operations = [];
    elements.specSummary.textContent = error.message;
    setStatus("연결 실패", "error");
    renderNavigation();
    renderOperations();
  }
}

function renderNavigation() {
  elements.tagNav.replaceChildren();
  const counts = new Map();
  for (const operation of state.operations) {
    counts.set(operation.tag, (counts.get(operation.tag) || 0) + 1);
  }
  const tags = ["전체", ...[...counts.keys()].sort((a, b) => a.localeCompare(b, "ko"))];
  for (const tag of tags) {
    const button = document.createElement("button");
    button.type = "button";
    button.className = `tag-link${state.selectedTag === tag ? " active" : ""}`;
    const label = document.createElement("span");
    label.textContent = tag;
    const count = document.createElement("span");
    count.className = "tag-count";
    count.textContent = tag === "전체" ? String(state.operations.length) : String(counts.get(tag));
    button.append(label, count);
    button.addEventListener("click", () => {
      state.selectedTag = tag;
      renderNavigation();
      renderOperations();
    });
    elements.tagNav.append(button);
  }
}

function methodClass(method) {
  return `method-${method.toLowerCase()}`;
}

function createOperationCard(item) {
  const card = document.createElement("article");
  card.className = "api-card";
  card.dataset.operation = `${item.method} ${item.path}`;

  const summaryButton = document.createElement("button");
  summaryButton.type = "button";
  summaryButton.className = "api-summary";
  const method = document.createElement("span");
  method.className = `method ${methodClass(item.method)}`;
  method.textContent = item.method;

  const routeWrap = document.createElement("span");
  const route = document.createElement("span");
  route.className = "route";
  route.textContent = item.path;
  routeWrap.append(route);
  const description = document.createElement("span");
  description.className = "route-description";
  description.textContent = item.operation.summary || item.operation.operationId || "";
  routeWrap.append(description);

  const meta = document.createElement("span");
  meta.className = "summary-meta";
  const badge = document.createElement("span");
  const auth = operationAuth(item);
  badge.className = `auth-badge${auth === "ADMIN" ? " admin" : ""}`;
  badge.textContent = auth;
  meta.append(badge);
  const chevron = document.createElement("span");
  chevron.className = "chevron";
  chevron.textContent = "⌄";
  summaryButton.append(method, routeWrap, meta, chevron);

  const details = document.createElement("div");
  details.className = "api-details";
  if (item.operation.description) {
    const descriptionText = document.createElement("p");
    descriptionText.className = "operation-description";
    descriptionText.textContent = item.operation.description;
    details.append(descriptionText);
  }

  const form = document.createElement("form");
  form.addEventListener("submit", (event) => {
    event.preventDefault();
    sendOperation(item, form, details);
  });

  const formGrid = document.createElement("div");
  formGrid.className = "form-grid";
  const parameters = item.operation.parameters || [];
  const effectiveParameters = item.path === "/api/v1/auth/csrf"
    ? parameters.filter((parameter) => parameter.in !== "query")
    : parameters;
  for (const parameter of effectiveParameters) {
    const schema = resolveSchema(parameter.schema);
    const input = addField(
      formGrid,
      `${parameter.name}${parameter.required ? " *" : ""} · ${parameter.in}`,
      {
        name: `${parameter.in}:${parameter.name}`,
        required: parameter.required && parameter.in === "path",
        placeholder: parameter.description || parameter.name,
        type: schema.format === "password" ? "password" : "text",
        spellcheck: false,
      },
    );
    if (parameter.in === "path") input.dataset.required = "true";
  }

  const schema = bodySchema(item.operation);
  let bodyEditor;
  if (schema) {
    const editorLabel = document.createElement("label");
    editorLabel.className = "field full";
    const label = document.createElement("span");
    label.className = "field-label";
    label.textContent = "요청 본문 (JSON)";
    bodyEditor = document.createElement("textarea");
    bodyEditor.className = "body-editor";
    bodyEditor.spellcheck = false;
    bodyEditor.value = JSON.stringify(sampleValue(schema), null, 2);
    editorLabel.append(label, bodyEditor);
    formGrid.append(editorLabel);
  }
  form.append(formGrid);

  if (item.path === "/api/v1/sso/tickets/exchange") {
    const helper = document.createElement("section");
    helper.className = "sso-helper";
    const note = document.createElement("p");
    note.textContent =
      "연동 credential에 등록된 비밀키를 직접 입력하면 현재 본문의 systemId/ticket 값으로 HMAC-SHA-256 서명을 생성합니다. 비밀키는 메모리에만 유지되고 저장되지 않습니다.";
    const secretLabel = document.createElement("label");
    secretLabel.className = "field";
    const secretTitle = document.createElement("span");
    secretTitle.className = "field-label";
    secretTitle.textContent = "HMAC 공유 비밀키 (최소 32 UTF-8 바이트)";
    const secretInput = document.createElement("input");
    secretInput.type = "password";
    secretInput.autocomplete = "off";
    secretInput.dataset.hmacSecret = "true";
    secretLabel.append(secretTitle, secretInput);
    addButton(helper, "서명 헤더 생성", "button button-quiet", async () => {
      await signSsoRequest(item, form, secretInput, formGrid);
    });
    helper.prepend(note, secretLabel);
    form.append(helper);
  }

  const actions = document.createElement("div");
  actions.className = "button-row";
  const sendButton = document.createElement("button");
  sendButton.type = "submit";
  sendButton.className = "button button-primary";
  sendButton.textContent = "요청 보내기";
  actions.append(sendButton);
  form.append(actions);

  const responsePanel = document.createElement("section");
  responsePanel.className = "response-panel";
  const responseHead = document.createElement("div");
  responseHead.className = "response-head";
  const responseTitle = document.createElement("span");
  responseTitle.textContent = "응답";
  const responseStatus = document.createElement("span");
  responseStatus.className = "response-status";
  const responseBody = document.createElement("pre");
  responseBody.className = "response-body";
  responseHead.append(responseTitle, responseStatus);
  responsePanel.append(responseHead, responseBody);

  details.append(form, responsePanel);
  card.append(summaryButton, details);
  summaryButton.addEventListener("click", () => card.classList.toggle("open"));
  return card;
}

function renderOperations() {
  const query = elements.search.value.trim().toLocaleLowerCase("ko");
  const visible = state.operations.filter((item) =>
    (elements.showAll.checked || state.selectedTag === "전체" || item.tag === state.selectedTag) &&
    (!query || operationText(item).includes(query)),
  );
  elements.apiList.replaceChildren(...visible.map(createOperationCard));
  elements.emptyState.hidden = visible.length > 0;
}

async function fetchCsrfToken() {
  const response = await fetch(`${apiBase()}/api/v1/auth/csrf`, {
    credentials: "include",
    headers: { Accept: "application/json" },
  });
  const result = await readResponse(response);
  if (!response.ok || result.data?.token == null) {
    throw new Error(result.message || `CSRF 토큰 발급 실패 (HTTP ${response.status})`);
  }
  state.csrfToken = result.data.token;
  return state.csrfToken;
}

async function readResponse(response) {
  const text = await response.text();
  if (!text) return null;
  try {
    return JSON.parse(text);
  } catch {
    return text;
  }
}

function responseText(value) {
  return typeof value === "string" ? value : JSON.stringify(value, null, 2);
}

function showResponse(details, status, value) {
  const panel = details.querySelector(".response-panel");
  const statusElement = panel.querySelector(".response-status");
  const bodyElement = panel.querySelector(".response-body");
  statusElement.textContent = status;
  statusElement.classList.toggle("bad", !String(status).startsWith("HTTP 2"));
  bodyElement.textContent = responseText(value);
  panel.classList.add("visible");
}

function inputValue(form, location, name) {
  return form.querySelector(`[data-name="${CSS.escape(`${location}:${name}`)}"]`)?.value.trim() || "";
}

function collectHeaders(item, form) {
  const headers = { Accept: "application/json" };
  for (const parameter of item.operation.parameters || []) {
    if (parameter.in !== "header") continue;
    const value = inputValue(form, "header", parameter.name);
    if (value) headers[parameter.name] = value;
  }
  return headers;
}

function buildUrl(item, form) {
  let path = item.path;
  for (const match of path.matchAll(/\{([^}]+)\}/g)) {
    const value = inputValue(form, "path", match[1]);
    if (!value) throw new Error(`경로 변수 '${match[1]}' 값을 입력하세요.`);
    path = path.replace(`{${match[1]}}`, encodeURIComponent(value));
  }
  const url = new URL(`${apiBase()}${path}`);
  for (const parameter of item.operation.parameters || []) {
    if (parameter.in !== "query") continue;
    if (item.path === "/api/v1/auth/csrf") continue;
    const value = inputValue(form, "query", parameter.name);
    if (value) url.searchParams.set(parameter.name, value);
  }
  return url;
}

async function sendOperation(item, form, details) {
  try {
    const url = buildUrl(item, form);
    const headers = collectHeaders(item, form);
    const isExchange = item.path === "/api/v1/sso/tickets/exchange";
    if (stateChangingMethods.has(item.method) && !isExchange) {
      headers["X-XSRF-TOKEN"] = state.csrfToken || await fetchCsrfToken();
    }

    const init = { method: item.method, headers, credentials: "include" };
    const editor = form.querySelector(".body-editor");
    if (editor) {
      const bodyValue = editor.value.trim();
      if (bodyValue) {
        JSON.parse(bodyValue);
        headers["Content-Type"] = "application/json";
        init.body = bodyValue;
      }
    }
    const response = await fetch(url, init);
    const result = await readResponse(response);
    showResponse(details, `HTTP ${response.status}`, result);
  } catch (error) {
    showResponse(details, "요청 오류", { message: error.message });
  }
}

function bytesToHex(bytes) {
  return [...bytes].map((byte) => byte.toString(16).padStart(2, "0")).join("");
}

function bytesToBase64Url(bytes) {
  let binary = "";
  for (const byte of bytes) binary += String.fromCharCode(byte);
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
}

async function sha256Hex(text) {
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(text));
  return bytesToHex(new Uint8Array(digest));
}

async function signSsoRequest(item, form, secretInput, formGrid) {
  try {
    if (!crypto.subtle) throw new Error("현재 브라우저에서 Web Crypto를 사용할 수 없습니다.");
    const secret = secretInput.value;
    if (new TextEncoder().encode(secret).length < 32) {
      throw new Error("HMAC 공유 비밀키는 UTF-8 기준 32바이트 이상이어야 합니다.");
    }
    const body = JSON.parse(form.querySelector(".body-editor")?.value || "{}");
    if (typeof body.systemId !== "string" || typeof body.ticket !== "string" || !body.systemId || !body.ticket) {
      throw new Error("본문 JSON에 systemId와 ticket 값을 입력하세요.");
    }

    const keyId = inputValue(form, "header", "X-Portal-API-Key");
    if (!keyId) throw new Error("X-Portal-API-Key 값을 먼저 입력하세요.");
    const timestamp = String(Math.floor(Date.now() / 1000));
    const nonceBytes = crypto.getRandomValues(new Uint8Array(24));
    const nonce = bytesToBase64Url(nonceBytes);
    const canonicalBody = `${body.systemId}\n${body.ticket}`;
    const canonicalHash = await sha256Hex(canonicalBody);
    const signingInput = [
      item.method,
      item.path,
      keyId,
      timestamp,
      nonce,
      canonicalHash,
    ].join("\n");
    const cryptoKey = await crypto.subtle.importKey(
      "raw",
      new TextEncoder().encode(secret),
      { name: "HMAC", hash: "SHA-256" },
      false,
      ["sign"],
    );
    const signatureBytes = await crypto.subtle.sign(
      "HMAC",
      cryptoKey,
      new TextEncoder().encode(signingInput),
    );
    const signature = bytesToHex(new Uint8Array(signatureBytes));

    const headerValues = {
      "X-Portal-Timestamp": timestamp,
      "X-Portal-Nonce": nonce,
      "X-Portal-Signature": signature,
    };
    for (const [name, value] of Object.entries(headerValues)) {
      const input = formGrid.querySelector(`[data-name="${CSS.escape(`header:${name}`)}"]`);
      if (input) input.value = value;
    }
    secretInput.value = "";
  } catch (error) {
    showResponse(form.closest(".api-details"), "서명 생성 오류", { message: error.message });
  }
}

async function login() {
  try {
    const csrfToken = await fetchCsrfToken();
    const response = await fetch(`${apiBase()}/api/v1/auth/login`, {
      method: "POST",
      credentials: "include",
      headers: {
        Accept: "application/json",
        "Content-Type": "application/json",
        "X-XSRF-TOKEN": csrfToken,
      },
      body: JSON.stringify({
        loginId: elements.loginId.value,
        password: elements.loginPassword.value,
      }),
    });
    const result = await readResponse(response);
    if (!response.ok || result?.success === false) {
      throw new Error(result?.message || `로그인 실패 (HTTP ${response.status})`);
    }
    elements.loginPassword.value = "";
    elements.sessionState.textContent = "로그인됨 · 세션 쿠키는 브라우저에서 관리";
    elements.sessionState.classList.add("is-auth");
    await inspectCurrentUser();
  } catch (error) {
    setSessionMessage(error.message, false);
  }
}

async function inspectCurrentUser() {
  try {
    const response = await fetch(`${apiBase()}/api/v1/auth/me`, {
      credentials: "include",
      headers: { Accept: "application/json" },
    });
    const result = await readResponse(response);
    if (!response.ok) throw new Error(result?.message || `세션 조회 실패 (HTTP ${response.status})`);
    const user = result?.data;
    const display = user?.loginId || user?.name || "현재 세션 확인됨";
    setSessionMessage(`로그인됨 · ${display}`, true);
    return result;
  } catch (error) {
    setSessionMessage(error.message, false);
    return null;
  }
}

async function logout() {
  try {
    const csrfToken = state.csrfToken || await fetchCsrfToken();
    const response = await fetch(`${apiBase()}/api/v1/auth/logout`, {
      method: "POST",
      credentials: "include",
      headers: { Accept: "application/json", "X-XSRF-TOKEN": csrfToken },
    });
    const result = await readResponse(response);
    if (!response.ok) throw new Error(result?.message || `로그아웃 실패 (HTTP ${response.status})`);
    state.csrfToken = "";
    elements.loginPassword.value = "";
    setSessionMessage("로그아웃됨", false);
  } catch (error) {
    setSessionMessage(error.message, false);
  }
}

function setSessionMessage(message, authenticated) {
  elements.sessionState.textContent = message;
  elements.sessionState.classList.toggle("is-auth", authenticated);
}

elements.connect.addEventListener("click", loadSpec);
elements.reload.addEventListener("click", loadSpec);
elements.search.addEventListener("input", renderOperations);
elements.showAll.addEventListener("change", renderOperations);
elements.login.addEventListener("click", login);
elements.logout.addEventListener("click", logout);
elements.checkMe.addEventListener("click", inspectCurrentUser);

loadSpec();
