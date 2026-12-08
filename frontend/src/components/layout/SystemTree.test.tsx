import { describe, expect, it } from "vitest";
import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { SystemTree } from "@/components/layout/SystemTree";
import type { MenuView } from "@/types/menu";

function makeMenu(overrides: Partial<MenuView>): MenuView {
  return {
    systemId: "DISASTER",
    menuCode: "ROOT",
    parentCode: null,
    sourceMenuName: "훈련",
    menuName: "훈련",
    sourceMenuUrl: "/training",
    menuUrl: "/training",
    sortOrder: 0,
    useYn: "Y",
    active: true,
    visible: true,
    sourceVersion: 1,
    lastSyncedAt: "2026-01-01T00:00:00Z",
    ...overrides,
  };
}

describe("SystemTree", () => {
  it("shows an empty message when there are no menus", () => {
    render(
      <MemoryRouter>
        <SystemTree menus={[]} />
      </MemoryRouter>,
    );
    expect(
      screen.getByText("이용 가능한 업무 시스템이 없습니다."),
    ).toBeInTheDocument();
  });

  it("groups menus by systemId and renders parent/child names", () => {
    const menus: MenuView[] = [
      makeMenu({
        systemId: "DISASTER",
        menuCode: "ROOT",
        menuName: "훈련 메인",
      }),
      makeMenu({
        systemId: "DISASTER",
        menuCode: "CHILD",
        parentCode: "ROOT",
        menuName: "훈련 현황",
      }),
      makeMenu({
        systemId: "AX",
        menuCode: "AX_ROOT",
        menuName: "AX 과제 관리",
      }),
    ];

    render(
      <MemoryRouter>
        <SystemTree menus={menus} />
      </MemoryRouter>,
    );

    expect(screen.getByText("DISASTER")).toBeInTheDocument();
    expect(screen.getByText("AX")).toBeInTheDocument();
    expect(screen.getByText("훈련 메인")).toBeInTheDocument();
    expect(screen.getByText("훈련 현황")).toBeInTheDocument();
    expect(screen.getByText("AX 과제 관리")).toBeInTheDocument();
    const systemGroup = screen.getByRole("button", { name: "DISASTER" });
    expect(systemGroup.querySelector("span")).toHaveClass("flex-1");
    expect(systemGroup.lastElementChild).toHaveClass("lucide-chevron-down");
    const rootRow = screen.getByRole("link", { name: "훈련 메인" }).parentElement;
    expect(rootRow?.firstElementChild).toHaveAttribute(
      "href",
      "/systems/DISASTER/ROOT",
    );
    expect(rootRow?.lastElementChild).toHaveAttribute("aria-label", "접기");
  });

  it("excludes inactive or hidden menus", () => {
    const menus: MenuView[] = [
      makeMenu({ menuCode: "VISIBLE", menuName: "보이는 메뉴" }),
      makeMenu({ menuCode: "HIDDEN", menuName: "숨김 메뉴", visible: false }),
      makeMenu({
        menuCode: "INACTIVE",
        menuName: "비활성 메뉴",
        active: false,
      }),
    ];

    render(
      <MemoryRouter>
        <SystemTree menus={menus} />
      </MemoryRouter>,
    );

    expect(screen.getByText("보이는 메뉴")).toBeInTheDocument();
    expect(screen.queryByText("숨김 메뉴")).not.toBeInTheDocument();
    expect(screen.queryByText("비활성 메뉴")).not.toBeInTheDocument();
  });
});
