import { Link } from "react-router-dom";
import { Bell } from "lucide-react";
import {
  useMyNotifications,
  useMarkNotificationReadMutation,
} from "@/hooks/useNotifications";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";

export function NotificationBell() {
  const { data } = useMyNotifications(0, 5);
  const markAsRead = useMarkNotificationReadMutation();
  const unreadCount = data?.unreadCount ?? 0;

  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <Button variant="ghost" size="icon" className="relative">
          <Bell className="size-4" />
          {unreadCount > 0 && (
            <Badge
              variant="destructive"
              className="absolute -right-1 -top-1 h-4 min-w-4 justify-center rounded-full px-1 text-[10px]"
            >
              {unreadCount > 99 ? "99+" : unreadCount}
            </Badge>
          )}
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end" className="w-80">
        {!data || data.notifications.content.length === 0 ? (
          <div className="px-2 py-4 text-center text-sm text-muted-foreground">
            알림이 없습니다.
          </div>
        ) : (
          data.notifications.content.map((notification) => (
            <DropdownMenuItem
              key={notification.notificationId}
              className="flex flex-col items-start gap-0.5"
              onSelect={() => {
                if (!notification.read) {
                  markAsRead.mutate(notification.notificationId);
                }
              }}
            >
              <span
                className={
                  notification.read ? "text-muted-foreground" : "font-medium"
                }
              >
                {notification.title}
              </span>
              <span className="text-xs text-muted-foreground">
                {new Date(notification.createdAt).toLocaleString("ko-KR")}
              </span>
            </DropdownMenuItem>
          ))
        )}
        <DropdownMenuItem asChild>
          <Link to="/notices" className="justify-center text-sm text-primary">
            공지사항 전체보기
          </Link>
        </DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  );
}
