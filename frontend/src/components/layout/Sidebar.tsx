import { useState, type ReactNode } from "react";
import {
  ChevronDown,
  ChevronRight,
  ChevronLeft,
} from "lucide-react";
import { useMyMenus } from "@/hooks/useMyMenus";
import { useMySystems } from "@/hooks/useMySystems";
import { useIsAdmin } from "@/stores/authStore";
import { SystemTree } from "@/components/layout/SystemTree";
import { PortalMenu } from "@/components/layout/PortalMenu";
import { AdminMenu } from "@/components/layout/AdminMenu";
import { LoadingSpinner } from "@/components/common/LoadingSpinner";
import { ErrorState } from "@/components/common/ErrorState";
import { Separator } from "@/components/ui/separator";

function SidebarSection({
  title,
  children,
}: {
  title: string;
  children: ReactNode;
}) {
  const [expanded, setExpanded] = useState(true);

  return (
    <section className="shrink-0">
      <button
        type="button"
        aria-expanded={expanded}
        onClick={() => setExpanded((previous) => !previous)}
        className="flex w-full items-center gap-1 px-2 pb-2 text-left text-xs font-semibold text-muted-foreground"
      >
        <span className="flex-1">{title}</span>
        {expanded ? (
          <ChevronDown className="size-3.5 shrink-0" />
        ) : (
          <ChevronRight className="size-3.5 shrink-0" />
        )}
      </button>
      {expanded && <div>{children}</div>}
    </section>
  );
}

export function Sidebar() {
  const [collapsed, setCollapsed] = useState(false);
  const isAdmin = useIsAdmin();
  const { data: menus, isLoading, isError, refetch } = useMyMenus();
  const { data: systems } = useMySystems();

  return (
    <div
      className={`relative min-h-0 h-full shrink-0 transition-[width] ${
        collapsed ? "w-8" : "w-64"
      }`}
    >
      <aside
        className={`h-full min-h-0 w-full overflow-y-auto border-r bg-background py-4 ${
          collapsed ? "px-2" : "px-3"
        }`}
      >
        {!collapsed && (
          <div className="flex flex-col gap-4">
            <SidebarSection title="업무 시스템">
              {isLoading && (
                <LoadingSpinner className="py-6" label="메뉴 불러오는 중..." />
              )}
              {isError && (
                <ErrorState
                  message="메뉴를 불러오지 못했습니다."
                  onRetry={() => refetch()}
                />
              )}
              {menus && <SystemTree menus={menus} systems={systems ?? []} />}
            </SidebarSection>

            <Separator />

            <SidebarSection title="포탈 서비스">
              <PortalMenu />
            </SidebarSection>

            {isAdmin && (
              <>
                <Separator />
                <SidebarSection title="포탈 관리">
                  <AdminMenu />
                </SidebarSection>
              </>
            )}
          </div>
        )}
      </aside>
      <button
        type="button"
        aria-label={collapsed ? "좌측 메뉴 펼치기" : "좌측 메뉴 접기"}
        aria-expanded={!collapsed}
        onClick={() => setCollapsed((previous) => !previous)}
        className="absolute right-0 top-1/2 z-10 flex h-10 w-4 translate-x-1/2 -translate-y-1/2 items-center justify-center rounded-md border bg-background text-muted-foreground shadow-sm hover:bg-accent hover:text-accent-foreground"
      >
        {collapsed ? (
          <ChevronRight className="size-3.5" />
        ) : (
          <ChevronLeft className="size-3.5" />
        )}
      </button>
    </div>
  );
}
