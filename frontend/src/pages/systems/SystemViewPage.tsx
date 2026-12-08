import { useEffect, useState } from "react";
import { useParams } from "react-router-dom";
import { useQueryClient } from "@tanstack/react-query";
import { getMyMenus } from "@/api/menus";
import { ErrorState } from "@/components/common/ErrorState";
import { LoadingSpinner } from "@/components/common/LoadingSpinner";
import { useMySystems } from "@/hooks/useMySystems";
import { recordRecentVisit } from "@/pages/home/recentVisits";
import { useAuthStore } from "@/stores/authStore";
import { MAX_TABS, tabKey, useTabStore } from "@/stores/tabStore";

// 외부 시스템 화면(iframe)은 MainLayout의 ExternalTabsHost가 탭별로 유지한다.
// 이 페이지는 라우트에 맞춰 탭을 열거나 전환하고, 열 수 없을 때의 안내만 보여 준다.
export function SystemViewPage() {
  const { systemId, menuCode } = useParams<{
    systemId: string;
    menuCode: string;
  }>();
  const { data: systems, isLoading, isError, refetch } = useMySystems();
  const queryClient = useQueryClient();
  const userId = useAuthStore((state) => state.user?.userId);
  const tabs = useTabStore((state) => state.tabs);
  const openTab = useTabStore((state) => state.openTab);
  const closeTab = useTabStore((state) => state.closeTab);
  const [deniedKey, setDeniedKey] = useState<string | null>(null);
  const hasSystem = Boolean(systems?.some((item) => item.systemId === systemId));
  const key = systemId && menuCode ? tabKey(systemId, menuCode) : null;
  const isOpen = tabs.some((tab) => tab.key === key);

  useEffect(() => {
    if (!hasSystem || !systemId || !menuCode || !key) return;

    const result = openTab(systemId, menuCode);
    if (result === "opened") {
      if (userId) recordRecentVisit(userId, systemId, menuCode);
      return;
    }
    if (result !== "exists") return;

    // 이미 열린 탭으로 돌아올 때 그 사이 권한이 회수되었는지 확인한다.
    queryClient
      .fetchQuery({
        queryKey: ["menus", "mine"],
        queryFn: getMyMenus,
        staleTime: 0,
      })
      .then((menus) => {
        const allowed = menus.some(
          (menu) =>
            menu.systemId === systemId &&
            menu.menuCode === menuCode &&
            menu.active &&
            menu.visible,
        );
        if (!allowed) {
          closeTab(key);
          setDeniedKey(key);
        }
      })
      .catch(() => {
        // 확인에 실패해도 열려 있는 탭은 유지한다.
      });
  }, [hasSystem, systemId, menuCode, key, userId, openTab, closeTab, queryClient]);

  if (isLoading) {
    return (
      <LoadingSpinner fullScreen label="외부 시스템 정보를 불러오는 중..." />
    );
  }

  if (isError) {
    return (
      <ErrorState
        message="접근 가능한 시스템을 불러오지 못했습니다."
        onRetry={() => refetch()}
      />
    );
  }

  if (!hasSystem) {
    return <ErrorState message="접근 권한이 없는 시스템입니다." />;
  }

  if (key && deniedKey === key) {
    return (
      <ErrorState message="해당 메뉴에 접근할 권한이 없어 탭을 닫았습니다." />
    );
  }

  if (!isOpen && tabs.length >= MAX_TABS) {
    return (
      <ErrorState
        message={`열 수 있는 탭은 최대 ${MAX_TABS}개입니다. 사용하지 않는 탭을 닫은 뒤 다시 시도해 주세요.`}
      />
    );
  }

  return null;
}
