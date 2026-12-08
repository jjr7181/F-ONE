import { useRef, useState } from "react";
import {
  closestCenter,
  DndContext,
  KeyboardSensor,
  PointerSensor,
  useSensor,
  useSensors,
  type DragEndEvent,
} from "@dnd-kit/core";
import {
  arrayMove,
  SortableContext,
  sortableKeyboardCoordinates,
  useSortable,
  verticalListSortingStrategy,
} from "@dnd-kit/sortable";
import { CSS } from "@dnd-kit/utilities";
import { Link } from "react-router-dom";
import { toast } from "sonner";
import {
  Check,
  ExternalLink,
  GripVertical,
  LayoutGrid,
  List,
  Pencil,
  Plus,
  Send,
  X,
} from "lucide-react";
import type { ShortcutItem, ShortcutLayout } from "@/api/me";
import { cn } from "@/lib/utils";
import { ErrorState } from "@/components/common/ErrorState";
import { LoadingSpinner } from "@/components/common/LoadingSpinner";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { useSaveShortcutsMutation, useShortcuts } from "@/hooks/useShortcuts";
import {
  DEFAULT_SHORTCUTS,
  MAX_SHORTCUTS,
  normalizeExternalUrl,
  PORTAL_SHORTCUTS,
} from "@/pages/home/shortcuts";

export function ShortcutsCard() {
  const { data, isLoading, isError, refetch } = useShortcuts();
  const { mutate: save, isPending } = useSaveShortcutsMutation();
  const [editing, setEditing] = useState(false);
  const shortcuts = data?.shortcuts ?? DEFAULT_SHORTCUTS;
  const horizontal = data?.layout === "HORIZONTAL";

  const toggleLayout = () =>
    save(
      { shortcuts, layout: horizontal ? "VERTICAL" : "HORIZONTAL" },
      { onError: () => toast.error("배열 방식을 저장하지 못했습니다.") },
    );

  return (
    <Card>
      <CardHeader className="flex flex-row items-center justify-between space-y-0">
        <div className="flex items-center gap-2">
          <Send className="size-4 text-muted-foreground" />
          <CardTitle className="text-sm font-medium text-muted-foreground">
            바로가기
          </CardTitle>
        </div>
        <div className="flex items-center gap-1">
          <Button
            size="icon-xs"
            variant="ghost"
            aria-label={horizontal ? "세로로 나열" : "가로로 나열"}
            title={horizontal ? "세로로 나열" : "가로로 나열"}
            disabled={!data || isPending}
            onClick={toggleLayout}
          >
            {horizontal ? <List /> : <LayoutGrid />}
          </Button>
          <Button
            size="icon-xs"
            variant="ghost"
            aria-label="바로가기 편집"
            title="바로가기 편집"
            disabled={!data}
            onClick={() => setEditing(true)}
          >
            <Pencil />
          </Button>
        </div>
      </CardHeader>
      <CardContent
        className={cn(
          "min-h-0 flex-1 gap-2 overflow-y-auto",
          horizontal
            ? "flex flex-row flex-wrap content-start"
            : "flex flex-col",
        )}
      >
        {isLoading ? (
          <LoadingSpinner className="justify-start py-0" />
        ) : isError ? (
          <ErrorState
            message="바로가기를 불러오지 못했습니다."
            onRetry={() => refetch()}
          />
        ) : shortcuts.length === 0 ? (
          <p className="text-sm text-muted-foreground">
            등록된 바로가기가 없습니다. 연필 버튼으로 추가해 주세요.
          </p>
        ) : (
          shortcuts.map((item, index) => (
            <Button
              key={`${item.type}:${item.target}:${index}`}
              asChild
              size="sm"
              variant="outline"
              className={cn(
                "justify-between",
                // 1x3 카드 한 줄에 4개가 들어가는 고정 크기(120px)
                horizontal && "w-[9.5rem] shrink-0 px-2",
              )}
            >
              {item.type === "PORTAL" ? (
                <Link to={item.target} title={item.label}>
                  <span className="truncate">{item.label}</span>
                </Link>
              ) : (
                <a
                  href={item.target}
                  target="_blank"
                  rel="noopener noreferrer"
                  title={item.label}
                >
                  <span className="truncate">{item.label}</span>
                  {!horizontal && (
                    <ExternalLink className="size-3.5 shrink-0 text-muted-foreground" />
                  )}
                </a>
              )}
            </Button>
          ))
        )}
      </CardContent>
      {editing && data && (
        <ShortcutEditDialog
          initial={shortcuts}
          layout={data.layout}
          onClose={() => setEditing(false)}
        />
      )}
    </Card>
  );
}

function ShortcutEditDialog({
  initial,
  layout,
  onClose,
}: {
  initial: ShortcutItem[];
  layout: ShortcutLayout;
  onClose: () => void;
}) {
  const { mutate, isPending } = useSaveShortcutsMutation();
  const nextKey = useRef(initial.length);
  const [entries, setEntries] = useState(() =>
    initial.map((item, index) => ({ key: String(index), item })),
  );
  const items = entries.map((entry) => entry.item);
  const sensors = useSensors(
    useSensor(PointerSensor, { activationConstraint: { distance: 4 } }),
    useSensor(KeyboardSensor, {
      coordinateGetter: sortableKeyboardCoordinates,
    }),
  );
  const makeEntry = (item: ShortcutItem) => ({
    key: String(nextKey.current++),
    item,
  });

  const handleDragEnd = ({ active, over }: DragEndEvent) => {
    if (!over || active.id === over.id) return;
    setEntries((current) => {
      const from = current.findIndex((entry) => entry.key === active.id);
      const to = current.findIndex((entry) => entry.key === over.id);
      return from < 0 || to < 0 ? current : arrayMove(current, from, to);
    });
  };
  const [label, setLabel] = useState("");
  const [url, setUrl] = useState("");

  const full = items.length >= MAX_SHORTCUTS;
  const isAdded = (menu: ShortcutItem) =>
    items.some((item) => item.type === "PORTAL" && item.target === menu.target);

  const togglePortal = (menu: ShortcutItem) =>
    setEntries((current) =>
      isAdded(menu)
        ? current.filter(
            ({ item }) =>
              !(item.type === "PORTAL" && item.target === menu.target),
          )
        : full
          ? current
          : [...current, makeEntry(menu)],
    );

  const addExternal = () => {
    const name = label.trim();
    const target = normalizeExternalUrl(url);
    if (!name) {
      toast.error("이름을 입력해 주세요.");
      return;
    }
    if (!target) {
      toast.error("http 또는 https 주소를 올바르게 입력해 주세요.");
      return;
    }
    setEntries((current) => [
      ...current,
      makeEntry({ type: "EXTERNAL", label: name, target }),
    ]);
    setLabel("");
    setUrl("");
  };

  const save = () =>
    mutate(
      { shortcuts: items, layout },
      {
        onSuccess: () => {
          toast.success("바로가기를 저장했습니다.");
          onClose();
        },
        onError: () => toast.error("바로가기를 저장하지 못했습니다."),
      },
    );

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[85vh] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>바로가기 편집</DialogTitle>
          <DialogDescription>
            포탈 메뉴를 선택하거나 이름과 주소를 직접 등록할 수 있습니다.
          </DialogDescription>
        </DialogHeader>

        <section className="space-y-2">
          <h3 className="text-sm font-medium">포탈 서비스 메뉴</h3>
          <div className="flex flex-wrap gap-2">
            {PORTAL_SHORTCUTS.map((menu) => (
              <Button
                key={menu.target}
                size="sm"
                variant={isAdded(menu) ? "secondary" : "outline"}
                aria-pressed={isAdded(menu)}
                disabled={!isAdded(menu) && full}
                onClick={() => togglePortal(menu)}
              >
                {isAdded(menu) && <Check />}
                {menu.label}
              </Button>
            ))}
          </div>
        </section>

        <section className="space-y-2">
          <h3 className="text-sm font-medium">직접 등록</h3>
          <form
            className="flex flex-col gap-2"
            onSubmit={(event) => {
              event.preventDefault();
              addExternal();
            }}
          >
            <Input
              aria-label="바로가기 이름"
              placeholder="이름 (예: 네이버)"
              maxLength={30}
              value={label}
              onChange={(event) => setLabel(event.target.value)}
            />
            <Input
              aria-label="바로가기 주소"
              placeholder="주소 (예: www.naver.com)"
              maxLength={500}
              value={url}
              onChange={(event) => setUrl(event.target.value)}
            />
            <Button type="submit" size="sm" variant="outline" disabled={full}>
              <Plus />
              등록
            </Button>
          </form>
        </section>

        <section className="space-y-2">
          <h3 className="text-sm font-medium">
            등록된 바로가기 ({items.length})
          </h3>
          {items.length === 0 ? (
            <p className="text-sm text-muted-foreground">
              등록된 바로가기가 없습니다.
            </p>
          ) : (
            <DndContext
              sensors={sensors}
              collisionDetection={closestCenter}
              onDragEnd={handleDragEnd}
            >
              <SortableContext
                items={entries.map((entry) => entry.key)}
                strategy={verticalListSortingStrategy}
              >
                <ul
                  aria-label="등록된 바로가기 목록"
                  className="max-h-48 space-y-1 overflow-y-auto"
                >
                  {entries.map((entry) => (
                    <SortableShortcutRow
                      key={entry.key}
                      id={entry.key}
                      item={entry.item}
                      onRemove={() =>
                        setEntries((current) =>
                          current.filter(({ key }) => key !== entry.key),
                        )
                      }
                    />
                  ))}
                </ul>
              </SortableContext>
            </DndContext>
          )}
        </section>

        <DialogFooter>
          <Button variant="outline" onClick={onClose} disabled={isPending}>
            취소
          </Button>
          <Button onClick={save} disabled={isPending}>
            저장
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}

function SortableShortcutRow({
  id,
  item,
  onRemove,
}: {
  id: string;
  item: ShortcutItem;
  onRemove: () => void;
}) {
  const {
    attributes,
    listeners,
    setNodeRef,
    transform,
    transition,
    isDragging,
  } = useSortable({ id });

  return (
    <li
      ref={setNodeRef}
      style={{ transform: CSS.Transform.toString(transform), transition }}
      className={cn(
        "flex items-center gap-2 rounded-md bg-muted/50 px-2 py-1 text-sm",
        isDragging && "relative z-10 shadow-md",
      )}
    >
      <button
        type="button"
        aria-label={`${item.label} 순서 변경`}
        title="드래그하여 순서 변경"
        className="cursor-grab touch-none text-muted-foreground active:cursor-grabbing"
        {...attributes}
        {...listeners}
      >
        <GripVertical className="size-4" />
      </button>
      <span className="min-w-0 flex-1">
        <span className="block truncate">{item.label}</span>
        <span className="block truncate text-xs text-muted-foreground">
          {item.target}
        </span>
      </span>
      <Button
        size="icon-xs"
        variant="ghost"
        aria-label={`${item.label} 삭제`}
        onClick={onRemove}
      >
        <X />
      </Button>
    </li>
  );
}
