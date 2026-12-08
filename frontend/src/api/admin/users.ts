import {
  apiClient,
  unwrap,
  type ApiResponse,
  type PageResponse,
} from "@/api/client";
import type { UserView } from "@/types/auth";
import type { CreateUserRequest, UpdateUserRequest } from "@/types/admin-user";

export function getUsers(page = 0, size = 20) {
  return unwrap(
    apiClient.get<ApiResponse<PageResponse<UserView>>>("/api/v1/users", {
      params: { page, size },
    }),
  );
}

export function getUser(userId: string) {
  return unwrap(
    apiClient.get<ApiResponse<UserView>>(`/api/v1/users/${userId}`),
  );
}

export function createUser(payload: CreateUserRequest) {
  return unwrap(
    apiClient.post<ApiResponse<UserView>>("/api/v1/users", payload),
  );
}

export function updateUser(userId: string, payload: UpdateUserRequest) {
  return unwrap(
    apiClient.patch<ApiResponse<UserView>>(`/api/v1/users/${userId}`, payload),
  );
}

export function resetUserPassword(userId: string) {
  return unwrap(
    apiClient.post<ApiResponse<{ temporaryPassword: string }>>(
      `/api/v1/users/${userId}/password-reset`,
    ),
  );
}

export function deactivateUser(userId: string) {
  return unwrap(
    apiClient.delete<ApiResponse<UserView>>(`/api/v1/users/${userId}`),
  );
}
