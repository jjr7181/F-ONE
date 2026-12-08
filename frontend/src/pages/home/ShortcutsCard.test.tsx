import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { useSaveShortcutsMutation, useShortcuts } from "@/hooks/useShortcuts";
import { ShortcutsCard } from "@/pages/home/ShortcutsCard";
import { normalizeExternalUrl } from "@/pages/home/shortcuts";

vi.mock("@/hooks/useShortcuts", () => ({
  useShortcuts: vi.fn(),
  useSaveShortcutsMutation: vi.fn(),
}));

describe("normalizeExternalUrl", () => {
  it("스킴이 없으면 https를 붙이고 위험한 주소는 거절한다", () => {
    expect(normalizeExternalUrl("www.naver.com")).toBe("https://www.naver.com");
    expect(normalizeExternalUrl("localhost:3000")).toBe("https://localhost:3000");
    expect(normalizeExternalUrl("http://192.168.0.5:8080/a")).toBe(
      "http://192.168.0.5:8080/a",
    );
    for (const bad of ["javascript:alert(1)", "ftp://a.com", "", "https://u:p@a.com"]) {
      expect(normalizeExternalUrl(bad)).toBeNull();
    }
  });
});

describe("ShortcutsCard", () => {
  const mutate = vi.fn();

  beforeEach(() => {
    mutate.mockReset();
    vi.mocked(useSaveShortcutsMutation).mockReturnValue({
      mutate,
      isPending: false,
    } as never);
  });

  const renderCard = () =>
    render(
      <MemoryRouter>
        <ShortcutsCard />
      </MemoryRouter>,
    );

  it("저장된 값이 없으면 기본 바로가기 3개를 순서대로 보여준다", () => {
    vi.mocked(useShortcuts).mockReturnValue({
      data: { shortcuts: null, layout: "VERTICAL" },
      isLoading: false,
      isError: false,
    } as never);
    renderCard();

    const links = screen.getAllByRole("link");
    expect(links.map((link) => link.textContent)).toEqual([
      "시스템 등록 신청",
      "메뉴 권한 신청",
      "나의 신청 내역",
    ]);
    expect(links[0]).toHaveAttribute("href", "/systems/apply");
  });

  it("외부 바로가기는 새 탭 링크로 열린다", () => {
    vi.mocked(useShortcuts).mockReturnValue({
      data: {
        layout: "VERTICAL",
        shortcuts: [
          { type: "EXTERNAL", label: "네이버", target: "https://www.naver.com" },
        ],
      },
      isLoading: false,
      isError: false,
    } as never);
    renderCard();

    const link = screen.getByRole("link", { name: "네이버" });
    expect(link).toHaveAttribute("href", "https://www.naver.com");
    expect(link).toHaveAttribute("target", "_blank");
    expect(link).toHaveAttribute("rel", expect.stringContaining("noopener"));
  });

  it("모달에서 메뉴 선택·직접 등록·삭제 후 저장한다", async () => {
    vi.mocked(useShortcuts).mockReturnValue({
      data: { shortcuts: [], layout: "VERTICAL" },
      isLoading: false,
      isError: false,
    } as never);
    renderCard();

    fireEvent.click(screen.getByRole("button", { name: "바로가기 편집" }));
    fireEvent.click(await screen.findByRole("button", { name: "공지사항" }));
    fireEvent.change(screen.getByLabelText("바로가기 이름"), {
      target: { value: "네이버" },
    });
    fireEvent.change(screen.getByLabelText("바로가기 주소"), {
      target: { value: "www.naver.com" },
    });
    fireEvent.click(screen.getByRole("button", { name: "등록" }));
    fireEvent.click(screen.getByRole("button", { name: "계정 정보" }));
    fireEvent.click(screen.getByRole("button", { name: "계정 정보" }));
    expect(screen.queryByRole("button", { name: "포탈 홈" })).toBeNull();
    fireEvent.click(screen.getByRole("button", { name: "저장" }));

    await waitFor(() => expect(mutate).toHaveBeenCalled());
    expect(mutate.mock.calls[0][0]).toEqual({
      shortcuts: [
        { type: "PORTAL", label: "공지사항", target: "/notices" },
        { type: "EXTERNAL", label: "네이버", target: "https://www.naver.com" },
      ],
      layout: "VERTICAL",
    });
  });

  it("배열 버튼으로 가로/세로를 전환해 저장한다", () => {
    vi.mocked(useShortcuts).mockReturnValue({
      data: { shortcuts: null, layout: "VERTICAL" },
      isLoading: false,
      isError: false,
    } as never);
    const { unmount } = renderCard();

    fireEvent.click(screen.getByRole("button", { name: "가로로 나열" }));
    expect(mutate.mock.calls[0][0]).toMatchObject({ layout: "HORIZONTAL" });
    expect(mutate.mock.calls[0][0].shortcuts).toHaveLength(3);
    unmount();

    vi.mocked(useShortcuts).mockReturnValue({
      data: { shortcuts: [], layout: "HORIZONTAL" },
      isLoading: false,
      isError: false,
    } as never);
    renderCard();
    fireEvent.click(screen.getByRole("button", { name: "세로로 나열" }));
    expect(mutate.mock.calls[1][0]).toMatchObject({ layout: "VERTICAL" });
  });

  it("가로 배열에서는 고정 크기 링크에 전체 이름을 툴팁으로 제공한다", () => {
    vi.mocked(useShortcuts).mockReturnValue({
      data: {
        layout: "HORIZONTAL",
        shortcuts: [
          { type: "EXTERNAL", label: "아주아주긴바로가기이름", target: "https://a.com" },
        ],
      },
      isLoading: false,
      isError: false,
    } as never);
    renderCard();

    const link = screen.getByRole("link", { name: "아주아주긴바로가기이름" });
    expect(link).toHaveAttribute("title", "아주아주긴바로가기이름");
    expect(link).toHaveClass("w-[9.5rem]");
  });

  it("편집 모달에 순서 변경 핸들이 있다", async () => {
    vi.mocked(useShortcuts).mockReturnValue({
      data: { shortcuts: null, layout: "VERTICAL" },
      isLoading: false,
      isError: false,
    } as never);
    renderCard();
    fireEvent.click(screen.getByRole("button", { name: "바로가기 편집" }));

    expect(
      await screen.findAllByRole("button", { name: /순서 변경/ }),
    ).toHaveLength(3);
  });

  it("잘못된 주소는 등록하지 않는다", async () => {
    vi.mocked(useShortcuts).mockReturnValue({
      data: { shortcuts: [], layout: "VERTICAL" },
      isLoading: false,
      isError: false,
    } as never);
    renderCard();

    fireEvent.click(screen.getByRole("button", { name: "바로가기 편집" }));
    fireEvent.change(await screen.findByLabelText("바로가기 이름"), {
      target: { value: "나쁜 링크" },
    });
    fireEvent.change(screen.getByLabelText("바로가기 주소"), {
      target: { value: "javascript:alert(1)" },
    });
    fireEvent.click(screen.getByRole("button", { name: "등록" }));

    expect(screen.getByText("등록된 바로가기가 없습니다.")).toBeInTheDocument();
  });
});
