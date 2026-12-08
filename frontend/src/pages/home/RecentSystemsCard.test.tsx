import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { useMyMenus } from "@/hooks/useMyMenus";
import { useMySystems } from "@/hooks/useMySystems";
import { RecentSystemsCard } from "@/pages/home/RecentSystemsCard";
import {
  formatVisitedAt,
  readRecentVisits,
  recordRecentVisit,
} from "@/pages/home/recentVisits";
import { useAuthStore } from "@/stores/authStore";

vi.mock("@/hooks/useMyMenus", () => ({ useMyMenus: vi.fn() }));
vi.mock("@/hooks/useMySystems", () => ({ useMySystems: vi.fn() }));

describe("recentVisits", () => {
  beforeEach(() => localStorage.clear());

  it("시스템·메뉴 조합별로 중복 없이 최신순, 최대 10건으로 저장한다", () => {
    recordRecentVisit("u1", "A", "M1");
    recordRecentVisit("u1", "A", "M2");
    recordRecentVisit("u1", "A", "M1");
    expect(
      readRecentVisits("u1").map((v) => `${v.systemId}:${v.menuCode}`),
    ).toEqual(["A:M1", "A:M2"]);

    for (let i = 0; i < 12; i++) recordRecentVisit("u1", "B", `M${i}`);
    const visits = readRecentVisits("u1");
    expect(visits).toHaveLength(10);
    expect(visits[0].menuCode).toBe("M11");
    expect(readRecentVisits("u2")).toEqual([]);
  });

  it("손상된 저장값은 빈 목록으로 처리한다", () => {
    localStorage.setItem("f-one:recent-visits:u1", "{broken");
    expect(readRecentVisits("u1")).toEqual([]);
  });

  it("경과 시간을 한글로 표시한다", () => {
    const now = 10_000_000_000;
    expect(formatVisitedAt(now - 30_000, now)).toBe("방금 전");
    expect(formatVisitedAt(now - 5 * 60_000, now)).toBe("5분 전");
    expect(formatVisitedAt(now - 3 * 3_600_000, now)).toBe("3시간 전");
    expect(formatVisitedAt(now - 2 * 86_400_000, now)).toBe("2일 전");
  });
});

describe("RecentSystemsCard", () => {
  beforeEach(() => {
    localStorage.clear();
    useAuthStore.setState({ user: { userId: "u1" } as never });
    vi.mocked(useMySystems).mockReturnValue({
      data: [{ systemId: "A", systemName: "업무 A" }],
    } as never);
  });

  it("최근 접속한 시스템과 메뉴를 링크로 표시하고 접근 불가 메뉴는 숨긴다", () => {
    recordRecentVisit("u1", "A", "M1");
    recordRecentVisit("u1", "B", "M9");
    vi.mocked(useMyMenus).mockReturnValue({
      data: [
        { systemId: "A", menuCode: "M1", menuName: "조회", active: true, visible: true },
      ],
    } as never);

    render(
      <MemoryRouter>
        <RecentSystemsCard />
      </MemoryRouter>,
    );

    const link = screen.getByRole("link", { name: /업무 A/ });
    expect(link).toHaveAttribute("href", "/systems/A/M1");
    expect(link).toHaveTextContent("조회");
    expect(screen.getAllByRole("link")).toHaveLength(1);
  });

  it("기록이 없으면 안내 문구를 보여준다", () => {
    vi.mocked(useMyMenus).mockReturnValue({ data: [] } as never);
    render(
      <MemoryRouter>
        <RecentSystemsCard />
      </MemoryRouter>,
    );
    expect(screen.getByText("최근 접속한 시스템이 없습니다.")).toBeInTheDocument();
  });
});
