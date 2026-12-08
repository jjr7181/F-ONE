import { beforeEach, describe, expect, it, vi } from "vitest";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { AdminNoticesPage } from "./AdminNoticesPage";
import { getAdminNotices, createAdminNotice } from "@/api/admin/notices";

vi.mock("@/api/admin/notices", () => ({
  getAdminNotices: vi.fn(),
  createAdminNotice: vi.fn(),
  updateAdminNotice: vi.fn(),
  deleteAdminNotice: vi.fn(),
}));

function renderPage() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  });
  return render(
    <QueryClientProvider client={client}>
      <AdminNoticesPage />
    </QueryClientProvider>,
  );
}

beforeEach(() => {
  vi.resetAllMocks();
  vi.mocked(getAdminNotices).mockResolvedValue({
    content: [],
    page: 0,
    size: 20,
    totalElements: 0,
    totalPages: 0,
  });

  // jsdom은 ProseMirror(TipTap)가 좌표 계산에 사용하는 DOM API를 구현하지 않으므로
  // 테스트에서 에디터와 상호작용할 때 던지는 예외를 막기 위해 최소한만 폴리필한다.
  document.elementFromPoint = vi.fn(() => null);
  Range.prototype.getClientRects = vi.fn(() => [] as unknown as DOMRectList);
  Range.prototype.getBoundingClientRect = vi.fn(
    () => ({ top: 0, left: 0, right: 0, bottom: 0, width: 0, height: 0 }) as DOMRect,
  );
});

describe("AdminNoticesPage", () => {
  it("submits rich text HTML content typed into the editor", async () => {
    vi.mocked(createAdminNotice).mockResolvedValue({
      noticeId: "11111111-1111-1111-1111-111111111111",
      title: "점검 안내",
      content: "<p>내용</p>",
      pinned: false,
      deleted: false,
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString(),
    });

    renderPage();
    const user = userEvent.setup();

    await user.click(await screen.findByRole("button", { name: "공지 등록" }));

    await user.type(screen.getByLabelText("제목"), "점검 안내");

    const editor = screen.getByText((_, element) =>
      element?.classList.contains("notice-content") ?? false,
    );
    await user.click(editor);
    await user.type(editor, "내용");

    await user.click(screen.getByRole("button", { name: "저장" }));

    await waitFor(() => expect(createAdminNotice).toHaveBeenCalledTimes(1));
    const payload = vi.mocked(createAdminNotice).mock.calls[0][0];
    expect(payload.title).toBe("점검 안내");
    expect(payload.content).toContain("내용");
  });

  it("rejects submitting when the editor has no real text content", async () => {
    renderPage();
    const user = userEvent.setup();

    await user.click(await screen.findByRole("button", { name: "공지 등록" }));
    await user.type(screen.getByLabelText("제목"), "제목만 입력");
    await user.click(screen.getByRole("button", { name: "저장" }));

    expect(await screen.findByText("내용을 입력해 주세요.")).toBeInTheDocument();
    expect(createAdminNotice).not.toHaveBeenCalled();
  });
});
