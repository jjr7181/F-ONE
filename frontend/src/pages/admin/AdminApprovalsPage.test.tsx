import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, useLocation } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
import { AdminApprovalsPage } from "@/pages/admin/AdminApprovalsPage";

vi.mock("@/pages/admin/AdminRequestsPage", () => ({
  AdminRequestsPage: () => <div>menu approvals</div>,
}));

vi.mock("@/pages/admin/AdminSystemApplicationsPage", () => ({
  AdminSystemApplicationsPage: () => <div>system approvals</div>,
}));

function CurrentSearch() {
  const { search } = useLocation();
  return <output>{search}</output>;
}

describe("AdminApprovalsPage", () => {
  it("opens the system integration tab when requested by the legacy route", () => {
    render(
      <MemoryRouter initialEntries={["/admin/requests?tab=integration"]}>
        <AdminApprovalsPage />
        <CurrentSearch />
      </MemoryRouter>,
    );

    expect(screen.getByText("system approvals")).toBeInTheDocument();
    expect(
      screen.getByRole("tab", { name: "시스템 연동 승인" }),
    ).toHaveAttribute("data-state", "active");
  });

  it("switches between approval types while keeping the selection in the URL", async () => {
    render(
      <MemoryRouter initialEntries={["/admin/requests"]}>
        <AdminApprovalsPage />
        <CurrentSearch />
      </MemoryRouter>,
    );

    expect(screen.getByText("menu approvals")).toBeInTheDocument();
    await userEvent.click(
      screen.getByRole("tab", { name: "시스템 연동 승인" }),
    );

    expect(screen.getByText("system approvals")).toBeInTheDocument();
    expect(screen.getByText("?tab=integration")).toBeInTheDocument();
  });
});
