import { useEffect, useRef, useState } from "react";
import { StickyNote } from "lucide-react";
import { useMyMemo, useSaveMyMemoMutation } from "@/hooks/useMyMemo";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Textarea } from "@/components/ui/textarea";
import { LoadingSpinner } from "@/components/common/LoadingSpinner";
import { ErrorState } from "@/components/common/ErrorState";

const MAX_LENGTH = 5000;
const AUTO_SAVE_DELAY_MS = 1000;

type SaveStatus = "idle" | "saving" | "saved" | "error";

const STATUS_TEXT: Record<SaveStatus, string> = {
  idle: "",
  saving: "저장 중...",
  saved: "자동 저장됨",
  error: "저장 실패 - 다시 입력하면 재시도합니다",
};

export function MemoCard() {
  const { data, isLoading, isError, refetch } = useMyMemo();
  const { mutate } = useSaveMyMemoMutation();
  const [draft, setDraft] = useState<string | null>(null);
  const [status, setStatus] = useState<SaveStatus>("idle");
  const timerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const pendingRef = useRef<string | null>(null);

  const content = draft ?? data?.content ?? "";

  const save = (value: string) => {
    pendingRef.current = null;
    setStatus("saving");
    mutate(value, {
      onSuccess: () => setStatus("saved"),
      onError: () => setStatus("error"),
    });
  };

  const handleChange = (value: string) => {
    setDraft(value);
    pendingRef.current = value;
    if (timerRef.current) clearTimeout(timerRef.current);
    timerRef.current = setTimeout(() => save(value), AUTO_SAVE_DELAY_MS);
  };

  // 화면을 떠날 때 아직 저장되지 않은 내용이 있으면 즉시 저장한다.
  useEffect(() => {
    return () => {
      if (timerRef.current) clearTimeout(timerRef.current);
      if (pendingRef.current !== null) mutate(pendingRef.current);
    };
  }, [mutate]);

  return (
    <Card>
      <CardHeader className="flex flex-row items-center justify-between space-y-0">
        <div className="flex items-center gap-2">
          <StickyNote className="size-4 text-muted-foreground" />
          <CardTitle className="text-base">메모</CardTitle>
        </div>
        <span
          role="status"
          className={
            status === "error"
              ? "text-xs text-destructive"
              : "text-xs text-muted-foreground"
          }
        >
          {STATUS_TEXT[status]}
        </span>
      </CardHeader>
      <CardContent className="flex min-h-0 flex-1 flex-col gap-1">
        {isLoading && <LoadingSpinner className="justify-start py-4" />}
        {isError && (
          <ErrorState
            message="메모를 불러오지 못했습니다."
            onRetry={() => void refetch()}
          />
        )}
        {data && (
          <>
            <Textarea
              aria-label="메모"
              value={content}
              maxLength={MAX_LENGTH}
              placeholder="내용을 입력해주세요."
              className="min-h-0 flex-1 resize-none"
              onChange={(event) => handleChange(event.target.value)}
            />
            <span className="self-end text-xs text-muted-foreground">
              {content.length} / {MAX_LENGTH}
            </span>
          </>
        )}
      </CardContent>
    </Card>
  );
}
