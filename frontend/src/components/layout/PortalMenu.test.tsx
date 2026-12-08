import { fireEvent, render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it } from "vitest";
import { PortalMenu } from "@/components/layout/PortalMenu";

describe("PortalMenu", () => {
  it("groups application links and expands the group for the active route", () => {
    render(
      <MemoryRouter initialEntries={["/requests/me"]}>
        <PortalMenu />
      </MemoryRouter>,
    );

    const groupButton = screen.getByRole("button", { name: "신청 관리" });
    expect(groupButton).toHaveAttribute("aria-expanded", "false");
    expect(groupButton.querySelector("svg.lucide-clipboard-list")).toBeTruthy();
    expect(groupButton.querySelector("span")).toHaveClass("flex-1");
    expect(groupButton.lastElementChild).toHaveClass("lucide-chevron-right");

    fireEvent.click(groupButton);
    expect(groupButton).toHaveAttribute("aria-expanded", "true");
    const requestLink = screen.getByRole("link", { name: "신청 내역" });
    expect(requestLink).toHaveAttribute("href", "/requests/me");
    expect(requestLink.querySelector("svg")).toBeNull();

    fireEvent.click(groupButton);

    expect(screen.queryByRole("link", { name: "신청 내역" })).toBeNull();
  });
});
