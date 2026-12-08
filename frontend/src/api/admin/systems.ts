import {
  apiClient,
  unwrap,
  type ApiResponse,
  type PageResponse,
} from "@/api/client";
import type {
  CreateSystemRequest,
  MenuSyncRunView,
  SystemView,
  UpdateSystemRequest,
} from "@/types/admin-system";
import type { MenuView } from "@/types/menu";

export function getSystems() {
  return unwrap(apiClient.get<ApiResponse<SystemView[]>>("/api/v1/systems"));
}

export function createSystem(payload: CreateSystemRequest) {
  return unwrap(
    apiClient.post<ApiResponse<SystemView>>("/api/v1/systems", payload),
  );
}

export function updateSystem(systemId: string, payload: UpdateSystemRequest) {
  return unwrap(
    apiClient.patch<ApiResponse<SystemView>>(
      `/api/v1/systems/${systemId}`,
      payload,
    ),
  );
}

export function deleteSystem(systemId: string) {
  return unwrap(
    apiClient.delete<ApiResponse<null>>(`/api/v1/systems/${systemId}`),
  );
}

export function getSystemMenus(systemId: string, page = 0, size = 20) {
  return unwrap(
    apiClient.get<ApiResponse<PageResponse<MenuView>>>(
      `/api/v1/systems/${systemId}/menus`,
      {
        params: { page, size },
      },
    ),
  );
}

export function triggerMenuSync(systemId: string) {
  return unwrap(
    apiClient.post<ApiResponse<MenuSyncRunView>>(
      `/api/v1/systems/${systemId}/menu-syncs`,
    ),
  );
}

export function getMenuSyncRuns(systemId: string, limit = 20) {
  return unwrap(
    apiClient.get<ApiResponse<MenuSyncRunView[]>>(
      `/api/v1/systems/${systemId}/menu-syncs`,
      {
        params: { limit },
      },
    ),
  );
}
