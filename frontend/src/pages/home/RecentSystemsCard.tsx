import { Link } from "react-router-dom";
import { History } from "lucide-react";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { useMyMenus } from "@/hooks/useMyMenus";
import { useMySystems } from "@/hooks/useMySystems";
import { formatVisitedAt, readRecentVisits } from "@/pages/home/recentVisits";
import { useAuthStore } from "@/stores/authStore";

export function RecentSystemsCard() {
  const userId = useAuthStore((state) => state.user?.userId);
  const { data: systems } = useMySystems();
  const { data: menus } = useMyMenus();

  // 권한이 회수되었거나 삭제된 메뉴는 목록에서 뺀다. 목록을 불러오기 전에는 그대로 둔다.
  const visits = (userId ? readRecentVisits(userId) : []).filter(
    (visit) =>
      !menus ||
      menus.some(
        (menu) =>
          menu.systemId === visit.systemId &&
          menu.menuCode === visit.menuCode &&
          menu.active &&
          menu.visible,
      ),
  );

  return (
    <Card>
      <CardHeader className="flex flex-row items-center gap-2 space-y-0">
        <History className="size-4 text-muted-foreground" />
        <CardTitle className="text-sm font-medium text-muted-foreground">
          최근 접속한 시스템
        </CardTitle>
      </CardHeader>
      <CardContent className="min-h-0 flex-1 overflow-y-auto">
        {visits.length === 0 ? (
          <p className="text-sm text-muted-foreground">
            최근 접속한 시스템이 없습니다.
          </p>
        ) : (
          <ul aria-label="최근 접속한 시스템 목록" className="space-y-1">
            {visits.map((visit) => {
              const systemName =
                systems?.find((system) => system.systemId === visit.systemId)
                  ?.systemName ?? visit.systemId;
              const menuName = menus?.find(
                (menu) =>
                  menu.systemId === visit.systemId &&
                  menu.menuCode === visit.menuCode,
              )?.menuName;
              return (
                <li key={`${visit.systemId}:${visit.menuCode}`}>
                  <Link
                    to={`/systems/${visit.systemId}/${visit.menuCode}`}
                    className="flex items-center justify-between gap-2 rounded-md px-2 py-1 text-sm hover:bg-accent"
                  >
                    <span
                      className="flex min-w-0 items-center gap-2"
                      title={menuName ? `${systemName} · ${menuName}` : systemName}
                    >
                      <span className="shrink-0 whitespace-nowrap rounded bg-muted px-1.5 py-0.5 text-xs text-muted-foreground">
                        {systemName}
                      </span>
                      {menuName && (
                        <span className="min-w-0 truncate">
                          {menuName}
                        </span>
                      )}
                    </span>
                    <span className="shrink-0 text-xs text-muted-foreground">
                      {formatVisitedAt(visit.visitedAt)}
                    </span>
                  </Link>
                </li>
              );
            })}
          </ul>
        )}
      </CardContent>
    </Card>
  );
}
