import { useState } from "react";
import { useQueries } from "@tanstack/react-query";
import { Activity, RefreshCw } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { LoadingSpinner } from "@/components/common/LoadingSpinner";
import { useMySystems } from "@/hooks/useMySystems";
import { cn } from "@/lib/utils";
import { checkReachable } from "@/pages/home/systemStatus";

// 검사가 수 ms 만에 끝나도 새로고침이 실행됐음을 알 수 있도록 최소한 이만큼 회전한다.
const MIN_SPIN_MS = 700;

export function SystemStatusCard() {
  const [showRefreshingMessage, setShowRefreshingMessage] = useState(false);
  const [manualRefreshing, setManualRefreshing] = useState(false);
  const { data: systems, isLoading } = useMySystems();
  const targets = (systems ?? [])
    .map((system) => ({
      ...system,
      url: system.baseUrl || system.embeddedBaseUrl,
    }))
    .filter((system) => system.url);

  const results = useQueries({
    queries: targets.map((system) => ({
      queryKey: ["system-status", system.systemId, system.url],
      queryFn: () => checkReachable(system.url),
      refetchInterval: 60_000,
      retry: false,
    })),
  });
  const refreshing =
    manualRefreshing || results.some((result) => result.isFetching);

  return (
    <Card>
      <CardHeader className="flex flex-row items-center justify-between space-y-0">
        <div className="flex items-center gap-2">
          <Activity className="size-4 text-muted-foreground" />
          <CardTitle className="text-sm font-medium text-muted-foreground">
            시스템 상태
          </CardTitle>
        </div>
        <div className="flex items-center gap-2">
          {refreshing && showRefreshingMessage && (
            <span aria-live="polite" className="text-xs text-muted-foreground">
              상태를 확인하고 있습니다. 잠시만 기다려 주세요.
            </span>
          )}
          <Button
            size="icon-xs"
            variant="ghost"
            aria-label="상태 새로고침"
            title="상태 새로고침"
            onClick={() => {
              if (refreshing) {
                setShowRefreshingMessage(true);
                setTimeout(() => setShowRefreshingMessage(false), 3000);
                return;
              }
              setShowRefreshingMessage(false);
              setManualRefreshing(true);
              void Promise.all([
                ...results.map((result) => result.refetch()),
                new Promise((resolve) => setTimeout(resolve, MIN_SPIN_MS)),
              ]).finally(() => setManualRefreshing(false));
            }}
          >
            <RefreshCw className={cn(refreshing && "animate-spin")} />
          </Button>
        </div>
      </CardHeader>
      <CardContent className="min-h-0 flex-1 overflow-y-auto">
        {isLoading ? (
          <LoadingSpinner className="justify-start py-0" />
        ) : targets.length === 0 ? (
          <p className="text-sm text-muted-foreground">
            연결된 시스템이 없습니다.
          </p>
        ) : (
          <ul aria-label="시스템 상태 목록" className="space-y-1">
            {targets.map((system, index) => {
              const result = results[index];
              const label = !result?.isFetched
                ? "확인 중"
                : result.data
                  ? "접속 가능"
                  : "접속 불가";
              return (
                <li
                  key={system.systemId}
                  className="flex items-center justify-between gap-2 px-2 py-1 text-sm"
                >
                  <span className="truncate" title={system.systemName}>
                    {system.systemName}
                  </span>
                  <span className="flex shrink-0 items-center gap-1.5 text-xs text-muted-foreground">
                    <span
                      aria-hidden
                      className={cn(
                        "size-2 rounded-full",
                        label === "접속 가능" && "bg-green-500",
                        label === "접속 불가" && "bg-destructive",
                        label === "확인 중" && "bg-muted-foreground/40",
                      )}
                    />
                    {label}
                  </span>
                </li>
              );
            })}
          </ul>
        )}
      </CardContent>
    </Card>
  );
}
