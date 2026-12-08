import {
  apiClient,
  unwrap,
  type ApiResponse,
  type PageResponse,
} from "@/api/client";
import type { MenuView } from "@/types/menu";

export function getAllMenus(page = 0, size = 20) {
  return unwrap(
    apiClient.get<ApiResponse<PageResponse<MenuView>>>("/api/v1/menus", {
      params: { page, size },
    }),
  );
}
