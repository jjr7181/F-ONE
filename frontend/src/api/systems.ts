import { apiClient, unwrap, type ApiResponse } from "@/api/client";

export interface MySystemView {
  systemId: string;
  systemName: string;
  baseUrl: string;
  embeddedBaseUrl: string;
  ssoRequired: boolean;
}

export function getMySystems() {
  return unwrap(
    apiClient.get<ApiResponse<MySystemView[]>>("/api/v1/me/systems"),
  );
}
