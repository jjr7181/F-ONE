import { fireEvent, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";
import {
  useHomeLayout,
  useSaveHomeLayoutMutation,
} from "@/hooks/useHomeLayout";
import { HomeWidgetGrid } from "@/pages/home/HomeWidgetGrid";
import {
  exceedsMaxWidth,
  placeWithPush,
  resolvePositions,
  type HomeWidget,
} from "@/pages/home/homeLayout";

vi.mock("@/hooks/useHomeLayout", () => ({
  useHomeLayout: vi.fn(),
  useSaveHomeLayoutMutation: vi.fn(),
}));
vi.mock("sonner", () => ({ toast: { success: vi.fn(), error: vi.fn() } }));

const widgets: HomeWidget[] = [
  {
    id: "a",
    title: "위젯a",
    size: "1x2",
    defaultPosition: { row: 0, col: 0 },
    node: <div>내용 a</div>,
  },
  {
    id: "b",
    title: "위젯b",
    size: "1x3",
    defaultPosition: { row: 0, col: 2 },
    node: <div>내용 b</div>,
  },
  {
    id: "c",
    title: "위젯c",
    size: "2x3",
    defaultPosition: { row: 1, col: 0 },
    node: <div>내용 c</div>,
  },
];

const renderGrid = () =>
  render(<HomeWidgetGrid title="제목" description="설명" widgets={widgets} />);

const renderedOrder = () =>
  screen.getAllByText(/^내용 /).map((element) => element.textContent);

describe("HomeWidgetGrid", () => {
  const mutate = vi.fn();

  beforeEach(() => {
    mutate.mockReset();
    vi.mocked(useSaveHomeLayoutMutation).mockReturnValue({
      mutate,
      isPending: false,
    } as never);
    vi.mocked(useHomeLayout).mockReturnValue({ data: undefined } as never);
  });

  it("저장된 위치 순(행, 열)으로 표시한다", () => {
    vi.mocked(useHomeLayout).mockReturnValue({
      data: {
        positions: [
          { widgetId: "c", row: 0, col: 0 },
          { widgetId: "a", row: 3, col: 0 },
          { widgetId: "b", row: 3, col: 3 },
        ],
      },
    } as never);
    renderGrid();
    expect(renderedOrder()).toEqual(["내용 c", "내용 a", "내용 b"]);
  });

  it("저장된 배치에 없는 위젯은 숨기고, 빈 목록이면 안내를 보여준다", () => {
    vi.mocked(useHomeLayout).mockReturnValue({
      data: { positions: [{ widgetId: "a", row: 0, col: 0 }] },
    } as never);
    const { unmount } = renderGrid();
    expect(renderedOrder()).toEqual(["내용 a"]);
    unmount();
    vi.mocked(useHomeLayout).mockReturnValue({
      data: { positions: [] },
    } as never);
    renderGrid();
    expect(screen.queryByText(/^내용 /)).toBeNull();
    expect(screen.getByText(/표시할 위젯이 없습니다/)).toBeTruthy();
  });

  it("편집 중 위젯을 삭제하고 추가한 뒤 저장한다", async () => {
    vi.mocked(useHomeLayout).mockReturnValue({
      data: { positions: null },
    } as never);
    renderGrid();
    await userEvent.click(screen.getByRole("button", { name: "화면 편집" }));
    await userEvent.click(
      screen.getByRole("button", { name: "위젯b 위젯 삭제" }),
    );
    expect(screen.queryByText("내용 b")).toBeNull();
    await userEvent.click(screen.getByRole("button", { name: "편집 완료" }));
    expect(
      mutate.mock.calls[0][0].map((p: { widgetId: string }) => p.widgetId),
    ).toEqual(["a", "c"]);

    mutate.mockReset();
    await userEvent.click(screen.getByRole("button", { name: "위젯 추가" }));
    await userEvent.click(screen.getByRole("button", { name: "위젯b" }));
    expect(screen.getByText("내용 b")).toBeTruthy();
    expect(screen.getByText("추가할 위젯이 없습니다.")).toBeTruthy();
    await userEvent.keyboard("{Escape}");
    await userEvent.click(screen.getByRole("button", { name: "편집 완료" }));
    expect(
      mutate.mock.calls[0][0].map((p: { widgetId: string }) => p.widgetId),
    ).toEqual(["a", "b", "c"]);
  });

  it("삭제한 위젯은 기본 배치로 초기화하면 복원된다", async () => {
    vi.mocked(useHomeLayout).mockReturnValue({
      data: { positions: [{ widgetId: "a", row: 0, col: 0 }] },
    } as never);
    renderGrid();
    await userEvent.click(screen.getByRole("button", { name: "화면 편집" }));
    await userEvent.click(
      screen.getByRole("button", { name: "기본 배치로 초기화" }),
    );
    expect(screen.getAllByText(/^내용 /)).toHaveLength(3);
  });

  it("편집 버튼을 누르기 전에는 이동할 수 없다", async () => {
    renderGrid();
    expect(screen.queryByLabelText(/위젯 이동/)).toBeNull();
    await userEvent.click(screen.getByRole("button", { name: "화면 편집" }));
    expect(screen.getAllByLabelText(/위젯 이동/)).toHaveLength(3);
    await userEvent.click(screen.getByRole("button", { name: "편집 취소" }));
    expect(screen.queryByLabelText(/위젯 이동/)).toBeNull();
  });

  it("변경 없이 완료하면 서버에 저장하지 않는다", async () => {
    renderGrid();
    await userEvent.click(screen.getByRole("button", { name: "화면 편집" }));
    await userEvent.click(screen.getByRole("button", { name: "편집 완료" }));
    expect(mutate).not.toHaveBeenCalled();
  });

  it("기본 배치로 초기화한 뒤 완료하면 기본 위치를 저장한다", async () => {
    vi.mocked(useHomeLayout).mockReturnValue({
      data: {
        positions: [
          { widgetId: "a", row: 4, col: 0 },
          { widgetId: "b", row: 4, col: 3 },
          { widgetId: "c", row: 0, col: 0 },
        ],
      },
    } as never);
    renderGrid();
    await userEvent.click(screen.getByRole("button", { name: "화면 편집" }));
    await userEvent.click(
      screen.getByRole("button", { name: "기본 배치로 초기화" }),
    );
    await userEvent.click(screen.getByRole("button", { name: "편집 완료" }));
    expect(mutate).toHaveBeenCalledWith(
      [
        { widgetId: "a", row: 0, col: 0, rows: 1, cols: 2 },
        { widgetId: "b", row: 0, col: 2, rows: 1, cols: 3 },
        { widgetId: "c", row: 1, col: 0, rows: 2, cols: 3 },
      ],
      expect.anything(),
    );
  });

  it("편집 중에만 크기 조절 핸들이 보이고, 드래그한 크기를 저장한다", async () => {
    vi.mocked(useHomeLayout).mockReturnValue({
      data: {
        positions: [
          { widgetId: "a", row: 0, col: 0 },
          { widgetId: "b", row: 0, col: 3 },
          { widgetId: "c", row: 3, col: 0 },
        ],
      },
    } as never);
    renderGrid();
    expect(screen.queryAllByRole("separator")).toHaveLength(0);
    await userEvent.click(screen.getByRole("button", { name: "화면 편집" }));
    expect(screen.getAllByRole("separator")).toHaveLength(9);

    // 테스트 환경에서는 칸 너비가 0이므로 가로 1칸은 GAP(16px), 세로 1칸은 236px이다.
    const handle = screen.getAllByLabelText("세로 크기 조절")[0];
    fireEvent.pointerDown(handle, { clientX: 0, clientY: 0, pointerId: 1 });
    fireEvent.pointerMove(handle, { clientX: 0, clientY: 236, pointerId: 1 });
    fireEvent.pointerUp(handle, { pointerId: 1 });
    await userEvent.click(screen.getByRole("button", { name: "편집 완료" }));
    expect(mutate).toHaveBeenCalledWith(
      expect.arrayContaining([
        { widgetId: "a", row: 0, col: 0, rows: 2, cols: 2 },
      ]),
      expect.anything(),
    );
  });

  it("가로 6칸 초과 여부와 겹침 없는 기본 배치를 계산한다", () => {
    const defaults = resolvePositions(widgets, undefined);
    expect(exceedsMaxWidth(defaults)).toBe(false);
    expect(exceedsMaxWidth({ ...defaults, b: { ...defaults.b, col: 4 } })).toBe(
      true,
    );
    expect(exceedsMaxWidth({ ...defaults, b: { ...defaults.b, col: 3 } })).toBe(
      false,
    );
  });

  describe("placeWithPush", () => {
    const at = (row: number, col: number, rows: number, cols: number) => ({
      row,
      col,
      rows,
      cols,
    });

    it("겹친 카드를 오른쪽으로 먼저 민다", () => {
      const result = placeWithPush(
        { a: at(0, 4, 1, 2), b: at(1, 0, 1, 2) },
        "a",
        at(1, 0, 1, 2),
      );
      expect(result).toEqual({ a: at(1, 0, 1, 2), b: at(1, 2, 1, 2) });
    });

    it("오른쪽이 안 되면 왼쪽, 그다음 아래로 민다", () => {
      const left = placeWithPush(
        { a: at(0, 0, 1, 2), b: at(1, 4, 1, 2) },
        "a",
        at(1, 3, 1, 3),
      );
      expect(left?.b).toEqual(at(1, 1, 1, 2)); // 놓은 카드(열 3~5)와 안 겹치는 가장 가까운 왼쪽
      const down = placeWithPush(
        { a: at(0, 0, 1, 2), b: at(1, 0, 1, 6) },
        "a",
        at(1, 0, 1, 2),
      );
      expect(down?.b).toEqual(at(2, 0, 1, 6));
    });

    it("밀려난 카드가 또 겹치면 연쇄로 민다", () => {
      const result = placeWithPush(
        { a: at(0, 0, 1, 2), b: at(1, 0, 1, 2), c: at(1, 2, 1, 2) },
        "a",
        at(1, 0, 1, 2),
      );
      expect(result).toEqual({
        a: at(1, 0, 1, 2),
        b: at(1, 2, 1, 2),
        c: at(1, 4, 1, 2),
      });
    });

    it("밀 공간이 없으면 null을 돌려준다", () => {
      const full = {
        a: at(0, 0, 1, 1),
        b: at(5, 0, 1, 6),
      };
      expect(placeWithPush(full, "a", at(5, 0, 1, 1))).toBeNull();
    });
  });
});
