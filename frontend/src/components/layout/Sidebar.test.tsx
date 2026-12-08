import { beforeEach, describe, expect, it, vi } from "vitest";
import { fireEvent, render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { Sidebar } from "@/components/layout/Sidebar";

vi.mock("@/hooks/useMyMenus", () => ({
  useMyMenus: () => ({ data: [], isLoading: false, isError: false }),
}));

vi.mock("@/hooks/useMySystems", () => ({
  useMySystems: () => ({ data: [] }),
}));

vi.mock("@/stores/authStore", () => ({
  useIsAdmin: vi.fn(),
}));

vi.mock("@/components/layout/PortalMenu", () => ({
  PortalMenu: () => <div>Portal menu content</div>,
}));

vi.mock("@/components/layout/AdminMenu", () => ({
  AdminMenu: () => <div>Admin menu content</div>,
}));

import { useIsAdmin } from "@/stores/authStore";

function renderSidebar() {
  return render(
    <MemoryRouter>
      <Sidebar />
    </MemoryRouter>,
  );
}

describe("Sidebar", () => {
  beforeEach(() => {
    vi.mocked(useIsAdmin).mockReturnValue(true);
  });

  it("allows each menu group to be collapsed independently", () => {
    renderSidebar();

    fireEvent.click(screen.getByRole("button", { name: "포탈 서비스" }));

    expect(screen.queryByText("Portal menu content")).not.toBeInTheDocument();
    expect(screen.getByText("Admin menu content")).toBeInTheDocument();
    expect(
      screen
        .getByRole("button", { name: "포탈 서비스" })
        .querySelector("span"),
    ).toHaveClass("flex-1");
    expect(
      screen.getByRole("button", { name: "포탈 서비스" }).lastElementChild,
    ).toHaveClass("lucide-chevron-right");
    expect(
      screen.getByRole("button", { name: "포탈 서비스" }),
    ).toHaveAttribute("aria-expanded", "false");
  });

  it("makes the administrator menu group collapsible", () => {
    renderSidebar();

    fireEvent.click(screen.getByRole("button", { name: "포탈 관리" }));

    expect(screen.queryByText("Admin menu content")).not.toBeInTheDocument();
  });

  it("collapses the full sidebar and allows it to be expanded again", () => {
    renderSidebar();

    fireEvent.click(screen.getByRole("button", { name: "좌측 메뉴 접기" }));

    expect(screen.queryByText("Portal menu content")).not.toBeInTheDocument();
    expect(screen.queryByText("Admin menu content")).not.toBeInTheDocument();
    expect(screen.getByRole("complementary").parentElement).toHaveClass("w-8");
    expect(
      screen.getByRole("button", { name: "좌측 메뉴 펼치기" }),
    ).toHaveAttribute("aria-expanded", "false");

    fireEvent.click(screen.getByRole("button", { name: "좌측 메뉴 펼치기" }));

    expect(screen.getByText("Portal menu content")).toBeInTheDocument();
    expect(screen.getByRole("complementary").parentElement).toHaveClass("w-64");
  });

  it("uses the sidebar itself as the vertical scroll container", () => {
    renderSidebar();

    expect(screen.getByRole("complementary")).toHaveClass(
      "min-h-0",
      "overflow-y-auto",
    );
  });
});
