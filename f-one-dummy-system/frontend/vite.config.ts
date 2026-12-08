import { defineConfig, loadEnv } from "vite";
import react from "@vitejs/plugin-react";
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), "");
  // 임베딩되는 문서는 프론트엔드 HTML이므로 백엔드와 동일한 frame-ancestors 정책을 적용한다.
  const headers = {
    "Content-Security-Policy": `frame-ancestors ${env.FRAME_ANCESTORS ?? "http://localhost:3000"}`,
  };
  return {
    plugins: [react()],
    server: { host: "0.0.0.0", port: 3100, headers },
    preview: { headers },
  };
});
