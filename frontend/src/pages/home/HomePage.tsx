import { Link } from "react-router-dom";
import { ClipboardList, Megaphone, LayoutGrid, Pin } from "lucide-react";
import { useAuthStore } from "@/stores/authStore";
import { useMyMenus } from "@/hooks/useMyMenus";
import { CalendarCard } from "@/pages/home/CalendarCard";
import { ClockCard } from "@/pages/home/ClockCard";
import { useMySystems } from "@/hooks/useMySystems";
import { useMyApplicationSummary } from "@/hooks/useRequests";
import { useNotices } from "@/hooks/useNotices";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { LoadingSpinner } from "@/components/common/LoadingSpinner";
import { EmptyState } from "@/components/common/EmptyState";
import { HomeWidgetGrid } from "@/pages/home/HomeWidgetGrid";
import type { HomeWidget } from "@/pages/home/homeLayout";
import { MemoCard } from "@/pages/home/MemoCard";
import { RecentSystemsCard } from "@/pages/home/RecentSystemsCard";
import { ShortcutsCard } from "@/pages/home/ShortcutsCard";
import { SystemStatusCard } from "@/pages/home/SystemStatusCard";
import { TimerCard } from "@/pages/home/TimerCard";
import { ErrorState } from "@/components/common/ErrorState";

export function HomePage() {
  const user = useAuthStore((state) => state.user);
  const {
    data: menus,
    isLoading: menusLoading,
    isError: menusError,
    refetch: refetchMenus,
  } = useMyMenus();
  const { data: systems, isLoading: systemsLoading } = useMySystems();
  const {
    data: applicationSummary,
    isLoading: applicationsLoading,
    isError: applicationsError,
    refetch: refetchApplications,
  } = useMyApplicationSummary();
  const { data: notices, isLoading: noticesLoading } = useNotices(0, 5);

  const availableSystemIds = [
    ...new Set(
      (menus ?? [])
        .filter((menu) => menu.active && menu.visible)
        .map((menu) => menu.systemId),
    ),
  ];
  const availableSystems = availableSystemIds.map((systemId) => ({
    systemId,
    systemName:
      systems?.find((system) => system.systemId === systemId)?.systemName ??
      systemId,
  }));

  const widgets: HomeWidget[] = [
    {
      id: "systems",
      defaultPosition: { row: 0, col: 2 },
      title: "이용 가능한 업무 시스템",
      size: "1x2",
      node: (
        <Card>
          <CardHeader className="gap-1">
            <div className="flex items-center gap-2">
              <LayoutGrid className="size-4 text-muted-foreground" />
              <CardTitle className="text-sm font-medium text-muted-foreground">
                이용 가능한 업무 시스템
              </CardTitle>
            </div>
            {menusLoading || systemsLoading ? (
              <LoadingSpinner className="justify-start py-0" />
            ) : menusError ? (
              <p className="text-2xl font-semibold">—</p>
            ) : (
              <p className="text-2xl font-semibold">
                {availableSystems.length}개
              </p>
            )}
          </CardHeader>
          <CardContent className="min-h-0 flex-1 overflow-y-auto">
            {menusError ? (
              <ErrorState
                message="업무 시스템을 불러오지 못했습니다."
                onRetry={() => refetchMenus()}
              />
            ) : menusLoading ||
              systemsLoading ? null : availableSystems.length > 0 ? (
              <ul
                aria-label="이용 가능한 업무 시스템 목록"
                className="space-y-1"
              >
                {availableSystems.map((system) => (
                  <li
                    key={system.systemId}
                    className="truncate rounded-md px-2 py-1 text-sm"
                    title={system.systemName}
                  >
                    {system.systemName}
                  </li>
                ))}
              </ul>
            ) : (
              <p className="text-sm text-muted-foreground">
                이용 가능한 업무 시스템이 없습니다.
              </p>
            )}
          </CardContent>
        </Card>
      ),
    },
    {
      id: "applications",
      defaultPosition: { row: 0, col: 4 },
      title: "나의 전체 신청 건수",
      size: "1x2",
      node: (
        <Card>
          <CardHeader className="gap-1">
            <div className="flex items-center gap-2">
              <ClipboardList className="size-4 text-muted-foreground" />
              <CardTitle className="text-sm font-medium text-muted-foreground">
                나의 전체 신청 건수
              </CardTitle>
            </div>
            {applicationsLoading ? (
              <LoadingSpinner className="justify-start py-0" />
            ) : applicationsError ? (
              <ErrorState
                message="신청 건수를 불러오지 못했습니다."
                onRetry={() => refetchApplications()}
              />
            ) : (
              <p className="text-2xl font-semibold">
                {applicationSummary?.totalCount ?? 0}건
              </p>
            )}
          </CardHeader>
          <CardContent className="grid min-h-0 flex-1 grid-cols-3 content-start gap-2 overflow-y-auto">
            {(
              [
                ["신청 중", applicationSummary?.pendingCount],
                ["반려", applicationSummary?.rejectedCount],
                ["승인", applicationSummary?.approvedCount],
              ] as const
            ).map(([label, count]) => (
              <div key={label} className="rounded-md bg-muted/50 p-2">
                <p className="text-xs text-muted-foreground">{label}</p>
                <p className="text-lg font-semibold">
                  {applicationsLoading || applicationsError
                    ? "—"
                    : (count ?? 0)}
                  건
                </p>
              </div>
            ))}
          </CardContent>
        </Card>
      ),
    },
    {
      id: "shortcuts",
      defaultPosition: { row: 0, col: 1 },
      title: "바로가기",
      size: "1x1",
      node: <ShortcutsCard />,
    },
    {
      id: "notices",
      defaultPosition: { row: 3, col: 0 },
      title: "공지사항",
      size: "1x6",
      node: (
        <Card>
          <CardHeader className="flex flex-row items-center justify-between space-y-0">
            <div className="flex items-center gap-2">
              <Megaphone className="size-4 text-muted-foreground" />
              <CardTitle className="text-base">공지사항</CardTitle>
            </div>
            <Button asChild size="sm" variant="ghost">
              <Link to="/notices">전체보기</Link>
            </Button>
          </CardHeader>
          <CardContent className="min-h-0 flex-1 overflow-y-auto">
            {noticesLoading && (
              <LoadingSpinner className="justify-start py-4" />
            )}
            {notices && notices.content.length === 0 && (
              <EmptyState message="등록된 공지사항이 없습니다." />
            )}
            {notices && notices.content.length > 0 && (
              <ul className="flex flex-col gap-2">
                {notices.content.map((notice) => (
                  <li key={notice.noticeId}>
                    <Link
                      to={`/notices/${notice.noticeId}`}
                      className="flex items-center justify-between gap-4 rounded-md px-2 py-1.5 text-sm hover:bg-accent"
                    >
                      <span className="flex min-w-0 items-center gap-1.5">
                        {notice.pinned && (
                          <Pin
                            aria-label="고정 공지"
                            className="size-3.5 shrink-0 text-primary"
                          />
                        )}
                        <span className="truncate">{notice.title}</span>
                      </span>
                      <span className="shrink-0 text-xs text-muted-foreground">
                        {new Date(notice.createdAt).toLocaleDateString("ko-KR")}
                      </span>
                    </Link>
                  </li>
                ))}
              </ul>
            )}
          </CardContent>
        </Card>
      ),
    },
    {
      id: "memo",
      defaultPosition: { row: 1, col: 2 },
      title: "메모",
      size: "2x4",
      node: <MemoCard />,
    },
    {
      id: "calendar",
      defaultPosition: { row: 1, col: 0 },
      title: "달력",
      size: "2x2",
      node: <CalendarCard />,
    },
    {
      id: "clock",
      defaultPosition: { row: 0, col: 0 },
      title: "시계",
      size: "1x1",
      node: <ClockCard />,
    },
    {
      id: "systemStatus",
      defaultPosition: { row: 4, col: 0 },
      title: "시스템 상태",
      size: "1x2",
      node: <SystemStatusCard />,
    },
    {
      id: "recentSystems",
      defaultPosition: { row: 4, col: 3 },
      title: "최근 접속한 시스템",
      size: "1x2",
      node: <RecentSystemsCard />,
    },
    {
      id: "timer",
      defaultPosition: { row: 4, col: 2 },
      title: "타이머",
      size: "1x1",
      node: <TimerCard />,
    },
  ];

  return (
    <div className="flex flex-col gap-6">
      <HomeWidgetGrid
        title={
          <h1 className="text-xl font-semibold">
            환영합니다, {user?.displayName}님
          </h1>
        }
        description={
          <p className="text-sm text-muted-foreground">
            F-ONE 금융운영 통합 포탈에 오신 것을 환영합니다.
          </p>
        }
        widgets={widgets}
      />
    </div>
  );
}
