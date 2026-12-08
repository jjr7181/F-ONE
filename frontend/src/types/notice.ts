export interface NoticeView {
  noticeId: string;
  title: string;
  content: string;
  pinned: boolean;
  deleted: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface NotificationView {
  notificationId: string;
  noticeId: string;
  title: string;
  createdAt: string;
  readAt: string | null;
  read: boolean;
}

export interface NotificationListView {
  notifications: {
    content: NotificationView[];
    page: number;
    size: number;
    totalElements: number;
    totalPages: number;
  };
  unreadCount: number;
}
