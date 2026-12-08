import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { getMyMenuAccess } from "@/api/me";
import { ProfilePage } from "@/pages/profile/ProfilePage";
import { useAuthStore } from "@/stores/authStore";

vi.mock("@/api/me", () => ({
  getMyMenuAccess: vi.fn(),
  changeMyPassword: vi.fn(),
}));

const access = (menuCode: string, status: string) => ({
  systemId: "SYSTEM",
  systemName: "업무 시스템",
  menuCode,
  menuName: `${menuCode} 메뉴`,
  menuUrl: `/embed/${menuCode.toLowerCase()}`,
  status,
  requestedAt: "2026-12-01T00:00:00Z",
  grantedAt: status === "APPROVED" ? "2026-12-02T00:00:00Z" : null,
  decisionReason: null,
});

function renderPage() {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  });
  return render(
    <MemoryRouter>
      <QueryClientProvider client={queryClient}>
        <ProfilePage />
      </QueryClientProvider>
    </MemoryRouter>,
  );
}

describe("ProfilePage menu access", () => {
  beforeEach(() => {
    vi.mocked(getMyMenuAccess).mockResolvedValue([
      access("APPROVED_MENU", "APPROVED"),
      access("PENDING_MENU", "PENDING"),
      access("REVOKED_MENU", "REVOKED"),
    ]);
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

  it("shows only currently approved menu access without a status label", async () => {
    renderPage();

    expect(await screen.findByText("APPROVED_MENU 메뉴")).toBeInTheDocument();
    expect(screen.queryByText("PENDING_MENU 메뉴")).not.toBeInTheDocument();
    expect(screen.queryByText("REVOKED_MENU 메뉴")).not.toBeInTheDocument();
    expect(screen.queryByText("APPROVED")).not.toBeInTheDocument();
  });

  it("shows the empty message when no active access remains", async () => {
    vi.mocked(getMyMenuAccess).mockResolvedValue([
      access("PENDING_MENU", "PENDING"),
    ]);
    renderPage();

    expect(
      await screen.findByText("보유 중인 메뉴 권한이 없습니다."),
    ).toBeInTheDocument();
  });
});
