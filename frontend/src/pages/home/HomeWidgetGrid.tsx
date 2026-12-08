import { useEffect, useRef, useState, type ReactNode } from "react";
import { toast } from "sonner";
import { Check, Minus, Pencil, Plus, RotateCcw, X } from "lucide-react";
import {
  DndContext,
  KeyboardSensor,
  PointerSensor,
  useDraggable,
  useSensor,
  useSensors,
  type DragEndEvent,
  type DragMoveEvent,
} from "@dnd-kit/core";
import { CSS } from "@dnd-kit/utilities";
import {
  useHomeLayout,
  useSaveHomeLayoutMutation,
} from "@/hooks/useHomeLayout";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { cn } from "@/lib/utils";
import {
  DEFAULT_EDIT_COLS,
  EDIT_COLS,
  GAP,
  MAX_COLS,
  MAX_ROWS,
  ROW_HEIGHT,
  defaultPositions,
  exceedsMaxWidth,
  findFreeCell,
  placeWithPush,
  resolvePositions,
  type HomeWidget,
  type Placement,
  type Positions,
} from "@/pages/home/homeLayout";

type ResizeAxis = "right" | "bottom" | "corner";

function ResizeHandle({
  axis,
  placement,
  cellWidth,
  onResizeStart,
  onResize,
}: {
  axis: ResizeAxis;
  placement: Placement;
  cellWidth: number;
  onResizeStart: () => void;
  onResize: (rows: number, cols: number) => void;
}) {
  const start = useRef<{ x: number; y: number; p: Placement } | null>(null);

  const label = { right: "가로", bottom: "세로", corner: "가로·세로" }[axis];

  return (
    <div
      role="separator"
      aria-label={`${label} 크기 조절`}
      className={cn(
        "group/handle pointer-events-auto absolute z-10 flex touch-none items-center justify-center",
        axis === "right" && "top-3 -right-2 bottom-3 w-4 cursor-ew-resize",
        axis === "bottom" && "-bottom-2 left-3 right-3 h-4 cursor-ns-resize",
        axis === "corner" && "right-0 bottom-0 size-6 cursor-nwse-resize",
      )}
      // 카드 이동(드래그)이 함께 시작되지 않도록 이벤트를 막는다.
      onPointerDown={(event) => {
        event.stopPropagation();
        event.currentTarget.setPointerCapture?.(event.pointerId);
        start.current = { x: event.clientX, y: event.clientY, p: placement };
        onResizeStart();
      }}
      onPointerMove={(event) => {
        const origin = start.current;
        if (!origin) return;
        const dCols =
          axis === "bottom"
            ? 0
            : Math.round((event.clientX - origin.x) / (cellWidth + GAP));
        const dRows =
          axis === "right"
            ? 0
            : Math.round((event.clientY - origin.y) / (ROW_HEIGHT + GAP));
        onResize(origin.p.rows + dRows, origin.p.cols + dCols);
      }}
      onPointerUp={() => {
        start.current = null;
      }}
      onPointerCancel={() => {
        start.current = null;
      }}
    >
      {axis === "corner" && (
        <span className="absolute -right-0.5 -bottom-0.5 size-5 rounded-br-xl border-r-4 border-b-4 border-[color-mix(in_oklab,var(--muted-foreground)_70%,var(--card))] transition-colors group-hover/handle:border-muted-foreground" />
      )}
    </div>
  );
}

function DraggableWidget({
  widget,
  cell,
  editing,
  cellWidth,
  onResizeStart,
  onResize,
  onRemove,
}: {
  widget: HomeWidget;
  cell: Placement;
  editing: boolean;
  cellWidth: number;
  onResizeStart: () => void;
  onResize: (rows: number, cols: number) => void;
  onRemove: () => void;
}) {
  const { attributes, listeners, setNodeRef, transform, isDragging } =
    useDraggable({ id: widget.id, disabled: !editing });
  const { rows, cols } = cell;

  return (
    <div
      ref={setNodeRef}
      style={
        {
          "--r": `${cell.row + 1} / span ${rows}`,
          "--c": `${cell.col + 1} / span ${cols}`,
          "--h": `${rows * ROW_HEIGHT + (rows - 1) * GAP}px`,
          transform: CSS.Translate.toString(transform),
        } as React.CSSProperties
      }
      className={cn(
        "relative h-[var(--h)] lg:h-auto lg:[grid-column:var(--c)] lg:[grid-row:var(--r)]",
        editing &&
          "cursor-grab touch-none rounded-xl outline-2 outline-dashed outline-primary/40 active:cursor-grabbing",
        isDragging && "z-20 opacity-80 shadow-lg",
      )}
      {...(editing
        ? {
            ...attributes,
            ...listeners,
            "aria-label": `${widget.title} 위젯 이동`,
          }
        : {})}
    >
      <div
        className={cn(
          "h-full [&>*]:h-full [&>*]:min-h-0 [&>*]:overflow-hidden",
          editing && "pointer-events-none select-none",
        )}
      >
        {widget.node}
      </div>
      {editing && (
        <>
          <Button
            size="icon-xs"
            variant="secondary"
            aria-label={`${widget.title} 위젯 삭제`}
            title="위젯 삭제"
            className="absolute -top-2 -left-2 z-30 size-6 rounded-full border-2 border-background bg-muted-foreground/70 text-background shadow-md hover:bg-muted-foreground"
            // 카드 이동(드래그)이 함께 시작되지 않도록 이벤트를 막는다.
            onPointerDown={(event) => event.stopPropagation()}
            onClick={onRemove}
          >
            <Minus strokeWidth={3} />
          </Button>
          {(["right", "bottom", "corner"] as const).map((axis) => (
            <ResizeHandle
              key={axis}
              axis={axis}
              placement={cell}
              cellWidth={cellWidth}
              onResizeStart={onResizeStart}
              onResize={onResize}
            />
          ))}
        </>
      )}
    </div>
  );
}

export function HomeWidgetGrid({
  title,
  description,
  widgets,
}: {
  title: ReactNode;
  description: ReactNode;
  widgets: HomeWidget[];
}) {
  const { data: layout } = useHomeLayout();
  const { mutate: saveLayout, isPending } = useSaveHomeLayoutMutation();
  const [editing, setEditing] = useState(false);
  const [draft, setDraft] = useState<Positions | null>(null);
  const [cellWidth, setCellWidth] = useState(0);
  const [dragCols, setDragCols] = useState(0);
  const [addOpen, setAddOpen] = useState(false);
  // 크기 조절을 시작한 시점의 배치. 줄였다 늘려도 밀린 카드가 누적되지 않도록 항상 여기서 다시 계산한다.
  const resizeBase = useRef<Positions | null>(null);
  const gridRef = useRef<HTMLDivElement>(null);
  const scrollRef = useRef<HTMLDivElement>(null);

  const saved = resolvePositions(widgets, layout?.positions);
  const positions = draft ?? saved;
  const byId = new Map(widgets.map((widget) => [widget.id, widget]));
  const visible = widgets.filter((widget) => positions[widget.id]);
  const hidden = widgets.filter((widget) => !positions[widget.id]);

  useEffect(() => {
    const element = gridRef.current;
    if (!element || typeof ResizeObserver === "undefined") return;
    const measure = () =>
      setCellWidth(
        Math.max((element.clientWidth - GAP * (MAX_COLS - 1)) / MAX_COLS, 40),
      );
    measure();
    const observer = new ResizeObserver(measure);
    observer.observe(element);
    return () => observer.disconnect();
  }, []);

  // 편집을 켤 때마다 맨 위·맨 왼쪽에서 시작한다.
  useEffect(() => {
    if (!editing) return;
    const container = scrollRef.current;
    if (!container) return;
    container.scrollLeft = 0;
    // 화면 스크롤은 레이아웃의 main 영역에서 일어난다.
    const page = container.closest("main");
    if (page) page.scrollTop = 0;
  }, [editing]);

  const sensors = useSensors(
    useSensor(PointerSensor, { activationConstraint: { distance: 5 } }),
    useSensor(KeyboardSensor, {
      coordinateGetter: (event, { currentCoordinates }) => {
        const dx = cellWidth + GAP;
        const dy = ROW_HEIGHT + GAP;
        const moves: Record<string, [number, number]> = {
          ArrowLeft: [-dx, 0],
          ArrowRight: [dx, 0],
          ArrowUp: [0, -dy],
          ArrowDown: [0, dy],
        };
        const move = moves[event.code];
        if (!move) return undefined;
        event.preventDefault();
        return {
          x: currentCoordinates.x + move[0],
          y: currentCoordinates.y + move[1],
        };
      },
    }),
  );

  // 드래그 중인 카드가 붉은 영역으로 들어가면 그 오른쪽 끝까지 편집 영역을 늘린다.
  const handleDragMove = ({ active, delta }: DragMoveEvent) => {
    const widget = byId.get(String(active.id));
    const current = positions[String(active.id)];
    if (!widget || !current) return;
    const col = current.col + Math.round(delta.x / (cellWidth + GAP));
    setDragCols(col + current.cols);
  };

  const handleDragEnd = ({ active, delta }: DragEndEvent) => {
    setDragCols(0);
    const id = String(active.id);
    const widget = byId.get(id);
    const current = positions[id];
    if (!widget || !current) return;
    const { rows, cols } = current;
    const next = {
      ...current,
      row: current.row + Math.round(delta.y / (ROW_HEIGHT + GAP)),
      col: current.col + Math.round(delta.x / (cellWidth + GAP)),
    };
    if (
      next.row < 0 ||
      next.col < 0 ||
      next.row + rows > MAX_ROWS ||
      next.col + cols > EDIT_COLS
    ) {
      toast.error("허용 범위 내에서 이동 바랍니다.");
      return;
    }
    const pushed = placeWithPush(positions, id, next);
    if (!pushed) {
      toast.error(
        "다른 카드를 밀어낼 공간이 없어 이동할 수 없습니다. 빈 공간을 확보한 뒤 다시 시도해 주세요.",
      );
      return;
    }
    setDraft(pushed);
  };

  // 드래그로 크기를 바꾼다. 겹치는 카드는 밀려나고, 밀 공간이 없으면 마지막 유효 상태를 유지한다.
  const handleResize = (id: string, rows: number, cols: number) => {
    const base = resizeBase.current ?? positions;
    const current = base[id];
    if (!current) return;
    const next = {
      ...current,
      rows: Math.min(Math.max(rows, 1), MAX_ROWS - current.row),
      cols: Math.min(Math.max(cols, 1), EDIT_COLS - current.col),
    };
    const pushed = placeWithPush(base, id, next);
    if (!pushed) {
      toast.error("다른 카드를 밀어낼 공간이 없어 더 키울 수 없습니다.", {
        id: "home-resize-blocked",
      });
      return;
    }
    setDraft(pushed);
  };

  const finishEditing = () => {
    if (draft === null) {
      setEditing(false);
      return;
    }
    if (exceedsMaxWidth(draft)) {
      toast.error(`카드가 허용 범위를 초과했습니다.`);
      return;
    }
    saveLayout(
      visible.map((widget) => ({
        widgetId: widget.id,
        row: draft[widget.id].row,
        col: draft[widget.id].col,
        rows: draft[widget.id].rows,
        cols: draft[widget.id].cols,
      })),
      {
        onSuccess: () => {
          setDraft(null);
          setEditing(false);
          toast.success("화면 배치를 저장했습니다.");
        },
        onError: () => toast.error("화면 배치 저장에 실패했습니다."),
      },
    );
  };

  const removeWidget = (id: string) => {
    setDraft(
      Object.fromEntries(
        Object.entries(positions).filter(([key]) => key !== id),
      ),
    );
  };

  const addWidget = (widget: HomeWidget) => {
    const free = findFreeCell(widget, Object.values(positions));
    if (!free) {
      toast.error(
        "빈 공간이 없어 위젯을 추가할 수 없습니다. 다른 위젯을 줄이거나 삭제해 주세요.",
      );
      return;
    }
    setDraft({ ...positions, [widget.id]: free });
  };

  const cancelEditing = () => {
    setDraft(null);
    setEditing(false);
  };

  const usedRows = Math.max(
    1,
    ...visible.map(
      (widget) => positions[widget.id].row + positions[widget.id].rows,
    ),
  );
  const editCols = Math.min(
    EDIT_COLS,
    Math.max(
      DEFAULT_EDIT_COLS,
      dragCols,
      ...visible.map(
        (widget) => positions[widget.id].col + positions[widget.id].cols,
      ),
    ),
  );
  const columns = editing
    ? `repeat(${editCols}, ${cellWidth}px)`
    : `repeat(${MAX_COLS}, minmax(0, 1fr))`;
  const ordered = [...visible].sort(
    (a, b) =>
      positions[a.id].row - positions[b.id].row ||
      positions[a.id].col - positions[b.id].col,
  );

  return (
    <div className="flex flex-col gap-6">
      <div className="flex flex-col gap-1">
        {title}
        <div className="flex items-center justify-between gap-4">
          {description}
          <div className="-my-1 hidden shrink-0 gap-1 lg:flex">
            {editing ? (
              <>
                <Button
                  size="icon-sm"
                  variant="ghost"
                  aria-label="위젯 추가"
                  title="위젯 추가"
                  onClick={() => setAddOpen(true)}
                >
                  <Plus />
                </Button>
                <Button
                  size="icon-sm"
                  variant="ghost"
                  aria-label="편집 완료"
                  title="완료"
                  onClick={finishEditing}
                  disabled={isPending}
                >
                  <Check />
                </Button>
                <Button
                  size="icon-sm"
                  variant="ghost"
                  aria-label="편집 취소"
                  title="취소"
                  onClick={cancelEditing}
                >
                  <X />
                </Button>
                <Button
                  size="icon-sm"
                  variant="ghost"
                  aria-label="기본 배치로 초기화"
                  title="기본 배치로 초기화"
                  onClick={() => setDraft(defaultPositions(widgets))}
                >
                  <RotateCcw />
                </Button>
              </>
            ) : (
              <Button
                size="icon-sm"
                variant="ghost"
                aria-label="화면 편집"
                title="화면 편집"
                className="text-muted-foreground/50 hover:text-foreground"
                onClick={() => setEditing(true)}
              >
                <Pencil />
              </Button>
            )}
          </div>
        </div>
      </div>
      <DndContext
        sensors={sensors}
        onDragMove={handleDragMove}
        onDragEnd={handleDragEnd}
        onDragCancel={() => setDragCols(0)}
      >
        <div
          ref={scrollRef}
          className={cn("-m-1 p-1", editing && "-m-3 overflow-x-auto p-3")}
        >
          <div
            ref={gridRef}
            className="relative grid grid-cols-1 gap-4 lg:[grid-auto-rows:220px] lg:[grid-template-columns:var(--cols)] lg:[grid-template-rows:var(--rows)]"
            style={
              {
                "--cols": columns,
                "--rows": `repeat(${editing ? MAX_ROWS : usedRows}, ${ROW_HEIGHT}px)`,
              } as React.CSSProperties
            }
          >
            {editing && (
              <>
                <div
                  aria-hidden
                  style={{
                    gridRow: `1 / ${MAX_ROWS + 1}`,
                    gridColumn: `1 / ${MAX_COLS + 1}`,
                  }}
                  className="hidden rounded-xl border border-dashed border-border/60 lg:block"
                />
                {editCols > MAX_COLS && (
                  <div
                    aria-hidden
                    style={{
                      gridRow: `1 / ${MAX_ROWS + 1}`,
                      gridColumn: `${MAX_COLS + 1} / ${editCols + 1}`,
                    }}
                    className="hidden rounded-xl border border-dashed border-muted-foreground/30 bg-muted/60 lg:block"
                  />
                )}
              </>
            )}
            {ordered.map((widget) => (
              <DraggableWidget
                key={widget.id}
                widget={widget}
                cell={positions[widget.id]}
                editing={editing}
                cellWidth={cellWidth}
                onResizeStart={() => {
                  resizeBase.current = positions;
                }}
                onResize={(rows, cols) => handleResize(widget.id, rows, cols)}
                onRemove={() => removeWidget(widget.id)}
              />
            ))}
            {visible.length === 0 && (
              <p className="col-span-full py-12 text-center text-sm text-muted-foreground">
                표시할 위젯이 없습니다. 화면 편집에서 위젯을 추가해 주세요.
              </p>
            )}
          </div>
        </div>
      </DndContext>
      <Dialog open={addOpen} onOpenChange={setAddOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>위젯 추가</DialogTitle>
            <DialogDescription>
              추가할 위젯을 선택하면 빈 공간에 배치됩니다.
            </DialogDescription>
          </DialogHeader>
          {hidden.length === 0 && (
            <p className="py-6 text-center text-sm text-muted-foreground">
              추가할 위젯이 없습니다.
            </p>
          )}
          <ul className="flex flex-col gap-2">
            {hidden.map((widget) => (
              <li key={widget.id}>
                <Button
                  variant="outline"
                  className="w-full justify-start"
                  onClick={() => addWidget(widget)}
                >
                  {widget.title}
                </Button>
              </li>
            ))}
          </ul>
        </DialogContent>
      </Dialog>
    </div>
  );
}
