import {
  apiClient,
  unwrap,
  type ApiResponse,
  type PageResponse,
} from "@/api/client";
import type {
  MenuAuthRequestStatus,
  MenuAuthRequestView,
} from "@/types/permission";

export interface UserMenuAuthorizationView {
  userId: string;
  systemId: string;
  menuCode: string;
  grantedBy: string;
  grantedAt: string;
  active: boolean;
  revokedBy: string | null;
  revokedAt: string | null;
}

export function getAdminMenuRequests(
  status: MenuAuthRequestStatus,
  page = 0,
  size = 20,
) {
  return unwrap(
    apiClient.get<ApiResponse<PageResponse<MenuAuthRequestView>>>(
      "/api/v1/admin/menu-requests",
      {
        params: { status, page, size },
      },
    ),
  );
}

export function approveMenuRequest(requestId: string, reason?: string) {
  return unwrap(
    apiClient.post<ApiResponse<MenuAuthRequestView>>(
      `/api/v1/admin/menu-requests/${requestId}/approve`,
      { reason },
    ),
  );
}

export function rejectMenuRequest(requestId: string, reason: string) {
  return unwrap(
    apiClient.post<ApiResponse<MenuAuthRequestView>>(
      `/api/v1/admin/menu-requests/${requestId}/reject`,
      { reason },
    ),
  );
}

export function getUserAuthorizations(userId: string) {
  return unwrap(
    apiClient.get<ApiResponse<UserMenuAuthorizationView[]>>(
      `/api/v1/admin/menu-authorizations/users/${userId}`,
    ),
  );
}

export function revokeUserAuthorization(
  userId: string,
  systemId: string,
  menuCode: string,
  reason: string,
) {
  return unwrap(
    apiClient.post<ApiResponse<UserMenuAuthorizationView>>(
      `/api/v1/admin/menu-authorizations/users/${userId}/${systemId}/${menuCode}/revoke`,
      { reason },
    ),
  );
}

export interface PendingApprovalCount {
  menuRequests: number;
  systemApplications: number;
  total: number;
}

export const getPendingApprovalCount = () =>
  unwrap(
    apiClient.get<ApiResponse<PendingApprovalCount>>(
      "/api/v1/admin/approvals/pending-count",
    ),
  );
