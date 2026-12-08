import { beforeEach, describe, expect, it, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { AdminMenusPage } from "./AdminMenusPage";
import { getAllMenus } from "@/api/admin/menus";
import { getSystems } from "@/api/admin/systems";

vi.mock("@/api/admin/menus", () => ({
  getAllMenus: vi.fn(),
}));
vi.mock("@/api/admin/systems", () => ({
  getSystems: vi.fn(),
}));

function renderPage() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  });
  return render(
    <QueryClientProvider client={client}>
      <AdminMenusPage />
    </QueryClientProvider>,
  );
}

beforeEach(() => {
  vi.resetAllMocks();
  vi.mocked(getSystems).mockResolvedValue([
    {
      systemId: "SYS_A",
      systemName: "시스템 A",
      description: null,
      baseUrl: "https://a.example.com",
      embeddedBaseUrl: "https://a.example.com/embed",
      enabled: true,
      ssoRequired: true,
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString(),
    },
  ]);
  vi.mocked(getAllMenus).mockResolvedValue({
    content: [
      {
        systemId: "SYS_A",
        menuCode: "MENU_1",
        parentCode: null,
        sourceMenuName: "메뉴1",
        menuName: "메뉴1",
        sourceMenuUrl: "/menu1",
        menuUrl: "/menu1",
        sortOrder: 1,
        useYn: "Y",
        active: true,
        visible: true,
        sourceVersion: 1,
        lastSyncedAt: "2026-01-01T00:00:00Z",
      },
      {
        systemId: "SYS_A",
        menuCode: "MENU_2",
        parentCode: null,
        sourceMenuName: "메뉴2",
        menuName: "메뉴2",
        sourceMenuUrl: "/menu2",
        menuUrl: "/menu2",
        sortOrder: 2,
        useYn: "Y",
        active: true,
        visible: true,
        sourceVersion: 1,
        lastSyncedAt: "2026-02-02T00:00:00Z",
      },
    ],
    page: 0,
    size: 20,
    totalElements: 2,
    totalPages: 1,
  });
});

describe("AdminMenusPage", () => {
  it("groups menus of the same system under a single system name header with the latest sync date", async () => {
    renderPage();

    expect(await screen.findByText("메뉴1")).toBeInTheDocument();
    expect(screen.getByText("메뉴2")).toBeInTheDocument();

    // 시스템명 "시스템 A"는 그룹당 한 번만 표시된다.
    expect(screen.getAllByText("시스템 A")).toHaveLength(1);

    // 그룹의 최근 연동 일자는 그룹 내 메뉴 중 가장 최신 값이어야 한다.
    expect(
      screen.getByText(new Date("2026-02-02T00:00:00Z").toLocaleString("ko-KR")),
    ).toBeInTheDocument();
  });
});
