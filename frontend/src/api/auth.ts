import { apiClient, unwrap, type ApiResponse } from "@/api/client";
import type { LoginRequest, UserView } from "@/types/auth";

export interface CsrfTokenResponse {
  headerName: string;
  token: string;
}

export interface LoginResponse {
  user: UserView;
}

export function getCsrfToken() {
  return unwrap(
    apiClient.get<ApiResponse<CsrfTokenResponse>>("/api/v1/auth/csrf"),
  );
}

export function login(payload: LoginRequest) {
  return unwrap(
    apiClient.post<ApiResponse<LoginResponse>>("/api/v1/auth/login", payload),
  );
}

export function logout() {
  return unwrap(apiClient.post<ApiResponse<null>>("/api/v1/auth/logout"));
}

export function getCurrentUser() {
  return unwrap(apiClient.get<ApiResponse<UserView>>("/api/v1/auth/me"));
}
