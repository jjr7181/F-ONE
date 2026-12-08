import { useState } from "react";
import { toast } from "sonner";
import {
  useAdminMenuRequests,
  useApproveMenuRequestMutation,
  useRejectMenuRequestMutation,
} from "@/hooks/useAdminPermissions";
import { LoadingSpinner } from "@/components/common/LoadingSpinner";
import { ErrorState } from "@/components/common/ErrorState";
import { EmptyState } from "@/components/common/EmptyState";
import { Pagination } from "@/components/common/Pagination";
import { Button } from "@/components/ui/button";
import { Textarea } from "@/components/ui/textarea";
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import {
  Dialog,
  DialogContent,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { ApiRequestError } from "@/api/client";
import type {
  MenuAuthRequestStatus,
  MenuAuthRequestView,
} from "@/types/permission";

const STATUS_TABS: { value: MenuAuthRequestStatus; label: string }[] = [
  { value: "PENDING", label: "승인 대기" },
  { value: "APPROVED", label: "승인 완료" },
  { value: "REJECTED", label: "반려" },
  { value: "CANCELLED", label: "취소됨" },
  { value: "REVOKED", label: "권한 회수" },
];

function RejectDialog({
  request,
  onClose,
}: {
  request: MenuAuthRequestView;
  onClose: () => void;
}) {
  const [reason, setReason] = useState("");
  const rejectMutation = useRejectMenuRequestMutation();

  const handleReject = () => {
    if (!reason.trim()) return;
    rejectMutation.mutate(
      { requestId: request.requestId, reason },
      {
        onSuccess: () => {
          toast.success("신청을 반려했습니다.");
          onClose();
        },
        onError: (error) => {
          toast.error(
            error instanceof ApiRequestError
              ? error.message
              : "반려에 실패했습니다.",
          );
        },
      },
    );
  };

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>신청 반려</DialogTitle>
        </DialogHeader>
        <Textarea
          placeholder="반려 사유를 입력하세요"
          value={reason}
          onChange={(event) => setReason(event.target.value)}
        />
        <DialogFooter>
          <Button
            variant="destructive"
            disabled={!reason.trim() || rejectMutation.isPending}
            onClick={handleReject}
          >
            반려하기
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}

export function AdminRequestsPage() {
  const [status, setStatus] = useState<MenuAuthRequestStatus>("PENDING");
  const [page, setPage] = useState(0);
  const [rejectTarget, setRejectTarget] = useState<MenuAuthRequestView | null>(
    null,
  );
  const { data, isLoading, isError, refetch } = useAdminMenuRequests(
    status,
    page,
  );
  const approveMutation = useApproveMenuRequestMutation();

  const handleApprove = (requestId: string) => {
    approveMutation.mutate(
      { requestId },
      {
        onSuccess: () => toast.success("신청을 승인했습니다."),
        onError: (error) => {
          toast.error(
            error instanceof ApiRequestError
              ? error.message
              : "승인에 실패했습니다.",
          );
        },
      },
    );
  };

  return (
    <div className="flex flex-col gap-4">
      <Tabs
        value={status}
        onValueChange={(value) => {
          setStatus(value as MenuAuthRequestStatus);
          setPage(0);
        }}
      >
        <TabsList>
          {STATUS_TABS.map((tab) => (
            <TabsTrigger key={tab.value} value={tab.value}>
              {tab.label}
            </TabsTrigger>
          ))}
        </TabsList>
      </Tabs>

      {isLoading && (
        <LoadingSpinner className="py-12" label="신청 목록을 불러오는 중..." />
      )}
      {isError && <ErrorState onRetry={() => refetch()} />}
      {data && data.content.length === 0 && (
        <EmptyState message="해당 상태의 신청이 없습니다." />
      )}

      {data && data.content.length > 0 && (
        <>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>시스템명</TableHead>
                <TableHead>메뉴명</TableHead>
                <TableHead>신청 사유</TableHead>
                <TableHead>신청일</TableHead>
                {status !== "PENDING" && <TableHead>처리 사유</TableHead>}
                {status === "PENDING" && (
                  <TableHead className="text-right">작업</TableHead>
                )}
              </TableRow>
            </TableHeader>
            <TableBody>
              {data.content.map((request) => (
                <TableRow key={request.requestId}>
                  <TableCell>{request.systemName ?? request.systemId}</TableCell>
                  <TableCell>{request.menuName ?? request.menuCode}</TableCell>
                  <TableCell className="max-w-48 truncate">
                    {request.requestMessage ?? "-"}
                  </TableCell>
                  <TableCell>
                    {new Date(request.requestedAt).toLocaleString("ko-KR")}
                  </TableCell>
                  {status !== "PENDING" && (
                    <TableCell className="max-w-48 truncate">
                      {request.decisionReason ?? "-"}
                    </TableCell>
                  )}
                  {status === "PENDING" && (
                    <TableCell className="flex justify-end gap-2">
                      <Button
                        size="sm"
                        onClick={() => handleApprove(request.requestId)}
                      >
                        승인
                      </Button>
                      <Button
                        variant="outline"
                        size="sm"
                        onClick={() => setRejectTarget(request)}
                      >
                        반려
                      </Button>
                    </TableCell>
                  )}
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Pagination
            page={data.page}
            totalPages={data.totalPages}
            onPageChange={setPage}
          />
        </>
      )}

      {rejectTarget && (
        <RejectDialog
          request={rejectTarget}
          onClose={() => setRejectTarget(null)}
        />
      )}
    </div>
  );
}
