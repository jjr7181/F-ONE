import { beforeEach, describe, expect, it, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { AdminSystemsPage } from "./AdminSystemsPage";
import { deleteSystem, getSystems } from "@/api/admin/systems";
import { getAllMenus } from "@/api/admin/menus";

vi.mock("@/api/admin/systems", () => ({
  getSystems: vi.fn(),
  createSystem: vi.fn(),
  updateSystem: vi.fn(),
  deleteSystem: vi.fn(),
  getMenuSyncRuns: vi.fn(),
  triggerMenuSync: vi.fn(),
  getSystemMenus: vi.fn(),
}));
vi.mock("@/api/admin/menus", () => ({
  getAllMenus: vi.fn(),
}));
vi.mock("@/api/system-applications", () => ({
  testSystemIntegration: vi.fn(),
}));

function renderPage() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  });
  return render(
    <QueryClientProvider client={client}>
      <AdminSystemsPage />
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
    content: [],
    page: 0,
    size: 20,
    totalElements: 0,
    totalPages: 0,
  });
});

describe("AdminSystemsPage", () => {
  it("merges 시스템 관리 and 메뉴 관리 into one tabbed screen", async () => {
    renderPage();

    expect(
      screen.getByRole("heading", { name: "등록 시스템 관리" }),
    ).toBeInTheDocument();
    expect(await screen.findByText("시스템 A")).toBeInTheDocument();

    await userEvent.click(
      screen.getByRole("tab", { name: "메뉴 관리" }),
    );

    expect(await screen.findByText("동기화된 메뉴가 없습니다.")).toBeInTheDocument();
  });

  it("shows 삭제 only for disabled systems and calls the delete API after confirm", async () => {
    vi.mocked(getSystems).mockResolvedValue([
      {
        systemId: "SYS_A",
        systemName: "시스템 A",
        description: null,
        baseUrl: "https://a.example.com",
        embeddedBaseUrl: "https://a.example.com/embed",
        enabled: false,
        ssoRequired: true,
        createdAt: new Date().toISOString(),
        updatedAt: new Date().toISOString(),
      },
    ]);
    vi.mocked(deleteSystem).mockResolvedValue(null);
    renderPage();

    await userEvent.click(await screen.findByRole("button", { name: "관리" }));
    await userEvent.click(
      await screen.findByRole("button", { name: "시스템 삭제" }),
    );
    await userEvent.click(await screen.findByRole("button", { name: "삭제" }));

    expect(deleteSystem).toHaveBeenCalledWith("SYS_A");
  });

  it("hides 시스템 삭제 for enabled systems", async () => {
    renderPage();

    await userEvent.click(await screen.findByRole("button", { name: "관리" }));

    expect(await screen.findByLabelText("시스템명")).toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: "시스템 삭제" }),
    ).not.toBeInTheDocument();
  });
});
