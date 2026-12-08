import {
  apiClient,
  unwrap,
  type ApiResponse,
  type PageResponse,
} from "@/api/client";
import type { NoticeView } from "@/types/notice";

export interface SaveNoticeRequest {
  title: string;
  content: string;
  pinned?: boolean;
}

export function getAdminNotices(page = 0, size = 20) {
  return unwrap(
    apiClient.get<ApiResponse<PageResponse<NoticeView>>>(
      "/api/v1/admin/notices",
      {
        params: { page, size },
      },
    ),
  );
}

export function createAdminNotice(payload: SaveNoticeRequest) {
  return unwrap(
    apiClient.post<ApiResponse<NoticeView>>("/api/v1/admin/notices", payload),
  );
}

export function updateAdminNotice(
  noticeId: string,
  payload: SaveNoticeRequest,
) {
  return unwrap(
    apiClient.patch<ApiResponse<NoticeView>>(
      `/api/v1/admin/notices/${noticeId}`,
      payload,
    ),
  );
}

export function deleteAdminNotice(noticeId: string) {
  return unwrap(
    apiClient.delete<ApiResponse<NoticeView>>(
      `/api/v1/admin/notices/${noticeId}`,
    ),
  );
}
