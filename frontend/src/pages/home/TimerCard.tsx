import { useEffect, useState } from "react";
import { Pause, Play, RotateCcw, Timer } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { cn } from "@/lib/utils";
import {
  formatTimer,
  parseTimerInput,
  TIMER_PRESET_MINUTES,
} from "@/pages/home/timerUtils";

type TimerState =
  | { status: "idle" }
  | { status: "running"; endAt: number }
  | { status: "paused"; remainingMs: number }
  | { status: "done" };

export function TimerCard() {
  const [totalMs, setTotalMs] = useState(TIMER_PRESET_MINUTES[1] * 60_000);
  const [state, setState] = useState<TimerState>({ status: "idle" });
  const [draft, setDraft] = useState<string | null>(null);
  const [now, setNow] = useState(() => Date.now());

  const endAt = state.status === "running" ? state.endAt : null;

  useEffect(() => {
    if (endAt === null) return;
    const timer = setInterval(() => {
      const current = Date.now();
      setNow(current);
      if (current >= endAt) setState({ status: "done" });
    }, 250);
    return () => clearInterval(timer);
  }, [endAt]);

  const remainingMs =
    state.status === "running"
      ? Math.max(0, state.endAt - now)
      : state.status === "paused"
        ? state.remainingMs
        : state.status === "done"
          ? 0
          : totalMs;

  const choosePreset = (minutes: number) => {
    setTotalMs(minutes * 60_000);
    setState({ status: "idle" });
  };

  const commitDraft = () => {
    const ms = draft === null ? null : parseTimerInput(draft);
    if (ms !== null) {
      setTotalMs(ms);
      setState({ status: "idle" });
    }
    setDraft(null);
  };

  const toggle = () => {
    if (state.status === "running") {
      setState({
        status: "paused",
        remainingMs: Math.max(0, state.endAt - Date.now()),
      });
      return;
    }
    const startMs = state.status === "paused" ? state.remainingMs : totalMs;
    setNow(Date.now());
    setState({ status: "running", endAt: Date.now() + startMs });
  };

  const reset = () => setState({ status: "idle" });

  return (
    <Card>
      <CardHeader className="flex flex-row items-center gap-2 space-y-0">
        <Timer className="size-4 text-muted-foreground" />
        <CardTitle className="text-sm font-medium text-muted-foreground">
          타이머
        </CardTitle>
      </CardHeader>
      <CardContent className="flex min-h-0 flex-1 flex-col items-center justify-center gap-3 overflow-y-auto">
        <div className="text-center">
          {draft !== null ? (
            <input
              autoFocus
              aria-label="타이머 시간 입력"
              placeholder="분 또는 분:초"
              value={draft}
              maxLength={5}
              onChange={(event) => setDraft(event.target.value)}
              onFocus={(event) => event.target.select()}
              onBlur={commitDraft}
              onKeyDown={(event) => {
                if (event.key === "Enter") commitDraft();
                if (event.key === "Escape") setDraft(null);
              }}
              className="w-32 rounded-md border bg-background px-2 text-center text-3xl font-semibold tabular-nums outline-none focus:border-primary"
            />
          ) : (
            <button
              type="button"
              disabled={state.status === "running"}
              title={
                state.status === "running"
                  ? undefined
                  : "클릭하여 시간 직접 입력"
              }
              onClick={() => setDraft(formatTimer(remainingMs))}
              className="rounded-md px-2 enabled:hover:bg-accent disabled:cursor-default"
            >
              <span
                role="timer"
                aria-label="남은 시간"
                className={cn(
                  "text-3xl font-semibold tabular-nums",
                  state.status === "done" && "animate-pulse text-primary",
                )}
              >
                {formatTimer(remainingMs)}
              </span>
            </button>
          )}
          {state.status === "done" && (
            <p className="text-xs text-primary">시간이 끝났습니다.</p>
          )}
        </div>
        <div className="flex gap-1">
          {TIMER_PRESET_MINUTES.map((minutes) => (
            <Button
              key={minutes}
              size="xs"
              variant={totalMs === minutes * 60_000 ? "secondary" : "ghost"}
              disabled={state.status === "running"}
              onClick={() => choosePreset(minutes)}
            >
              {minutes}분
            </Button>
          ))}
        </div>
        <div className="flex gap-2">
          <Button
            size="icon-sm"
            aria-label={state.status === "running" ? "일시정지" : "시작"}
            disabled={state.status === "done"}
            onClick={toggle}
          >
            {state.status === "running" ? <Pause /> : <Play />}
          </Button>
          <Button
            size="icon-sm"
            variant="outline"
            aria-label="초기화"
            onClick={reset}
          >
            <RotateCcw />
          </Button>
        </div>
      </CardContent>
    </Card>
  );
}
