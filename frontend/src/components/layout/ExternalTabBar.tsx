import { useEffect, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";
import { Home, RefreshCw, X } from "lucide-react";
import { useMyMenus } from "@/hooks/useMyMenus";
import { useMySystems } from "@/hooks/useMySystems";
import { cn } from "@/lib/utils";
import { type ExternalTab, useTabStore } from "@/stores/tabStore";

const systemHue = (systemId: string) => {
  let hash = 0;
  for (const char of systemId) hash = (hash * 31 + char.charCodeAt(0)) % 360;
  return hash;
};

const tabPath = (tab: ExternalTab) => `/systems/${tab.systemId}/${tab.menuCode}`;

interface TabContextMenu {
  key: string;
  x: number;
  y: number;
}

export function ExternalTabBar({ activeKey }: { activeKey: string | null }) {
  const tabs = useTabStore((state) => state.tabs);
  const closeTab = useTabStore((state) => state.closeTab);
  const closeTabsExcept = useTabStore((state) => state.closeTabsExcept);
  const closeAllTabs = useTabStore((state) => state.closeAllTabs);
  const reconnectTab = useTabStore((state) => state.reconnectTab);
  const { data: menus } = useMyMenus();
  const { data: systems } = useMySystems();
  const navigate = useNavigate();
  const [contextMenu, setContextMenu] = useState<TabContextMenu | null>(null);
  const contextMenuRef = useRef<HTMLDivElement>(null);
  const firstMenuItemRef = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    if (!contextMenu) return;
    firstMenuItemRef.current?.focus();
    const dismiss = (event: PointerEvent) => {
      if (!contextMenuRef.current?.contains(event.target as Node)) {
        setContextMenu(null);
      }
    };
    const dismissOnEscape = (event: KeyboardEvent) => {
      if (event.key === "Escape") setContextMenu(null);
    };
    document.addEventListener("pointerdown", dismiss);
    document.addEventListener("keydown", dismissOnEscape);
    return () => {
      document.removeEventListener("pointerdown", dismiss);
      document.removeEventListener("keydown", dismissOnEscape);
    };
  }, [contextMenu]);

  if (tabs.length === 0) return null;

  const openContextMenu = (
    event: React.MouseEvent<HTMLElement> | React.KeyboardEvent<HTMLElement>,
    tab: ExternalTab,
  ) => {
    event.preventDefault();
    const rect = event.currentTarget.getBoundingClientRect();
    const x = "clientX" in event && event.clientX ? event.clientX : rect.left;
    const y = "clientY" in event && event.clientY ? event.clientY : rect.bottom;
    setContextMenu({
      key: tab.key,
      x: Math.min(x, window.innerWidth - 216),
      y: Math.min(y, window.innerHeight - 144),
    });
  };

  const close = (tab: ExternalTab) => {
    if (tab.key === activeKey) {
      const index = tabs.findIndex((item) => item.key === tab.key);
      const neighbor = tabs[index + 1] ?? tabs[index - 1];
      navigate(neighbor ? tabPath(neighbor) : "/");
    }
    closeTab(tab.key);
  };

  const closeOthers = (tab: ExternalTab) => {
    if (tab.key !== activeKey) navigate(tabPath(tab));
    closeTabsExcept(tab.key);
    setContextMenu(null);
  };

  const closeAll = () => {
    if (!window.confirm("모든 탭을 닫을까요? 열린 화면의 작업 상태가 초기화됩니다.")) {
      setContextMenu(null);
      return;
    }
    navigate("/");
    closeAllTabs();
    setContextMenu(null);
  };

  return (
    <div className="flex h-11 shrink-0 items-center gap-2 border-b bg-background px-2">
      <button
        type="button"
        aria-label="포털 홈"
        title="포털 홈"
        onClick={() => navigate("/")}
        className="flex size-8 shrink-0 items-center justify-center rounded-full text-muted-foreground hover:bg-accent hover:text-foreground"
      >
        <Home className="size-4" />
      </button>
      <div
        role="tablist"
        aria-label="열린 외부 시스템"
        className="flex min-w-0 flex-1 items-center gap-1 py-1"
      >
        {tabs.map((tab) => {
          const menuName =
            menus?.find(
              (menu) =>
                menu.systemId === tab.systemId &&
                menu.menuCode === tab.menuCode,
            )?.menuName ?? tab.menuCode;
          const systemName =
            systems?.find((system) => system.systemId === tab.systemId)
              ?.systemName ?? tab.systemId;
          const active = tab.key === activeKey;
          return (
            <div
              key={tab.key}
              onContextMenu={(event) => openContextMenu(event, tab)}
              className={cn(
                "group @container flex h-8 flex-[0_1_13rem] items-center rounded-full border text-xs transition-colors",
                active
                  ? "min-w-28 border-primary/30 bg-primary/10 font-medium text-foreground"
                  : "min-w-9 border-transparent text-muted-foreground hover:bg-accent",
              )}
            >
              <button
                type="button"
                role="tab"
                aria-selected={active}
                aria-label={menuName}
                title={`${systemName} · ${menuName}`}
                onClick={() => navigate(tabPath(tab))}
                onKeyDown={(event) => {
                  if (
                    (event.shiftKey && event.key === "F10") ||
                    event.key === "ContextMenu"
                  ) {
                    openContextMenu(event, tab);
                  }
                }}
                className="flex min-w-0 flex-1 items-center gap-2 py-1 pl-3 text-left"
              >
                <span
                  aria-hidden
                  className="size-2 shrink-0 rounded-full"
                  style={{
                    backgroundColor: `hsl(${systemHue(tab.systemId)} 65% 50%)`,
                  }}
                />
                <span className="flex min-w-0 flex-1 items-center">
                  <span className="min-w-0 shrink-[999] truncate text-xs opacity-70">
                    {systemName}
                  </span>
                  <span className="mx-1 shrink-0 opacity-40">·</span>
                  <span className="min-w-0 truncate">{menuName}</span>
                </span>
              </button>
              <button
                type="button"
                aria-label={`${menuName} 탭 닫기`}
                title="탭 닫기"
                onClick={() => close(tab)}
                className={cn(
                  "mx-1 flex size-5 shrink-0 items-center justify-center rounded-full hover:bg-muted-foreground/20",
                  active
                    ? "opacity-70"
                    : "opacity-0 group-hover:opacity-70 @max-[9rem]:hidden @max-[9rem]:group-hover:flex",
                  "focus-visible:opacity-100",
                )}
              >
                <X className="size-3.5" />
              </button>
            </div>
          );
        })}
      </div>
      <button
        type="button"
        aria-label="현재 탭 재연결"
        title="현재 탭 재연결"
        disabled={!activeKey}
        onClick={() => activeKey && reconnectTab(activeKey)}
        className="flex size-8 shrink-0 items-center justify-center rounded-full text-muted-foreground hover:bg-accent disabled:opacity-40"
      >
        <RefreshCw className="size-4" />
      </button>
      {contextMenu && (
        <div
          ref={contextMenuRef}
          role="menu"
          aria-label="탭 관리"
          style={{ left: contextMenu.x, top: contextMenu.y }}
          className="fixed z-50 min-w-52 rounded-md border bg-popover p-1 text-popover-foreground shadow-md"
        >
          <button
            ref={firstMenuItemRef}
            type="button"
            role="menuitem"
            onClick={() => {
              const tab = tabs.find((item) => item.key === contextMenu.key);
              if (tab) close(tab);
              setContextMenu(null);
            }}
            className="w-full rounded-sm px-3 py-2 text-left text-sm hover:bg-accent focus:bg-accent focus:outline-none"
          >
            탭 닫기
          </button>
          <button
            type="button"
            role="menuitem"
            onClick={() => {
              const tab = tabs.find((item) => item.key === contextMenu.key);
              if (tab) closeOthers(tab);
            }}
            className="w-full rounded-sm px-3 py-2 text-left text-sm hover:bg-accent focus:bg-accent focus:outline-none"
          >
            다른 탭 모두 닫기
          </button>
          <button
            type="button"
            role="menuitem"
            onClick={closeAll}
            className="w-full rounded-sm px-3 py-2 text-left text-sm text-destructive hover:bg-accent focus:bg-accent focus:outline-none"
          >
            모든 탭 닫기
          </button>
        </div>
      )}
    </div>
  );
}
