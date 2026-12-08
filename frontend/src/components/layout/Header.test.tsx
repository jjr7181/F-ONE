import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
import { Header } from "@/components/layout/Header";

vi.mock("@/hooks/useAuth", () => ({
  useLogoutMutation: () => ({ mutate: vi.fn() }),
}));
vi.mock("@/components/layout/NotificationBell", () => ({
  NotificationBell: () => null,
}));

function renderAt(path: string) {
  return render(
    <MemoryRouter initialEntries={[path]}>
      <Header />
      <Routes>
        <Route path="/" element={<div>포탈 홈 화면</div>} />
        <Route path="/notices" element={<div>공지 화면</div>} />
      </Routes>
    </MemoryRouter>,
  );
}

describe("Header 로고", () => {
  it("다른 화면에서 F-ONE을 누르면 포탈 홈으로 이동한다", async () => {
    renderAt("/notices");
    await userEvent.click(screen.getByRole("link", { name: "F-ONE" }));
    expect(screen.getByText("포탈 홈 화면")).toBeInTheDocument();
  });

  it("홈에서 누르면 화면이 그대로 유지된다", async () => {
    renderAt("/");
    await userEvent.click(screen.getByRole("link", { name: "F-ONE" }));
    expect(screen.getByText("포탈 홈 화면")).toBeInTheDocument();
  });
});
