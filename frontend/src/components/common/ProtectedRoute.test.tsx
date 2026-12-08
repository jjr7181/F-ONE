import { afterEach, describe, expect, it } from "vitest";
import { render, screen } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { ProtectedRoute } from "@/components/common/ProtectedRoute";
import { useAuthStore } from "@/stores/authStore";
import type { UserView } from "@/types/auth";

const adminUser: UserView = {
  userId: "1",
  loginId: "admin",
  displayName: "관리자",
  email: null,
  role: "ADMIN",
  status: "ACTIVE",
  createdAt: "2026-01-01T00:00:00Z",
  updatedAt: "2026-01-01T00:00:00Z",
};

const normalUser: UserView = {
  ...adminUser,
  userId: "2",
  loginId: "user",
  role: "USER",
};

function renderWithRoute(adminOnly: boolean) {
  return render(
    <MemoryRouter initialEntries={["/protected"]}>
      <Routes>
        <Route path="/login" element={<div>로그인 페이지</div>} />
        <Route path="/" element={<div>홈 페이지</div>} />
        <Route element={<ProtectedRoute adminOnly={adminOnly} />}>
          <Route path="/protected" element={<div>보호된 페이지</div>} />
        </Route>
      </Routes>
    </MemoryRouter>,
  );
}

describe("ProtectedRoute", () => {
  afterEach(() => {
    useAuthStore.setState({ user: null, initialized: false });
  });

  it("redirects to /login when not authenticated", () => {
    useAuthStore.setState({ user: null, initialized: true });
    renderWithRoute(false);
    expect(screen.getByText("로그인 페이지")).toBeInTheDocument();
  });

  it("renders the protected content when authenticated", () => {
    useAuthStore.setState({ user: normalUser, initialized: true });
    renderWithRoute(false);
    expect(screen.getByText("보호된 페이지")).toBeInTheDocument();
  });

  it("redirects non-admin users away from admin-only routes", () => {
    useAuthStore.setState({ user: normalUser, initialized: true });
    renderWithRoute(true);
    expect(screen.getByText("홈 페이지")).toBeInTheDocument();
  });

  it("allows admin users into admin-only routes", () => {
    useAuthStore.setState({ user: adminUser, initialized: true });
    renderWithRoute(true);
    expect(screen.getByText("보호된 페이지")).toBeInTheDocument();
  });
});
