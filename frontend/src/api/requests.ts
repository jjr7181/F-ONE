import {
  apiClient,
  unwrap,
  type ApiResponse,
  type PageResponse,
} from "@/api/client";
import type {
  BatchMenuAuthRequestView,
  CreateBatchMenuAuthRequest,
  CreateMenuAuthRequest,
  MenuAuthRequestView,
} from "@/types/permission";
import type { MenuView } from "@/types/menu";

export function getRequestableMenus() {
  return unwrap(
    apiClient.get<ApiResponse<MenuView[]>>("/api/v1/menu-requests/requestable"),
  );
}

export function createMenuRequest(payload: CreateMenuAuthRequest) {
  return unwrap(
    apiClient.post<ApiResponse<MenuAuthRequestView>>(
      "/api/v1/menu-requests",
      payload,
    ),
  );
}

export function createBatchMenuRequest(payload: CreateBatchMenuAuthRequest) {
  return unwrap(
    apiClient.post<ApiResponse<BatchMenuAuthRequestView>>(
      "/api/v1/menu-requests/batch",
      payload,
    ),
  );
}

export function getMyMenuRequests(page = 0, size = 20) {
  return unwrap(
    apiClient.get<ApiResponse<PageResponse<MenuAuthRequestView>>>(
      "/api/v1/menu-requests/me",
      {
        params: { page, size },
      },
    ),
  );
}

export function cancelMenuRequest(requestId: string) {
  return unwrap(
    apiClient.post<ApiResponse<MenuAuthRequestView>>(
      `/api/v1/menu-requests/${requestId}/cancel`,
    ),
  );
}
