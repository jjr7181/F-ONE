import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { useMyMenus } from "@/hooks/useMyMenus";
import { useMySystems } from "@/hooks/useMySystems";
import { useMyApplicationSummary } from "@/hooks/useRequests";
import { useNotices } from "@/hooks/useNotices";
import { useAuthStore } from "@/stores/authStore";
import { HomePage } from "@/pages/home/HomePage";

vi.mock("@/hooks/useMyMenus", () => ({ useMyMenus: vi.fn() }));
vi.mock("@/hooks/useMySystems", () => ({ useMySystems: vi.fn() }));
vi.mock("@/hooks/useRequests", () => ({
  useMyApplicationSummary: vi.fn(),
}));
vi.mock("@/hooks/useHomeLayout", () => ({
  useHomeLayout: () => ({ data: undefined }),
  useSaveHomeLayoutMutation: () => ({ mutate: vi.fn(), isPending: false }),
}));
vi.mock("@/pages/home/MemoCard", () => ({
  MemoCard: () => <div>메모 카드</div>,
}));
vi.mock("@/pages/home/SystemStatusCard", () => ({
  SystemStatusCard: () => <div>시스템 상태 카드</div>,
}));
vi.mock("@/pages/home/ShortcutsCard", () => ({
  ShortcutsCard: () => <div>바로가기 카드</div>,
}));
vi.mock("@/hooks/useNotices", () => ({ useNotices: vi.fn() }));

const menu = (systemId: string, active = true, visible = true) => ({
  systemId,
  menuCode: `${systemId}_MENU`,
  parentCode: null,
  sourceMenuName: "메뉴",
  menuName: "메뉴",
  sourceMenuUrl: "/",
  menuUrl: "/",
  sortOrder: 1,
  useYn: "Y",
  active,
  visible,
  sourceVersion: 1,
  lastSyncedAt: "2026-12-01T00:00:00Z",
});

describe("HomePage", () => {
  beforeEach(() => {
    vi.mocked(useMyMenus).mockReturnValue({
      data: [menu("SYS_A"), menu("SYS_A"), menu("SYS_B"), menu("SYS_C", false)],
      isLoading: false,
      isError: false,
      refetch: vi.fn(),
    } as never);
    vi.mocked(useMySystems).mockReturnValue({
      data: [
        {
          systemId: "SYS_A",
          systemName: "업무 시스템 A",
          baseUrl: "",
          embeddedBaseUrl: "",
          ssoRequired: true,
        },
        {
          systemId: "SYS_B",
          systemName: "업무 시스템 B",
          baseUrl: "",
          embeddedBaseUrl: "",
          ssoRequired: true,
        },
      ],
      isLoading: false,
    } as never);
    vi.mocked(useMyApplicationSummary).mockReturnValue({
      data: {
        totalCount: 8,
        pendingCount: 2,
        rejectedCount: 1,
        approvedCount: 3,
      },
      isLoading: false,
      isError: false,
    } as never);
    vi.mocked(useNotices).mockReturnValue({
      data: { content: [] },
      isLoading: false,
    } as never);
    useAuthStore.setState({
      user: {
        userId: "user-1",
        loginId: "user1",
        displayName: "사용자",
        email: "",
        role: "USER",
        status: "ACTIVE",
        createdAt: "2026-01-01T00:00:00Z",
        updatedAt: "2026-01-01T00:00:00Z",
      },
    });
  });

  it("shows unique available system names in a scrollable list", () => {
    render(
      <MemoryRouter>
        <HomePage />
      </MemoryRouter>,
    );

    expect(screen.getByText("2개")).toBeInTheDocument();
    expect(screen.getByText("업무 시스템 A")).toBeInTheDocument();
    expect(screen.getByText("업무 시스템 B")).toBeInTheDocument();
    expect(screen.getAllByRole("list")[0].parentElement).toHaveClass(
      "overflow-y-auto",
    );
    expect(screen.queryByText("SYS_C")).not.toBeInTheDocument();
  });

  it("shows combined total and status counts for both application types", () => {
    render(
      <MemoryRouter>
        <HomePage />
      </MemoryRouter>,
    );

    expect(screen.getByText("8건")).toBeInTheDocument();
    expect(screen.getByText("신청 중")).toBeInTheDocument();
    expect(screen.getByText("2건")).toBeInTheDocument();
    expect(screen.getByText("반려")).toBeInTheDocument();
    expect(screen.getByText("승인")).toBeInTheDocument();
    expect(screen.getByText("3건")).toBeInTheDocument();
  });

  it("marks pinned notices with a pin icon", () => {
    vi.mocked(useNotices).mockReturnValue({
      data: {
        content: [
          {
            noticeId: "1",
            title: "고정 공지",
            pinned: true,
            createdAt: "2026-12-01T00:00:00Z",
          },
          {
            noticeId: "2",
            title: "일반 공지",
            pinned: false,
            createdAt: "2026-12-01T00:00:00Z",
          },
        ],
      },
      isLoading: false,
    } as never);
    render(
      <MemoryRouter>
        <HomePage />
      </MemoryRouter>,
    );
    expect(screen.getAllByLabelText("고정 공지")).toHaveLength(1);
  });
});
