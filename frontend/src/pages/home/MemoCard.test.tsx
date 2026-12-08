import { act, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { useMyMemo, useSaveMyMemoMutation } from "@/hooks/useMyMemo";
import { MemoCard } from "@/pages/home/MemoCard";

vi.mock("@/hooks/useMyMemo", () => ({
  useMyMemo: vi.fn(),
  useSaveMyMemoMutation: vi.fn(),
}));

describe("MemoCard", () => {
  const mutate = vi.fn();

  beforeEach(() => {
    vi.useFakeTimers({ shouldAdvanceTime: true });
    mutate.mockReset();
    vi.mocked(useMyMemo).mockReturnValue({
      data: { content: "기존 메모", updatedAt: null },
      isLoading: false,
      isError: false,
      refetch: vi.fn(),
    } as never);
    vi.mocked(useSaveMyMemoMutation).mockReturnValue({ mutate } as never);
  });

  afterEach(() => vi.useRealTimers());

  it("저장 버튼 없이 저장된 메모를 보여준다", () => {
    render(<MemoCard />);
    expect(screen.getByLabelText("메모")).toHaveValue("기존 메모");
    expect(screen.queryByRole("button", { name: "저장" })).toBeNull();
  });

  it("입력을 멈추면 한 번만 자동 저장한다", async () => {
    render(<MemoCard />);
    await userEvent.type(screen.getByLabelText("메모"), "ab");
    expect(mutate).not.toHaveBeenCalled();
    await act(() => vi.advanceTimersByTimeAsync(1100));
    expect(mutate).toHaveBeenCalledTimes(1);
    expect(mutate).toHaveBeenCalledWith("기존 메모ab", expect.anything());
  });

  it("저장 전에 화면을 떠나면 즉시 저장한다", async () => {
    const { unmount } = render(<MemoCard />);
    await userEvent.type(screen.getByLabelText("메모"), "x");
    unmount();
    expect(mutate).toHaveBeenCalledWith("기존 메모x");
  });
});
