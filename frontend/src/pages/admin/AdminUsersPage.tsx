import { useState } from "react";
import { useMutation } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Controller } from "react-hook-form";
import { toast } from "sonner";
import { KeyRound, Plus } from "lucide-react";
import {
  useAdminUsers,
  useCreateUserMutation,
  useUpdateUserMutation,
} from "@/hooks/useAdminUsers";
import { LoadingSpinner } from "@/components/common/LoadingSpinner";
import { ErrorState } from "@/components/common/ErrorState";
import { Pagination } from "@/components/common/Pagination";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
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
  DialogTrigger,
} from "@/components/ui/dialog";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import { ApiRequestError } from "@/api/client";
import type { UserView } from "@/types/auth";
import { resetUserPassword } from "@/api/admin/users";
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from "@/components/ui/alert-dialog";

const createSchema = z.object({
  loginId: z.string().min(3, "3자 이상 입력해 주세요."),
  displayName: z.string().min(1, "표시명을 입력해 주세요."),
  email: z
    .string()
    .email("올바른 이메일 형식이 아닙니다.")
    .optional()
    .or(z.literal("")),
  initialPassword: z.string().min(8, "8자 이상 입력해 주세요."),
  role: z.enum(["USER", "ADMIN"]),
});
type CreateFormValues = z.infer<typeof createSchema>;

function CreateUserDialog() {
  const [open, setOpen] = useState(false);
  const createMutation = useCreateUserMutation();
  const {
    register,
    handleSubmit,
    control,
    reset,
    formState: { errors },
  } = useForm<CreateFormValues>({
    resolver: zodResolver(createSchema),
    defaultValues: { role: "USER" },
  });

  const onSubmit = handleSubmit((values) => {
    createMutation.mutate(
      { ...values, email: values.email || undefined },
      {
        onSuccess: () => {
          toast.success("사용자를 등록했습니다.");
          reset();
          setOpen(false);
        },
        onError: (error) => {
          toast.error(
            error instanceof ApiRequestError
              ? error.message
              : "등록에 실패했습니다.",
          );
        },
      },
    );
  });

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button size="sm">
          <Plus className="size-4" />
          사용자 등록
        </Button>
      </DialogTrigger>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>사용자 등록</DialogTitle>
        </DialogHeader>
        <form className="flex flex-col gap-4" onSubmit={onSubmit}>
          <div className="flex flex-col gap-2">
            <Label htmlFor="loginId">로그인 ID</Label>
            <Input id="loginId" {...register("loginId")} />
            {errors.loginId && (
              <p className="text-sm text-destructive">
                {errors.loginId.message}
              </p>
            )}
          </div>
          <div className="flex flex-col gap-2">
            <Label htmlFor="displayName">표시명</Label>
            <Input id="displayName" {...register("displayName")} />
            {errors.displayName && (
              <p className="text-sm text-destructive">
                {errors.displayName.message}
              </p>
            )}
          </div>
          <div className="flex flex-col gap-2">
            <Label htmlFor="email">이메일</Label>
            <Input id="email" {...register("email")} />
            {errors.email && (
              <p className="text-sm text-destructive">{errors.email.message}</p>
            )}
          </div>
          <div className="flex flex-col gap-2">
            <Label htmlFor="initialPassword">최초 비밀번호</Label>
            <Input
              id="initialPassword"
              type="password"
              {...register("initialPassword")}
            />
            {errors.initialPassword && (
              <p className="text-sm text-destructive">
                {errors.initialPassword.message}
              </p>
            )}
          </div>
          <div className="flex flex-col gap-2">
            <Label>역할</Label>
            <Controller
              control={control}
              name="role"
              render={({ field }) => (
                <Select value={field.value} onValueChange={field.onChange}>
                  <SelectTrigger>
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem value="USER">사용자</SelectItem>
                    <SelectItem value="ADMIN">관리자</SelectItem>
                  </SelectContent>
                </Select>
              )}
            />
          </div>
          <DialogFooter>
            <Button type="submit" disabled={createMutation.isPending}>
              {createMutation.isPending ? "등록 중..." : "등록"}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}

const editSchema = z.object({
  displayName: z.string().min(1, "표시명을 입력해 주세요."),
  email: z
    .string()
    .email("올바른 이메일 형식이 아닙니다.")
    .optional()
    .or(z.literal("")),
  role: z.enum(["USER", "ADMIN"]),
  status: z.enum(["ACTIVE", "INACTIVE"]),
});
type EditFormValues = z.infer<typeof editSchema>;

function ManageUserDialog({
  user,
  onClose,
}: {
  user: UserView;
  onClose: () => void;
}) {
  const updateMutation = useUpdateUserMutation();
  const resetMutation = useMutation({ mutationFn: resetUserPassword });
  // 저장 시 상태가 활성→비활성으로 바뀌는 경우에만 확인창을 띄우고, 확인 후에야
  // 실제 저장 Mutation을 호출한다.
  const [pendingDeactivateValues, setPendingDeactivateValues] =
    useState<EditFormValues | null>(null);
  const [resetOpen, setResetOpen] = useState(false);
  const [temporaryPassword, setTemporaryPassword] = useState<string | null>(
    null,
  );
  const {
    register,
    handleSubmit,
    control,
    formState: { errors },
  } = useForm<EditFormValues>({
    resolver: zodResolver(editSchema),
    defaultValues: {
      displayName: user.displayName,
      email: user.email ?? "",
      role: user.role,
      status: user.status,
    },
  });

  const showError = (error: unknown) =>
    toast.error(
      error instanceof ApiRequestError
        ? error.message
        : "요청을 처리하지 못했습니다.",
    );

  const saveValues = (values: EditFormValues) => {
    updateMutation.mutate(
      {
        userId: user.userId,
        payload: { ...values, email: values.email || undefined },
      },
      {
        onSuccess: () => {
          toast.success("사용자 정보를 수정했습니다.");
          onClose();
        },
        onError: showError,
      },
    );
  };

  const onSubmit = handleSubmit((values) => {
    if (user.status === "ACTIVE" && values.status === "INACTIVE") {
      setPendingDeactivateValues(values);
      return;
    }
    saveValues(values);
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>{user.loginId} 관리</DialogTitle>
        </DialogHeader>
        <form className="flex flex-col gap-4" onSubmit={onSubmit}>
          <div className="flex flex-col gap-2">
            <Label htmlFor="displayName">표시명</Label>
            <Input id="displayName" {...register("displayName")} />
            {errors.displayName && (
              <p className="text-sm text-destructive">
                {errors.displayName.message}
              </p>
            )}
          </div>
          <div className="flex flex-col gap-2">
            <Label htmlFor="email">이메일</Label>
            <Input id="email" {...register("email")} />
          </div>
          <div className="flex flex-col gap-2">
            <Label>역할</Label>
            <Controller
              control={control}
              name="role"
              render={({ field }) => (
                <Select value={field.value} onValueChange={field.onChange}>
                  <SelectTrigger>
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem value="USER">사용자</SelectItem>
                    <SelectItem value="ADMIN">관리자</SelectItem>
                  </SelectContent>
                </Select>
              )}
            />
          </div>
          <div className="flex flex-col gap-2">
            <Label>상태</Label>
            <Controller
              control={control}
              name="status"
              render={({ field }) => (
                <Select value={field.value} onValueChange={field.onChange}>
                  <SelectTrigger>
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem value="ACTIVE">활성</SelectItem>
                    <SelectItem value="INACTIVE">비활성</SelectItem>
                  </SelectContent>
                </Select>
              )}
            />
          </div>
          <div className="flex items-center justify-between gap-2 border-t pt-4">
            <Button
              type="button"
              variant="outline"
              onClick={() => {
                setResetOpen(true);
                setTemporaryPassword(null);
              }}
            >
              <KeyRound className="size-4" />
              비밀번호 초기화
            </Button>
            <Button type="submit" disabled={updateMutation.isPending}>
              {updateMutation.isPending ? "저장 중..." : "저장"}
            </Button>
          </div>
        </form>
      </DialogContent>

      <AlertDialog
        open={pendingDeactivateValues !== null}
        onOpenChange={(open) => !open && setPendingDeactivateValues(null)}
      >
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>
              사용자 계정을 비활성화하시겠습니까?
            </AlertDialogTitle>
            <AlertDialogDescription>
              {user.displayName} ({user.loginId})의 접근을 차단합니다. 권한 및
              신청 이력은 보존됩니다.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel onClick={() => setPendingDeactivateValues(null)}>
              취소
            </AlertDialogCancel>
            <AlertDialogAction
              variant="destructive"
              disabled={updateMutation.isPending}
              onClick={(event) => {
                event.preventDefault();
                if (!pendingDeactivateValues) return;
                saveValues(pendingDeactivateValues);
                setPendingDeactivateValues(null);
              }}
            >
              {updateMutation.isPending ? "처리 중..." : "비활성화"}
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>

      <AlertDialog
        open={resetOpen}
        onOpenChange={(open) => {
          if (!open && !resetMutation.isPending) {
            setResetOpen(false);
            setTemporaryPassword(null);
          }
        }}
      >
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>비밀번호 초기화</AlertDialogTitle>
            <AlertDialogDescription>
              {user.loginId} 계정의 기존 세션은 만료되며, 재로그인이 필요합니다.
            </AlertDialogDescription>
          </AlertDialogHeader>
          {temporaryPassword ? (
            <div className="grid gap-2">
              <Input
                aria-label="임시 비밀번호"
                readOnly
                value={temporaryPassword}
              />
              <Button
                variant="outline"
                onClick={() => navigator.clipboard.writeText(temporaryPassword)}
              >
                임시 비밀번호 복사
              </Button>
            </div>
          ) : (
            <AlertDialogFooter>
              <AlertDialogCancel>취소</AlertDialogCancel>
              <AlertDialogAction
                onClick={(event) => {
                  event.preventDefault();
                  resetMutation.mutate(user.userId, {
                    onSuccess: (result) =>
                      setTemporaryPassword(result.temporaryPassword),
                    onError: showError,
                  });
                }}
              >
                {resetMutation.isPending
                  ? "초기화 중..."
                  : "임시 비밀번호 발급"}
              </AlertDialogAction>
            </AlertDialogFooter>
          )}
          {temporaryPassword && (
            <AlertDialogFooter>
              <AlertDialogAction
                onClick={() => {
                  setResetOpen(false);
                  setTemporaryPassword(null);
                }}
              >
                닫기
              </AlertDialogAction>
            </AlertDialogFooter>
          )}
        </AlertDialogContent>
      </AlertDialog>
    </Dialog>
  );
}

export function AdminUsersPage() {
  const [page, setPage] = useState(0);
  const [managingUser, setManagingUser] = useState<UserView | null>(null);
  const { data, isLoading, isError, refetch } = useAdminUsers(page);

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-center justify-between">
        <h1 className="text-xl font-semibold">계정 관리</h1>
        <CreateUserDialog />
      </div>

      {isLoading && (
        <LoadingSpinner
          className="py-12"
          label="사용자 목록을 불러오는 중..."
        />
      )}
      {isError && <ErrorState onRetry={() => refetch()} />}

      {data && (
        <>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>로그인 ID</TableHead>
                <TableHead>표시명</TableHead>
                <TableHead>이메일</TableHead>
                <TableHead>역할</TableHead>
                <TableHead>상태</TableHead>
                <TableHead className="text-right">작업</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {data.content.map((user) => (
                <TableRow key={user.userId}>
                  <TableCell>{user.loginId}</TableCell>
                  <TableCell>{user.displayName}</TableCell>
                  <TableCell>{user.email || "-"}</TableCell>
                  <TableCell>
                    <Badge
                      variant={user.role === "ADMIN" ? "default" : "secondary"}
                    >
                      {user.role === "ADMIN" ? "관리자" : "사용자"}
                    </Badge>
                  </TableCell>
                  <TableCell>
                    <Badge
                      variant={
                        user.status === "ACTIVE" ? "outline" : "destructive"
                      }
                    >
                      {user.status === "ACTIVE" ? "활성" : "비활성"}
                    </Badge>
                  </TableCell>
                  <TableCell className="text-right">
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() => setManagingUser(user)}
                    >
                      관리
                    </Button>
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

      {managingUser && (
        <ManageUserDialog
          user={managingUser}
          onClose={() => setManagingUser(null)}
        />
      )}
    </div>
  );
}
