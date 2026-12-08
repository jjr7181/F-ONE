import { beforeEach, describe, expect, it, vi } from "vitest";
import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { AdminUsersPage } from "./AdminUsersPage";
import { getUsers, resetUserPassword, updateUser } from "@/api/admin/users";

vi.mock("@/api/admin/users", () => ({
  getUsers: vi.fn(),
  getUser: vi.fn(),
  createUser: vi.fn(),
  updateUser: vi.fn(),
  resetUserPassword: vi.fn(),
  deactivateUser: vi.fn(),
}));

const activeUser = {
  userId: "user-1",
  loginId: "user1",
  displayName: "홍길동",
  email: "user1@example.com",
  role: "USER" as const,
  status: "ACTIVE" as const,
  createdAt: new Date().toISOString(),
  updatedAt: new Date().toISOString(),
};

function renderPage() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  });
  return render(
    <QueryClientProvider client={client}>
      <AdminUsersPage />
    </QueryClientProvider>,
  );
}

beforeEach(() => {
  vi.resetAllMocks();
  vi.mocked(getUsers).mockResolvedValue({
    content: [activeUser],
    page: 0,
    size: 20,
    totalElements: 1,
    totalPages: 1,
  });
  // jsdom은 pointer capture API를 제공하지 않아 Radix Select가 클릭 상호작용에서
  // 던지는 오류를 방지하기 위한 폴리필.
  Element.prototype.hasPointerCapture ??= () => false;
  Element.prototype.setPointerCapture ??= () => {};
  Element.prototype.releasePointerCapture ??= () => {};
  Element.prototype.scrollIntoView ??= () => {};
});

describe("AdminUsersPage", () => {
  it("shows the renamed 계정 관리 page title", async () => {
    renderPage();

    expect(
      await screen.findByRole("heading", { name: "계정 관리" }),
    ).toBeInTheDocument();
  });

  it("shows a single 관리 button per row instead of separate 비활성화/비밀번호 초기화 buttons", async () => {
    renderPage();

    expect(await screen.findByText("user1")).toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: "비활성화" }),
    ).not.toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: "비밀번호 초기화" }),
    ).not.toBeInTheDocument();
    expect(screen.getByRole("button", { name: "관리" })).toBeInTheDocument();
  });

  it("resets the password to the fixed temporary password from inside the 관리 dialog", async () => {
    vi.mocked(resetUserPassword).mockResolvedValue({
      temporaryPassword: "hlihli1!",
    });

    renderPage();
    await userEvent.click(await screen.findByRole("button", { name: "관리" }));
    await userEvent.click(
      screen.getByRole("button", { name: /비밀번호 초기화/ }),
    );

    const resetDialog = await screen.findByRole("alertdialog");
    await userEvent.click(
      within(resetDialog).getByRole("button", { name: "임시 비밀번호 발급" }),
    );

    expect(resetUserPassword).toHaveBeenCalledWith(
      "user-1",
      expect.anything(),
    );
    expect(await screen.findByDisplayValue("hlihli1!")).toBeInTheDocument();
  });

  it("asks for confirmation on save when switching an active user to 비활성", async () => {
    vi.mocked(updateUser).mockResolvedValue({
      ...activeUser,
      status: "INACTIVE",
    });

    renderPage();
    await userEvent.click(await screen.findByRole("button", { name: "관리" }));

    const comboboxes = screen.getAllByRole("combobox");
    await userEvent.click(comboboxes[comboboxes.length - 1]);
    await userEvent.click(await screen.findByRole("option", { name: "비활성" }));
    await userEvent.click(screen.getByRole("button", { name: "저장" }));

    expect(updateUser).not.toHaveBeenCalled();
    const confirmDialog = await screen.findByRole("alertdialog");
    expect(
      within(confirmDialog).getByText("사용자 계정을 비활성화하시겠습니까?"),
    ).toBeInTheDocument();

    await userEvent.click(
      within(confirmDialog).getByRole("button", { name: "비활성화" }),
    );

    expect(updateUser).toHaveBeenCalledWith(
      "user-1",
      expect.objectContaining({ status: "INACTIVE" }),
    );
  });
});
