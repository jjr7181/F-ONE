import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ApiRequestError } from "@/api/client";
import { EmptyState } from "@/components/common/EmptyState";
import { ErrorState } from "@/components/common/ErrorState";
import { LoadingSpinner } from "@/components/common/LoadingSpinner";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { PENDING_COUNT_KEY } from "@/hooks/useAdminPermissions";
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";
import {
  Dialog,
  DialogContent,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Textarea } from "@/components/ui/textarea";
import {
  approveSystemIntegrationApplication,
  getSystemIntegrationApplications,
  rejectSystemIntegrationApplication,
  type SystemIntegrationApplication,
} from "@/api/system-applications";

const INTEGRATION_STATUS_LABEL: Record<string, string> = {
  PENDING: "승인 대기",
  APPROVED: "승인 완료",
  REJECTED: "반려",
};
const INTEGRATION_STATUSES = ["PENDING", "APPROVED", "REJECTED"] as const;

export function AdminSystemApplicationsPage() {
  const queryClient = useQueryClient();
  const [status, setStatus] =
    useState<(typeof INTEGRATION_STATUSES)[number]>("PENDING");
  const [rejectTarget, setRejectTarget] =
    useState<SystemIntegrationApplication | null>(null);
  const [reason, setReason] = useState("");
  const query = useQuery({
    queryKey: ["admin", "system-applications", status],
    queryFn: () => getSystemIntegrationApplications(status),
  });
  const approveMutation = useMutation({
    mutationFn: approveSystemIntegrationApplication,
    onSuccess: () => {
      queryClient.invalidateQueries({
        queryKey: ["admin", "system-applications"],
      });
      queryClient.invalidateQueries({ queryKey: PENDING_COUNT_KEY });
    },
  });
  const rejectMutation = useMutation({
    mutationFn: ({ id, message }: { id: string; message: string }) =>
      rejectSystemIntegrationApplication(id, message),
    onSuccess: () => {
      setRejectTarget(null);
      setReason("");
      queryClient.invalidateQueries({
        queryKey: ["admin", "system-applications"],
      });
      queryClient.invalidateQueries({ queryKey: PENDING_COUNT_KEY });
    },
  });
  const showError = (error: unknown) =>
    window.alert(
      error instanceof ApiRequestError
        ? error.message
        : "요청을 처리하지 못했습니다.",
    );
  return (
    <div className="flex flex-col gap-4">
      <Tabs
        value={status}
        onValueChange={(value) =>
          setStatus(value as (typeof INTEGRATION_STATUSES)[number])
        }
      >
        <TabsList>
          {INTEGRATION_STATUSES.map((value) => (
            <TabsTrigger key={value} value={value}>
              {INTEGRATION_STATUS_LABEL[value]}
            </TabsTrigger>
          ))}
        </TabsList>
      </Tabs>
      {query.isLoading && (
        <LoadingSpinner className="py-10" label="시스템 신청 불러오는 중..." />
      )}
      {query.isError && <ErrorState onRetry={() => query.refetch()} />}
      {query.data?.content.length === 0 && (
        <EmptyState message="해당 상태의 시스템 등록 신청이 없습니다." />
      )}
      {query.data?.content.map((item) => (
        <Card key={item.applicationId}>
          <CardHeader className="flex flex-row items-start justify-between gap-3">
            <div>
              <CardTitle className="text-base">
                {item.systemName}{" "}
                <span className="font-normal text-muted-foreground">
                  ({item.systemId})
                </span>
              </CardTitle>
              <p className="pt-1 text-sm text-muted-foreground">
                신청자 {item.applicantLoginId} ·{" "}
                {new Date(item.submittedAt).toLocaleString("ko-KR")}
              </p>
            </div>
            <Badge
              variant={
                item.status === "APPROVED"
                  ? "default"
                  : item.status === "REJECTED"
                    ? "destructive"
                    : "outline"
              }
            >
              {INTEGRATION_STATUS_LABEL[item.status] ?? item.status}
            </Badge>
          </CardHeader>
          <CardContent className="grid gap-3">
            <dl className="grid gap-2 text-sm sm:grid-cols-2">
              <div>
                <dt className="text-muted-foreground">설명</dt>
                <dd>{item.description || "-"}</dd>
              </div>
              <div>
                <dt className="text-muted-foreground">기본 URL</dt>
                <dd className="break-all">{item.baseUrl}</dd>
              </div>
              <div>
                <dt className="text-muted-foreground">임베딩 URL</dt>
                <dd className="break-all">{item.embeddedBaseUrl}</dd>
              </div>
              <div>
                <dt className="text-muted-foreground">메뉴 API</dt>
                <dd className="break-all">{item.menuApiPath || "-"}</dd>
              </div>
              <div>
                <dt className="text-muted-foreground">자동 로그인(SSO)</dt>
                <dd>{item.ssoRequired ? "사용" : "미사용"}</dd>
              </div>
              <div>
                <dt className="text-muted-foreground">인증 정책</dt>
                <dd>서버 간 SSO handoff · 메뉴 API 출발지 IP 제한</dd>
              </div>
              <div>
                <dt className="text-muted-foreground">메뉴 동기화</dt>
                <dd>
                  {item.menuSyncStatus}
                  {item.menuSyncError ? ` · ${item.menuSyncError}` : ""}
                </dd>
              </div>
            </dl>
            {item.decisionReason && (
              <p className="text-sm text-muted-foreground">
                처리 사유: {item.decisionReason}
              </p>
            )}
            {item.status === "PENDING" && (
              <div className="flex gap-2 border-t pt-3">
                <Button
                  disabled={approveMutation.isPending}
                  onClick={() =>
                    approveMutation.mutate(item.applicationId, {
                      onError: showError,
                    })
                  }
                >
                  승인 후 메뉴 동기화
                </Button>
                <Button variant="outline" onClick={() => setRejectTarget(item)}>
                  반려
                </Button>
              </div>
            )}
          </CardContent>
        </Card>
      ))}
      <Dialog
        open={Boolean(rejectTarget)}
        onOpenChange={(open) => {
          if (!open) {
            setRejectTarget(null);
            setReason("");
          }
        }}
      >
        <DialogContent>
          <DialogHeader>
            <DialogTitle>시스템 등록 신청 반려</DialogTitle>
          </DialogHeader>
          <p className="text-sm">
            {rejectTarget?.systemName} ({rejectTarget?.systemId})
          </p>
          <Textarea
            aria-label="반려 사유"
            maxLength={500}
            value={reason}
            onChange={(event) => setReason(event.target.value)}
            placeholder="반려 사유를 입력하세요"
          />
          <DialogFooter>
            <Button
              variant="destructive"
              disabled={!reason.trim() || rejectMutation.isPending}
              onClick={() =>
                rejectTarget &&
                rejectMutation.mutate(
                  { id: rejectTarget.applicationId, message: reason },
                  { onError: showError },
                )
              }
            >
              반려 확정
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}
