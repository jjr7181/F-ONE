import { apiClient, unwrap, type ApiResponse } from "@/api/client";
import type { MenuView } from "@/types/menu";

export function getMyMenus() {
  return unwrap(apiClient.get<ApiResponse<MenuView[]>>("/api/v1/me/menus"));
}
