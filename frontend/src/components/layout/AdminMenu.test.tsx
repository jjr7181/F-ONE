import { fireEvent, render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { AdminMenu } from "@/components/layout/AdminMenu";

const pending = vi.hoisted(() => ({ total: 0 }));
vi.mock("@/hooks/useAdminPermissions", () => ({
  usePendingApprovalCount: () => ({ data: { total: pending.total } }),
}));

describe("AdminMenu", () => {
  beforeEach(() => {
    pending.total = 0;
  });

  it("shows pending approval count only when positive and caps at 99+", () => {
    const view = () => (
      <MemoryRouter>
        <AdminMenu />
      </MemoryRouter>
    );
    const { unmount } = render(view());
    expect(screen.queryByLabelText(/승인 대기/)).toBeNull();
    unmount();

    pending.total = 7;
    const second = render(view());
    expect(screen.getByLabelText("승인 대기 7건")).toHaveTextContent("7");
    second.unmount();

    pending.total = 120;
    render(view());
    expect(screen.getByLabelText("승인 대기 120건")).toHaveTextContent("99+");
  });

  it("groups account and permission management under the user management folder", () => {
    render(
      <MemoryRouter initialEntries={["/admin/users"]}>
        <AdminMenu />
      </MemoryRouter>,
    );

    const groupButton = screen.getByRole("button", { name: "사용자 관리" });
    expect(groupButton).toHaveAttribute("aria-expanded", "false");
    expect(groupButton.querySelector("svg.lucide-users")).toBeTruthy();
    expect(groupButton.querySelector("span")).toHaveClass("flex-1");
    expect(groupButton.lastElementChild).toHaveClass("lucide-chevron-right");

    expect(screen.queryByRole("link", { name: "계정 관리" })).toBeNull();
    fireEvent.click(groupButton);
    expect(groupButton).toHaveAttribute("aria-expanded", "true");
    expect(
      screen.getByRole("link", { name: "계정 관리" }),
    ).toHaveAttribute("href", "/admin/users");
    expect(
      screen.getByRole("link", { name: "계정 관리" }).querySelector("svg"),
    ).toBeNull();
    expect(
      screen.getByRole("link", { name: "사용자 권한 관리" }),
    ).toHaveAttribute("href", "/admin/permissions");
    expect(
      screen
        .getByRole("link", { name: "사용자 권한 관리" })
        .querySelector("svg"),
    ).toBeNull();
  });
});
