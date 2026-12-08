import { apiClient, unwrap, type ApiResponse } from "@/api/client";

export interface SsoHandoffView {
  iframeUrl: string;
}

export function createSsoHandoff(systemId: string, menuCode: string) {
  return unwrap(
    apiClient.post<ApiResponse<SsoHandoffView>>("/api/v1/sso/handoff", {
      systemId,
      menuCode,
    }),
  );
}

export interface MenuAccessView {
  systemId: string;
  menuCode: string;
  targetUrl: string;
}

export function verifyMenuAccess(systemId: string, menuCode: string) {
  return unwrap(
    apiClient.post<ApiResponse<MenuAccessView>>(
      "/api/v1/sso/tickets/menu-access",
      { systemId, menuCode },
    ),
  );
}
