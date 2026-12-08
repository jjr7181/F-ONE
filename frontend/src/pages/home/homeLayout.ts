import type { ReactNode } from "react";

// 세로 칸 x 가로 칸. 위젯의 기본 크기이며, 사용자가 편집 모드에서 1칸 단위로 바꿀 수 있다.
// 새 위젯을 추가할 때는 아래 크기 중 하나를 사용자에게 확인한 뒤 정한다.
export type WidgetSize = "2x3" | "1x2" | "1x3" | "2x2" | "1x1" | "2x4" | "1x6";

const SIZES: Record<WidgetSize, { rows: number; cols: number }> = {
  "2x3": { rows: 2, cols: 3 },
  "1x2": { rows: 1, cols: 2 },
  "1x3": { rows: 1, cols: 3 },
  "2x2": { rows: 2, cols: 2 },
  "1x1": { rows: 1, cols: 1 },
  "2x4": { rows: 2, cols: 4 },
  "1x6": { rows: 1, cols: 6 },
};

export interface Cell {
  row: number;
  col: number;
}

export interface HomeWidget {
  id: string;
  title: string;
  size: WidgetSize;
  defaultPosition: Cell;
  node: ReactNode;
}

export const MAX_ROWS = 6;
export const MAX_COLS = 6; // 저장 가능한 최대 가로 칸
export const DEFAULT_EDIT_COLS = 6; // 편집 시 기본으로 보이는 가로 칸
export const EDIT_COLS = 9; // 편집 중에는 가로 제한 없이 옮길 수 있도록 넓게 보여준다
export const ROW_HEIGHT = 220;
export const GAP = 16;

export interface Placement extends Cell {
  rows: number;
  cols: number;
}

export type Positions = Record<string, Placement>;

export interface SavedPlacement {
  widgetId: string;
  row: number;
  col: number;
  rows?: number;
  cols?: number;
}

export const span = (widget: HomeWidget) => SIZES[widget.size];

export function overlaps(a: Placement, b: Placement) {
  return (
    a.row < b.row + b.rows &&
    b.row < a.row + a.rows &&
    a.col < b.col + b.cols &&
    b.col < a.col + a.cols
  );
}

export function findFreeCell(
  widget: HomeWidget,
  placed: Placement[],
): Placement | null {
  const { rows, cols } = span(widget);
  for (let row = 0; row + rows <= MAX_ROWS; row++) {
    for (let col = 0; col + cols <= MAX_COLS; col++) {
      const candidate = { row, col, rows, cols };
      if (!placed.some((other) => overlaps(candidate, other))) {
        return candidate;
      }
    }
  }
  return null;
}

// 저장된 배치가 없으면(null/undefined) 모든 위젯을 기본 위치에 둔다.
// 저장된 배치가 있으면(빈 목록 포함) 저장된 위젯만 표시하고, 나머지는 숨긴 것으로 본다.
export function resolvePositions(
  widgets: HomeWidget[],
  saved: SavedPlacement[] | null | undefined,
): Positions {
  const result: Positions = {};
  const placed: Placement[] = [];
  const byId = new Map(widgets.map((widget) => [widget.id, widget]));
  for (const item of saved ?? []) {
    const widget = byId.get(item.widgetId);
    if (widget && !result[item.widgetId]) {
      const size = span(widget);
      result[item.widgetId] = {
        row: item.row,
        col: item.col,
        rows: item.rows ?? size.rows,
        cols: item.cols ?? size.cols,
      };
      placed.push(result[item.widgetId]);
    }
  }
  if (saved) return result;
  for (const widget of widgets) {
    if (result[widget.id]) continue;
    const size = span(widget);
    const preferred = { ...widget.defaultPosition, ...size };
    const free = placed.some((other) => overlaps(preferred, other))
      ? (findFreeCell(widget, placed) ?? preferred)
      : preferred;
    result[widget.id] = free;
    placed.push(free);
  }
  return result;
}

export function defaultPositions(widgets: HomeWidget[]): Positions {
  return resolvePositions(widgets, undefined);
}

export function exceedsMaxWidth(positions: Positions) {
  return Object.values(positions).some(
    (placement) => placement.col + placement.cols > MAX_COLS,
  );
}

function fits(candidate: Placement, settled: Placement[]) {
  return (
    candidate.col >= 0 &&
    candidate.col + candidate.cols <= MAX_COLS &&
    candidate.row + candidate.rows <= MAX_ROWS &&
    !settled.some((other) => overlaps(candidate, other))
  );
}

// 밀려난 카드의 새 자리. 같은 행에서 오른쪽 → 왼쪽, 그래도 안 되면 같은 열에서 아래로 찾는다(모두 6칸 안).
function findPushedSpot(card: Placement, settled: Placement[]) {
  const candidates: Placement[] = [];
  for (let col = card.col + 1; col + card.cols <= MAX_COLS; col++) {
    candidates.push({ ...card, col });
  }
  for (let col = card.col - 1; col >= 0; col--) {
    candidates.push({ ...card, col });
  }
  for (let row = card.row + 1; row + card.rows <= MAX_ROWS; row++) {
    candidates.push({ ...card, row });
  }
  return candidates.find((candidate) => fits(candidate, settled)) ?? null;
}

// 놓은 카드가 자리를 차지하고, 겹치는 카드들은 위쪽·왼쪽 카드부터 차례로 밀려난다.
// 밀 공간이 없으면 null.
export function placeWithPush(
  positions: Positions,
  id: string,
  target: Placement,
): Positions | null {
  const result: Positions = { [id]: target };
  const settled: Placement[] = [target];
  const others = Object.entries(positions)
    .filter(([key]) => key !== id)
    .sort(([, a], [, b]) => a.row - b.row || a.col - b.col);
  for (const [key, card] of others) {
    const placement = settled.some((other) => overlaps(card, other))
      ? findPushedSpot(card, settled)
      : card;
    if (!placement) return null;
    result[key] = placement;
    settled.push(placement);
  }
  return result;
}
