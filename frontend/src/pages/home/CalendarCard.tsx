import { useMemo, useState } from "react";
import { CalendarDays, ChevronLeft, ChevronRight } from "lucide-react";
import { holidaysOf, key, monthCells } from "@/pages/home/calendarUtils";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { cn } from "@/lib/utils";

const DAYS = ["일", "월", "화", "수", "목", "금", "토"];
export function CalendarCard() {
  const today = new Date();
  const [view, setView] = useState({
    year: today.getFullYear(),
    month: today.getMonth(),
  });
  const [selected, setSelected] = useState<string | null>(null);

  const holidays = useMemo(() => holidaysOf(view.year), [view.year]);
  const cells = monthCells(view.year, view.month);
  const todayKey = key(today.getFullYear(), today.getMonth(), today.getDate());
  const selectedHoliday = selected ? holidays.get(selected) : undefined;

  const move = (offset: number) =>
    setView(({ year, month }) => {
      const next = new Date(year, month + offset, 1);
      return { year: next.getFullYear(), month: next.getMonth() };
    });

  return (
    <Card>
      <CardHeader className="flex flex-row items-center gap-2 space-y-0">
        <CalendarDays className="size-4 text-muted-foreground" />
        <CardTitle className="text-sm font-medium text-muted-foreground">
          달력
        </CardTitle>
        <div className="ml-auto flex items-center gap-1">
          <Button
            size="sm"
            variant="ghost"
            className="h-7 px-2 text-xs"
            onClick={() =>
              setView({ year: today.getFullYear(), month: today.getMonth() })
            }
          >
            오늘
          </Button>
          <Button
            size="icon-sm"
            variant="ghost"
            aria-label="이전 달"
            onClick={() => move(-1)}
          >
            <ChevronLeft />
          </Button>
          <span className="min-w-24 text-center text-sm font-medium">
            {view.year}년 {view.month + 1}월
          </span>
          <Button
            size="icon-sm"
            variant="ghost"
            aria-label="다음 달"
            onClick={() => move(1)}
          >
            <ChevronRight />
          </Button>
        </div>
      </CardHeader>
      <CardContent className="flex min-h-0 flex-1 flex-col gap-2 overflow-y-auto pt-6">
        <div className="grid grid-cols-7 text-center text-xs text-muted-foreground">
          {DAYS.map((day, index) => (
            <span
              key={day}
              className={cn(
                index === 0 && "text-destructive",
                index === 6 && "text-blue-600",
              )}
            >
              {day}
            </span>
          ))}
        </div>
        <div className="grid flex-1 grid-cols-7 gap-y-1 text-center text-sm">
          {cells.map((day, index) => {
            if (day === null) return <span key={index} />;
            const dayKey = key(view.year, view.month, day);
            const holiday = holidays.get(dayKey);
            const column = index % 7;
            const isSelected = selected === dayKey;
            return (
              <button
                key={index}
                type="button"
                title={holiday}
                aria-label={`${view.month + 1}월 ${day}일${holiday ? ` ${holiday}` : ""}`}
                aria-pressed={isSelected}
                onClick={() => setSelected(dayKey)}
                className={cn(
                  "mx-auto flex size-8 items-center justify-center rounded-full hover:bg-accent",
                  (column === 0 || holiday) && "text-destructive",
                  column === 6 && !holiday && "text-blue-600",
                  dayKey === todayKey &&
                    "bg-primary font-semibold text-primary-foreground hover:bg-primary",
                  isSelected && "ring-2 ring-primary ring-offset-1",
                )}
              >
                {day}
              </button>
            );
          })}
        </div>
        <p className="h-5 text-center text-xs text-destructive">
          {selectedHoliday ?? ""}
        </p>
      </CardContent>
    </Card>
  );
}
