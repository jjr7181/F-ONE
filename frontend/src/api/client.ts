import axios, { AxiosError, type InternalAxiosRequestConfig } from "axios";

export interface ApiResponse<T> {
  success: boolean;
  code: string;
  message: string;
  data: T;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export class ApiRequestError extends Error {
  code: string;
  status?: number;
  data?: unknown;

  constructor(code: string, message: string, status?: number, data?: unknown) {
    super(message);
    this.data = data;
    this.name = "ApiRequestError";
    this.code = code;
    this.status = status;
  }
}

const CSRF_HEADER_NAME = "X-XSRF-TOKEN";

export const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  withCredentials: true,
  headers: {
    "Content-Type": "application/json",
  },
});

// 서버의 CsrfTokenRequestHandler가 BREACH 방지를 위해 쿠키의 원본 값과 다른 마스킹된
// 토큰을 요구하므로, document.cookie의 XSRF-TOKEN 원본 값을 그대로 재사용할 수 없다.
// 반드시 GET /api/v1/auth/csrf 응답 바디의 token 값을 매 상태 변경 요청마다 새로 받아 사용한다.
apiClient.interceptors.request.use(
  async (config: InternalAxiosRequestConfig) => {
    const method = config.method?.toLowerCase();
    if (
      method &&
      method !== "get" &&
      method !== "head" &&
      method !== "options"
    ) {
      const csrfResponse =
        await apiClient.get<ApiResponse<{ headerName: string; token: string }>>(
          "/api/v1/auth/csrf",
        );
      config.headers.set(CSRF_HEADER_NAME, csrfResponse.data.data.token);
    }
    return config;
  },
);

apiClient.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ApiResponse<unknown>>) => {
    const body = error.response?.data;
    if (body && typeof body === "object" && "code" in body) {
      return Promise.reject(
        new ApiRequestError(
          body.code,
          body.message,
          error.response?.status,
          body.data,
        ),
      );
    }
    return Promise.reject(
      new ApiRequestError(
        "NETWORK_ERROR",
        error.message,
        error.response?.status,
      ),
    );
  },
);

export async function unwrap<T>(
  promise: Promise<{ data: ApiResponse<T> }>,
): Promise<T> {
  const response = await promise;
  return response.data.data;
}
