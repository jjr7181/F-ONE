import { create } from "zustand";

export const MAX_TABS = 10;

export interface ExternalTab {
  key: string;
  systemId: string;
  menuCode: string;
  // 재연결할 때마다 증가시켜 handoff와 iframe을 새로 시작한다.
  reloadToken: number;
}

export type OpenTabResult = "opened" | "exists" | "limit";

interface TabState {
  userId: string | null;
  tabs: ExternalTab[];
  openTab: (systemId: string, menuCode: string) => OpenTabResult;
  closeTab: (key: string) => void;
  closeTabsExcept: (key: string) => void;
  closeAllTabs: () => void;
  reconnectTab: (key: string) => void;
  restore: (userId: string) => void;
  reset: () => void;
}

export const tabKey = (systemId: string, menuCode: string) =>
  `${systemId}:${menuCode}`;

const storageKey = (userId: string) => `f-one:open-tabs:${userId}`;

// 탭 목록(시스템 ID, 메뉴 코드)만 저장한다. 화면 내용과 접속 정보는 저장하지 않는다.
function persist(userId: string | null, tabs: ExternalTab[]) {
  if (!userId) return;
  try {
    sessionStorage.setItem(
      storageKey(userId),
      JSON.stringify(
        tabs.map(({ systemId, menuCode }) => ({ systemId, menuCode })),
      ),
    );
  } catch {
    // 저장소를 쓸 수 없어도 탭 사용에는 영향을 주지 않는다.
  }
}

function load(userId: string): ExternalTab[] {
  try {
    const parsed: unknown = JSON.parse(
      sessionStorage.getItem(storageKey(userId)) ?? "[]",
    );
    if (!Array.isArray(parsed)) return [];
    const tabs: ExternalTab[] = [];
    for (const item of parsed) {
      if (typeof item?.systemId !== "string" || typeof item?.menuCode !== "string")
        continue;
      const key = tabKey(item.systemId, item.menuCode);
      if (tabs.some((tab) => tab.key === key)) continue;
      tabs.push({
        key,
        systemId: item.systemId,
        menuCode: item.menuCode,
        reloadToken: 0,
      });
    }
    return tabs.slice(0, MAX_TABS);
  } catch {
    return [];
  }
}

export const useTabStore = create<TabState>((set, get) => ({
  userId: null,
  tabs: [],
  openTab: (systemId, menuCode) => {
    const { tabs, userId } = get();
    const key = tabKey(systemId, menuCode);
    if (tabs.some((tab) => tab.key === key)) return "exists";
    if (tabs.length >= MAX_TABS) return "limit";
    const next = [...tabs, { key, systemId, menuCode, reloadToken: 0 }];
    set({ tabs: next });
    persist(userId, next);
    return "opened";
  },
  closeTab: (key) => {
    const { tabs, userId } = get();
    const next = tabs.filter((tab) => tab.key !== key);
    if (next.length === tabs.length) return;
    set({ tabs: next });
    persist(userId, next);
  },
  closeTabsExcept: (key) => {
    const { tabs, userId } = get();
    const next = tabs.filter((tab) => tab.key === key);
    if (next.length === tabs.length) return;
    set({ tabs: next });
    persist(userId, next);
  },
  closeAllTabs: () => {
    const { userId } = get();
    set({ tabs: [] });
    persist(userId, []);
  },
  reconnectTab: (key) =>
    set((state) => ({
      tabs: state.tabs.map((tab) =>
        tab.key === key ? { ...tab, reloadToken: tab.reloadToken + 1 } : tab,
      ),
    })),
  restore: (userId) => {
    if (get().userId === userId) return;
    set({ userId, tabs: load(userId) });
  },
  reset: () => {
    const { userId } = get();
    if (userId) {
      try {
        sessionStorage.removeItem(storageKey(userId));
      } catch {
        // 무시
      }
    }
    set({ userId: null, tabs: [] });
  },
}));
