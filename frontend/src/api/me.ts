import { apiClient, unwrap, type ApiResponse } from "@/api/client";

export interface ChangeMyPasswordRequest {
  currentPassword: string;
  newPassword: string;
}

export interface MyMenuAccessView {
  systemId: string;
  systemName: string;
  menuCode: string;
  menuName: string;
  menuUrl: string;
  status: string;
  requestedAt: string | null;
  grantedAt: string | null;
  decisionReason: string | null;
}

export interface MyApplicationSummary {
  totalCount: number;
  pendingCount: number;
  rejectedCount: number;
  approvedCount: number;
}

export function changeMyPassword(payload: ChangeMyPasswordRequest) {
  return unwrap(
    apiClient.patch<ApiResponse<null>>("/api/v1/me/password", payload),
  );
}

export function getMyApplicationSummary() {
  return unwrap(
    apiClient.get<ApiResponse<MyApplicationSummary>>(
      "/api/v1/me/application-summary",
    ),
  );
}

export function getMyMenuAccess() {
  return unwrap(
    apiClient.get<ApiResponse<MyMenuAccessView[]>>(
      "/api/v1/me/menu-authorizations",
    ),
  );
}

export interface MyMemo {
  content: string;
  updatedAt: string | null;
}

export function getMyMemo() {
  return unwrap(apiClient.get<ApiResponse<MyMemo>>("/api/v1/me/memo"));
}

export function saveMyMemo(content: string) {
  return unwrap(
    apiClient.put<ApiResponse<MyMemo>>("/api/v1/me/memo", { content }),
  );
}

export interface HomeWidgetPosition {
  widgetId: string;
  row: number;
  col: number;
  rows?: number;
  cols?: number;
}

export interface HomeLayout {
  // null이면 저장된 배치가 없어 모든 위젯을 기본 배치로 보여준다. 빈 배열은 모두 숨긴 상태다.
  positions: HomeWidgetPosition[] | null;
}

export function getMyHomeLayout() {
  return unwrap(
    apiClient.get<ApiResponse<HomeLayout>>("/api/v1/me/home-layout"),
  );
}

export function saveMyHomeLayout(positions: HomeWidgetPosition[]) {
  return unwrap(
    apiClient.put<ApiResponse<HomeLayout>>("/api/v1/me/home-layout", {
      positions,
    }),
  );
}

export interface ShortcutItem {
  type: "PORTAL" | "EXTERNAL";
  label: string;
  target: string;
}

export type ShortcutLayout = "VERTICAL" | "HORIZONTAL";

export interface ShortcutsResponse {
  layout: ShortcutLayout;
  // null이면 저장된 목록이 없어 기본 바로가기를 보여준다. 빈 배열은 모두 삭제한 상태다.
  shortcuts: ShortcutItem[] | null;
}

export function getMyShortcuts() {
  return unwrap(
    apiClient.get<ApiResponse<ShortcutsResponse>>("/api/v1/me/shortcuts"),
  );
}

export function saveMyShortcuts(
  shortcuts: ShortcutItem[],
  layout?: ShortcutLayout,
) {
  return unwrap(
    apiClient.put<ApiResponse<ShortcutsResponse>>("/api/v1/me/shortcuts", {
      shortcuts,
      layout,
    }),
  );
}
