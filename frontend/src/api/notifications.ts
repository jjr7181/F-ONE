import { apiClient, unwrap, type ApiResponse } from "@/api/client";
import type { NotificationListView, NotificationView } from "@/types/notice";

export function getMyNotifications(page = 0, size = 20) {
  return unwrap(
    apiClient.get<ApiResponse<NotificationListView>>(
      "/api/v1/me/notifications",
      {
        params: { page, size },
      },
    ),
  );
}

export function markNotificationAsRead(notificationId: string) {
  return unwrap(
    apiClient.patch<ApiResponse<NotificationView>>(
      `/api/v1/me/notifications/${notificationId}/read`,
    ),
  );
}
