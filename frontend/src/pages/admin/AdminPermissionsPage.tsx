import { useState } from "react";
import { toast } from "sonner";
import { useAdminUsers } from "@/hooks/useAdminUsers";
import {
  useRevokeUserAuthorizationMutation,
  useUserAuthorizations,
} from "@/hooks/useAdminPermissions";
import { LoadingSpinner } from "@/components/common/LoadingSpinner";
import { ErrorState } from "@/components/common/ErrorState";
import { EmptyState } from "@/components/common/EmptyState";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Textarea } from "@/components/ui/textarea";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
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
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from "@/components/ui/alert-dialog";
import { ApiRequestError } from "@/api/client";

export function AdminPermissionsPage() {
  const [selectedUserId, setSelectedUserId] = useState<string>("");
  const [revokeTarget, setRevokeTarget] = useState<{
    systemId: string;
    menuCode: string;
  } | null>(null);
  const [reason, setReason] = useState("");

  const { data: usersPage, isLoading: usersLoading } = useAdminUsers(0, 100);
  const {
    data: authorizations,
    isLoading,
    isError,
    refetch,
  } = useUserAuthorizations(selectedUserId || undefined);
  const revokeMutation = useRevokeUserAuthorizationMutation();

  const handleRevoke = () => {
    if (!revokeTarget || !reason.trim()) return;
    revokeMutation.mutate(
      { userId: selectedUserId, ...revokeTarget, reason },
      {
        onSuccess: () => {
          toast.success("권한을 회수했습니다.");
          setRevokeTarget(null);
          setReason("");
        },
        onError: (error) => {
          toast.error(
            error instanceof ApiRequestError
              ? error.message
              : "회수에 실패했습니다.",
          );
        },
      },
    );
  };

  return (
    <div className="flex flex-col gap-4">
      <h1 className="text-xl font-semibold">사용자 권한 관리</h1>

      <div className="flex flex-col gap-2 sm:w-80">
        <Select
          value={selectedUserId}
          onValueChange={setSelectedUserId}
          disabled={usersLoading}
        >
          <SelectTrigger>
            <SelectValue placeholder="사용자를 선택하세요" />
          </SelectTrigger>
          <SelectContent>
            {usersPage?.content.map((user) => (
              <SelectItem key={user.userId} value={user.userId}>
                {user.displayName} ({user.loginId})
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
        <p className="text-xs text-muted-foreground">
          역할(USER/ADMIN) 변경은 계정 관리 메뉴에서 처리합니다.
        </p>
      </div>

      {!selectedUserId && (
        <EmptyState message="메뉴 권한을 조회할 사용자를 선택해 주세요." />
      )}

      {selectedUserId && isLoading && (
        <LoadingSpinner className="py-12" label="권한 정보를 불러오는 중..." />
      )}
      {selectedUserId && isError && <ErrorState onRetry={() => refetch()} />}
      {selectedUserId && authorizations && authorizations.length === 0 && (
        <EmptyState message="부여된 메뉴 권한이 없습니다." />
      )}

      {selectedUserId && authorizations && authorizations.length > 0 && (
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>시스템</TableHead>
              <TableHead>메뉴 코드</TableHead>
              <TableHead>승인일</TableHead>
              <TableHead>상태</TableHead>
              <TableHead className="text-right">작업</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {authorizations.map((auth) => (
              <TableRow key={`${auth.systemId}-${auth.menuCode}`}>
                <TableCell>{auth.systemId}</TableCell>
                <TableCell>{auth.menuCode}</TableCell>
                <TableCell>
                  {new Date(auth.grantedAt).toLocaleDateString("ko-KR")}
                </TableCell>
                <TableCell>
                  <Badge variant={auth.active ? "default" : "outline"}>
                    {auth.active ? "활성" : "회수됨"}
                  </Badge>
                </TableCell>
                <TableCell className="text-right">
                  {auth.active && (
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() =>
                        setRevokeTarget({
                          systemId: auth.systemId,
                          menuCode: auth.menuCode,
                        })
                      }
                    >
                      회수
                    </Button>
                  )}
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      )}

      <AlertDialog
        open={!!revokeTarget}
        onOpenChange={(open) => !open && setRevokeTarget(null)}
      >
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>메뉴 권한을 회수하시겠습니까?</AlertDialogTitle>
          </AlertDialogHeader>
          <Textarea
            placeholder="회수 사유를 입력하세요"
            value={reason}
            onChange={(event) => setReason(event.target.value)}
          />
          <AlertDialogFooter>
            <AlertDialogCancel onClick={() => setReason("")}>
              취소
            </AlertDialogCancel>
            <AlertDialogAction disabled={!reason.trim()} onClick={handleRevoke}>
              회수하기
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  );
}
