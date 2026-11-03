const http = require("node:http");
const fs = require("node:fs");
const path = require("node:path");

const root = __dirname;
const port = Number(process.env.TEST_SITE_PORT || 3000);
const backendUrl = new URL(process.env.TEST_API_BACKEND_URL || "http://localhost:8080");
const mimeTypes = {
  ".css": "text/css; charset=utf-8",
  ".html": "text/html; charset=utf-8",
  ".js": "text/javascript; charset=utf-8",
  ".json": "application/json; charset=utf-8",
};

if (
  !["http:", "https:"].includes(backendUrl.protocol) ||
  !["localhost", "127.0.0.1", "::1"].includes(backendUrl.hostname)
) {
  throw new Error("테스트 API 프록시는 localhost 백엔드만 허용합니다.");
}

const server = http.createServer(async (request, response) => {
  let pathname;
  try {
    pathname = decodeURIComponent(new URL(request.url, "http://localhost").pathname);
  } catch {
    response.writeHead(400).end("잘못된 경로입니다.");
    return;
  }

  if (pathname === "/__backend" || pathname.startsWith("/__backend/")) {
    const backendPath = pathname.slice("/__backend".length) || "/";
    const target = new URL(`${backendPath}${new URL(request.url, "http://localhost").search}`, backendUrl);
    const headers = new Headers();
    for (const name of ["accept", "content-type", "cookie", "x-xsrf-token"]) {
      const value = request.headers[name];
      if (value) headers.set(name, value);
    }
    for (const [name, value] of Object.entries(request.headers)) {
      if (name.toLowerCase().startsWith("x-portal-") && value) headers.set(name, value);
    }

    try {
      const chunks = [];
      for await (const chunk of request) chunks.push(chunk);
      const method = request.method || "GET";
      const upstream = await fetch(target, {
        method,
        headers,
        body: method === "GET" || method === "HEAD" ? undefined : Buffer.concat(chunks),
        redirect: "manual",
      });
      const responseHeaders = {};
      for (const name of ["content-type", "cache-control", "location"]) {
        const value = upstream.headers.get(name);
        if (value) responseHeaders[name] = value;
      }
      const cookies = upstream.headers.getSetCookie?.() || [];
      if (cookies.length) responseHeaders["set-cookie"] = cookies;
      response.writeHead(upstream.status, responseHeaders);
      response.end(Buffer.from(await upstream.arrayBuffer()));
    } catch (error) {
      response.writeHead(502, { "Content-Type": "application/json; charset=utf-8" });
      response.end(JSON.stringify({ message: `백엔드 프록시 요청 실패: ${error.message}` }));
    }
    return;
  }

  const relativePath = pathname === "/" ? "index.html" : pathname.slice(1);
  const filePath = path.resolve(root, relativePath);
  if (filePath !== root && !filePath.startsWith(`${root}${path.sep}`)) {
    response.writeHead(403).end("접근이 거부되었습니다.");
    return;
  }

  fs.readFile(filePath, (error, content) => {
    if (error) {
      response.writeHead(error.code === "ENOENT" ? 404 : 500).end("파일을 읽을 수 없습니다.");
      return;
    }

    response.writeHead(200, {
      "Cache-Control": "no-store",
      "Content-Type": mimeTypes[path.extname(filePath)] || "application/octet-stream",
      "X-Content-Type-Options": "nosniff",
      "Content-Security-Policy": "default-src 'self'; connect-src 'self'; style-src 'self'; script-src 'self'; img-src 'self' data:; base-uri 'none'; frame-ancestors 'none'",
    });
    response.end(content);
  });
});

server.listen(port, "127.0.0.1", () => {
  console.log(`개발 API 테스트 사이트: http://localhost:${port}`);
});

server.on("error", (error) => {
  console.error(`테스트 사이트 시작 실패: ${error.message}`);
  process.exitCode = 1;
});
