import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { MemoryRouter, Route, Routes, useLocation, matchPath } from "react-router-dom";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { createSsoHandoff } from "@/api/sso";
import { getMyMenus } from "@/api/menus";
import { ExternalTabBar } from "@/components/layout/ExternalTabBar";
import { ExternalTabsHost } from "@/components/layout/ExternalTabsHost";
import { useMySystems } from "@/hooks/useMySystems";
import { SystemViewPage } from "@/pages/systems/SystemViewPage";
import { useAuthStore } from "@/stores/authStore";
import { MAX_TABS, tabKey, useTabStore } from "@/stores/tabStore";

vi.mock("@/api/sso", () => ({
  createSsoHandoff: vi.fn(),
  verifyMenuAccess: vi.fn(),
}));
vi.mock("@/api/menus", () => ({ getMyMenus: vi.fn() }));
vi.mock("@/hooks/useMySystems", () => ({ useMySystems: vi.fn() }));
vi.mock("@/hooks/useMyMenus", () => ({
  useMyMenus: () => ({
    data: [
      { systemId: "A", menuCode: "M1", menuName: "조회", active: true, visible: true },
      { systemId: "A", menuCode: "M2", menuName: "등록", active: true, visible: true },
    ],
  }),
}));

function Shell() {
  const { pathname } = useLocation();
  const match = matchPath("/systems/:systemId/:menuCode", pathname);
  const activeKey = match
    ? tabKey(match.params.systemId!, match.params.menuCode!)
    : null;
  return (
    <>
      <span data-testid="current-path">{pathname}</span>
      <ExternalTabBar activeKey={activeKey} />
      <ExternalTabsHost activeKey={activeKey} />
      <Routes>
        <Route path="/systems/:systemId/:menuCode" element={<SystemViewPage />} />
        <Route path="/" element={<p>홈</p>} />
      </Routes>
    </>
  );
}

function renderAt(path: string) {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  });
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={[path]}>
        <Shell />
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

describe("외부 시스템 탭", () => {
  beforeEach(() => {
    vi.unstubAllGlobals();
    vi.resetAllMocks();
    sessionStorage.clear();
    useTabStore.getState().reset();
    useTabStore.getState().restore("u1");
    useAuthStore.setState({ user: { userId: "u1" } as never });
    vi.mocked(useMySystems).mockReturnValue({
      data: [{ systemId: "A", systemName: "업무 A", ssoRequired: true }],
      isLoading: false,
    } as never);
    vi.mocked(createSsoHandoff).mockImplementation(async (_s, menu) => ({
      iframeUrl: `http://ext/${menu}`,
    }));
    vi.mocked(getMyMenus).mockResolvedValue([
      { systemId: "A", menuCode: "M1", menuName: "조회", active: true, visible: true },
      { systemId: "A", menuCode: "M2", menuName: "등록", active: true, visible: true },
    ] as never);
  });

  it("다른 메뉴로 이동했다 돌아와도 같은 iframe 요소를 재사용한다", async () => {
    renderAt("/systems/A/M1");
    const first = await screen.findByTitle("외부 업무 시스템 A:M1");

    useTabStore.getState().openTab("A", "M2");
    await userEvent.click(screen.getByRole("tab", { name: "조회" }));

    expect(screen.getByTitle("외부 업무 시스템 A:M1")).toBe(first);
    expect(createSsoHandoff).toHaveBeenCalledTimes(1);
  });

  it("최대 탭 수를 넘으면 안내를 표시하고 새 탭을 열지 않는다", async () => {
    for (let i = 0; i < MAX_TABS; i++) useTabStore.getState().openTab("B", `X${i}`);
    renderAt("/systems/A/M1");

    expect(await screen.findByText(/열 수 있는 탭은 최대/)).toBeInTheDocument();
    expect(useTabStore.getState().tabs).toHaveLength(MAX_TABS);
    expect(createSsoHandoff).not.toHaveBeenCalled();
  });

  it("열린 탭으로 돌아올 때 권한이 회수되었으면 탭을 닫는다", async () => {
    useTabStore.getState().openTab("A", "M1");
    vi.mocked(getMyMenus).mockResolvedValue([] as never);
    renderAt("/systems/A/M1");

    await waitFor(() => expect(useTabStore.getState().tabs).toHaveLength(0));
    expect(
      screen.getByText("해당 메뉴에 접근할 권한이 없어 탭을 닫았습니다."),
    ).toBeInTheDocument();
  });

  it("탭 닫기는 활성 탭이면 홈으로 이동하고 목록에서 제거한다", async () => {
    renderAt("/systems/A/M1");
    await screen.findByTitle("외부 업무 시스템 A:M1");

    await userEvent.click(screen.getByRole("button", { name: "조회 탭 닫기" }));

    expect(await screen.findByText("홈")).toBeInTheDocument();
    expect(useTabStore.getState().tabs).toHaveLength(0);
  });

  it("탭 바의 홈 아이콘은 열린 탭을 유지한 채 포털 홈으로 이동한다", async () => {
    renderAt("/systems/A/M1");
    await screen.findByTitle("외부 업무 시스템 A:M1");

    await userEvent.click(screen.getByRole("button", { name: "포털 홈" }));

    expect(await screen.findByText("홈")).toBeInTheDocument();
    expect(useTabStore.getState().tabs.map((tab) => tab.key)).toEqual(["A:M1"]);
  });

  it("우클릭 메뉴에서 선택한 탭만 닫을 수 있다", async () => {
    useTabStore.getState().openTab("A", "M2");
    renderAt("/systems/A/M1");
    const targetTab = screen.getByRole("tab", { name: "등록" });

    fireEvent.contextMenu(targetTab, { clientX: 100, clientY: 100 });
    await userEvent.click(screen.getByRole("menuitem", { name: "탭 닫기" }));

    expect(useTabStore.getState().tabs.map((tab) => tab.key)).toEqual(["A:M1"]);
    expect(screen.getByTestId("current-path")).toHaveTextContent("/systems/A/M1");
  });

  it("비활성 탭에서 다른 탭 모두 닫기를 선택하면 해당 탭만 남기고 전환한다", async () => {
    useTabStore.getState().openTab("A", "M2");
    renderAt("/systems/A/M1");
    const targetTab = screen.getByRole("tab", { name: "등록" });

    fireEvent.contextMenu(targetTab, { clientX: 100, clientY: 100 });
    await userEvent.click(
      screen.getByRole("menuitem", { name: "다른 탭 모두 닫기" }),
    );

    expect(useTabStore.getState().tabs.map((tab) => tab.key)).toEqual(["A:M2"]);
    expect(screen.getByTestId("current-path")).toHaveTextContent("/systems/A/M2");
  });

  it("전체 탭 닫기는 확인 후 홈으로 이동하고 탭을 모두 제거한다", async () => {
    useTabStore.getState().openTab("A", "M2");
    vi.stubGlobal("confirm", vi.fn().mockReturnValue(true));
    renderAt("/systems/A/M1");
    const targetTab = screen.getByRole("tab", { name: "등록" });

    fireEvent.contextMenu(targetTab, { clientX: 100, clientY: 100 });
    await userEvent.click(
      screen.getByRole("menuitem", { name: "모든 탭 닫기" }),
    );

    expect(window.confirm).toHaveBeenCalledOnce();
    expect(useTabStore.getState().tabs).toEqual([]);
    expect(await screen.findByText("홈")).toBeInTheDocument();
  });

  it("탭 메뉴는 Shift+F10으로도 열 수 있다", async () => {
    renderAt("/systems/A/M1");
    const tab = await screen.findByRole("tab", { name: "조회" });

    fireEvent.keyDown(tab, { key: "F10", shiftKey: true });

    expect(screen.getByRole("menu", { name: "탭 관리" })).toBeInTheDocument();
    expect(screen.getByRole("menuitem", { name: "다른 탭 모두 닫기" })).toBeInTheDocument();
  });
});
