import { useState } from "react";
import {
  useMyMenuRequests,
  useCancelMenuRequestMutation,
  useMySystemIntegrationApplications,
  useCancelSystemIntegrationApplicationMutation,
} from "@/hooks/useRequests";
import { LoadingSpinner } from "@/components/common/LoadingSpinner";
import { ErrorState } from "@/components/common/ErrorState";
import { EmptyState } from "@/components/common/EmptyState";
import { StatusBadge } from "@/components/common/StatusBadge";
import { Pagination } from "@/components/common/Pagination";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
  AlertDialogTrigger,
} from "@/components/ui/alert-dialog";
import { toast } from "sonner";
import { ApiRequestError } from "@/api/client";

const INTEGRATION_STATUS_LABEL: Record<string, string> = {
  PENDING: "승인 대기",
  APPROVED: "승인 완료",
  REJECTED: "반려",
  CANCELLED: "취소됨",
};

const INTEGRATION_STATUS_VARIANT: Record<
  string,
  "default" | "secondary" | "destructive" | "outline"
> = {
  PENDING: "secondary",
  APPROVED: "default",
  REJECTED: "destructive",
  CANCELLED: "outline",
};

function MenuRequestsTab() {
  const [page, setPage] = useState(0);
  const { data, isLoading, isError, refetch } = useMyMenuRequests(page);
  const cancelMutation = useCancelMenuRequestMutation();

  const handleCancel = (requestId: string) => {
    cancelMutation.mutate(requestId, {
      onSuccess: () => toast.success("신청을 취소했습니다."),
      onError: (error) => {
        toast.error(
          error instanceof ApiRequestError
            ? error.message
            : "취소에 실패했습니다.",
        );
      },
    });
  };

  return (
    <div className="flex flex-col gap-4">
      {isLoading && (
        <LoadingSpinner className="py-12" label="신청 내역을 불러오는 중..." />
      )}
      {isError && <ErrorState onRetry={() => refetch()} />}

      {data && data.content.length === 0 && (
        <EmptyState message="아직 신청한 시스템 이용 내역이 없습니다." />
      )}

      {data && data.content.length > 0 && (
        <>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>시스템명</TableHead>
                <TableHead>메뉴명</TableHead>
                <TableHead>신청 사유</TableHead>
                <TableHead>상태</TableHead>
                <TableHead>신청일</TableHead>
                <TableHead>반려 사유</TableHead>
                <TableHead className="text-right">작업</TableHead>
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
                    <StatusBadge status={request.status} />
                  </TableCell>
                  <TableCell>
                    {new Date(request.requestedAt).toLocaleString("ko-KR")}
                  </TableCell>
                  <TableCell className="max-w-48 truncate">
                    {request.decisionReason ?? "-"}
                  </TableCell>
                  <TableCell className="text-right">
                    {request.status === "PENDING" && (
                      <AlertDialog>
                        <AlertDialogTrigger asChild>
                          <Button variant="outline" size="sm">
                            취소
                          </Button>
                        </AlertDialogTrigger>
                        <AlertDialogContent>
                          <AlertDialogHeader>
                            <AlertDialogTitle>
                              신청을 취소하시겠습니까?
                            </AlertDialogTitle>
                            <AlertDialogDescription>
                              취소 후에는 동일한 메뉴를 다시 신청할 수 있습니다.
                            </AlertDialogDescription>
                          </AlertDialogHeader>
                          <AlertDialogFooter>
                            <AlertDialogCancel>닫기</AlertDialogCancel>
                            <AlertDialogAction
                              onClick={() => handleCancel(request.requestId)}
                            >
                              취소하기
                            </AlertDialogAction>
                          </AlertDialogFooter>
                        </AlertDialogContent>
                      </AlertDialog>
                    )}
                  </TableCell>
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
    </div>
  );
}

function IntegrationApplicationsTab() {
  const [page, setPage] = useState(0);
  const { data, isLoading, isError, refetch } =
    useMySystemIntegrationApplications(page);
  const cancelMutation = useCancelSystemIntegrationApplicationMutation();

  const handleCancel = (applicationId: string) => {
    cancelMutation.mutate(applicationId, {
      onSuccess: () => toast.success("등록 신청을 취소했습니다."),
      onError: (error) => {
        toast.error(
          error instanceof ApiRequestError
            ? error.message
            : "취소에 실패했습니다.",
        );
      },
    });
  };

  return (
    <div className="flex flex-col gap-4">
      {isLoading && (
        <LoadingSpinner className="py-12" label="등록 신청 내역을 불러오는 중..." />
      )}
      {isError && <ErrorState onRetry={() => refetch()} />}

      {data && data.content.length === 0 && (
        <EmptyState message="아직 신청한 시스템 연동 내역이 없습니다." />
      )}

      {data && data.content.length > 0 && (
        <>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>시스템</TableHead>
                <TableHead>자동 로그인</TableHead>
                <TableHead>신청 사유</TableHead>
                <TableHead>상태</TableHead>
                <TableHead>신청일</TableHead>
                <TableHead>반려 사유</TableHead>
                <TableHead className="text-right">작업</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {data.content.map((application) => (
                <TableRow key={application.applicationId}>
                  <TableCell>
                    {application.systemName}{" "}
                    <span className="text-muted-foreground">
                      ({application.systemId})
                    </span>
                  </TableCell>
                  <TableCell>
                    <Badge variant="secondary">
                      {application.ssoRequired ? "사용" : "미사용"}
                    </Badge>
                  </TableCell>
                  <TableCell className="max-w-48 truncate">
                    {application.requestMessage ?? "-"}
                  </TableCell>
                  <TableCell>
                    <Badge
                      variant={
                        INTEGRATION_STATUS_VARIANT[application.status] ??
                        "outline"
                      }
                    >
                      {INTEGRATION_STATUS_LABEL[application.status] ??
                        application.status}
                    </Badge>
                  </TableCell>
                  <TableCell>
                    {new Date(application.submittedAt).toLocaleString(
                      "ko-KR",
                    )}
                  </TableCell>
                  <TableCell className="max-w-48 truncate">
                    {application.decisionReason ?? "-"}
                  </TableCell>
                  <TableCell className="text-right">
                    {application.status === "PENDING" && (
                      <AlertDialog>
                        <AlertDialogTrigger asChild>
                          <Button variant="outline" size="sm">
                            취소
                          </Button>
                        </AlertDialogTrigger>
                        <AlertDialogContent>
                          <AlertDialogHeader>
                            <AlertDialogTitle>
                              등록 신청을 취소하시겠습니까?
                            </AlertDialogTitle>
                            <AlertDialogDescription>
                              취소 후에는 동일한 시스템을 다시 신청할 수
                              있습니다.
                            </AlertDialogDescription>
                          </AlertDialogHeader>
                          <AlertDialogFooter>
                            <AlertDialogCancel>닫기</AlertDialogCancel>
                            <AlertDialogAction
                              onClick={() =>
                                handleCancel(application.applicationId)
                              }
                            >
                              취소하기
                            </AlertDialogAction>
                          </AlertDialogFooter>
                        </AlertDialogContent>
                      </AlertDialog>
                    )}
                  </TableCell>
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
    </div>
  );
}

export function MyRequestsPage() {
  return (
    <div className="flex flex-col gap-4">
      <h1 className="text-xl font-semibold">신청 내역</h1>

      <Tabs defaultValue="menu">
        <TabsList>
          <TabsTrigger value="menu">메뉴 신청</TabsTrigger>
          <TabsTrigger value="integration">등록 신청</TabsTrigger>
        </TabsList>
        <TabsContent value="menu">
          <MenuRequestsTab />
        </TabsContent>
        <TabsContent value="integration">
          <IntegrationApplicationsTab />
        </TabsContent>
      </Tabs>
    </div>
  );
}
