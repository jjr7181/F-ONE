import { useEffect } from "react";
import { Outlet, matchPath, useLocation } from "react-router-dom";
import { ExternalTabBar } from "@/components/layout/ExternalTabBar";
import { ExternalTabsHost } from "@/components/layout/ExternalTabsHost";
import { Header } from "@/components/layout/Header";
import { Sidebar } from "@/components/layout/Sidebar";
import { useAuthStore } from "@/stores/authStore";
import { tabKey, useTabStore } from "@/stores/tabStore";

const PORTAL_VERSION = "0.1.0-dev";

export function MainLayout() {
  const { pathname } = useLocation();
  const userId = useAuthStore((state) => state.user?.userId);
  const restoreTabs = useTabStore((state) => state.restore);
  const match = matchPath("/systems/:systemId/:menuCode", pathname);
  const isExternalSystemView = Boolean(match);
  const activeKey = match?.params.systemId && match.params.menuCode
    ? tabKey(match.params.systemId, match.params.menuCode)
    : null;

  useEffect(() => {
    if (userId) restoreTabs(userId);
  }, [userId, restoreTabs]);

  return (
    <div className="flex h-svh flex-col">
      <Header />
      <div className="flex flex-1 overflow-hidden">
        <Sidebar />
        <div className="flex min-w-0 flex-1 flex-col overflow-hidden">
          <ExternalTabBar activeKey={activeKey} />
          <main
            className={
              isExternalSystemView
                ? "min-h-0 flex-1 overflow-hidden bg-muted/20 p-0"
                : "flex-1 overflow-y-auto bg-muted/20 p-6"
            }
          >
            <ExternalTabsHost activeKey={activeKey} />
            <Outlet />
          </main>
        </div>
      </div>
      <footer className="flex h-9 shrink-0 items-center justify-between border-t bg-background px-4 text-xs text-muted-foreground">
        <span>F-ONE</span>
        <span>v{PORTAL_VERSION}</span>
      </footer>
    </div>
  );
}
