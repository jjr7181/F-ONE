import {
  apiClient,
  unwrap,
  type ApiResponse,
  type PageResponse,
} from "@/api/client";
import type { NoticeView } from "@/types/notice";

export function getNotices(page = 0, size = 20) {
  return unwrap(
    apiClient.get<ApiResponse<PageResponse<NoticeView>>>("/api/v1/notices", {
      params: { page, size },
    }),
  );
}

export function getNotice(noticeId: string) {
  return unwrap(
    apiClient.get<ApiResponse<NoticeView>>(`/api/v1/notices/${noticeId}`),
  );
}
