import { useState } from "react";
import { useForm, Controller } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { toast } from "sonner";
import { Plus, RefreshCw } from "lucide-react";
import {
  useAdminSystems,
  useCreateSystemMutation,
  useDeleteSystemMutation,
  useMenuSyncRuns,
  useTriggerMenuSyncMutation,
  useUpdateSystemMutation,
} from "@/hooks/useAdminSystems";
import { AdminMenusPage } from "@/pages/admin/AdminMenusPage";
import { LoadingSpinner } from "@/components/common/LoadingSpinner";
import { ErrorState } from "@/components/common/ErrorState";
import { EmptyState } from "@/components/common/EmptyState";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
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
  Dialog,
  DialogContent,
  DialogFooter,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from "@/components/ui/dialog";
import { ApiRequestError } from "@/api/client";
import type { SystemView } from "@/types/admin-system";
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
  systemId: z
    .string()
    .regex(/^[A-Z][A-Z0-9_]*$/, "대문자/숫자/밑줄로 시작은 대문자여야 합니다."),
  systemName: z.string().min(1, "시스템명을 입력해 주세요."),
  description: z.string().optional(),
  baseUrl: z.string().url("올바른 URL 형식이 아닙니다."),
  embeddedBaseUrl: z.string().url("올바른 URL 형식이 아닙니다."),
});
type CreateFormValues = z.infer<typeof createSchema>;

function CreateSystemDialog() {
  const [open, setOpen] = useState(false);
  const createMutation = useCreateSystemMutation();
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<CreateFormValues>({ resolver: zodResolver(createSchema) });

  const onSubmit = handleSubmit((values) => {
    createMutation.mutate(values, {
      onSuccess: () => {
        toast.success("업무 시스템을 등록했습니다.");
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
    });
  });

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button size="sm">
          <Plus className="size-4" />
          시스템 등록
        </Button>
      </DialogTrigger>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>업무 시스템 등록</DialogTitle>
        </DialogHeader>
        <form className="flex flex-col gap-4" onSubmit={onSubmit}>
          <div className="flex flex-col gap-2">
            <Label htmlFor="systemId">시스템 ID (대문자)</Label>
            <Input
              id="systemId"
              placeholder="DISASTER"
              {...register("systemId")}
            />
            {errors.systemId && (
              <p className="text-sm text-destructive">
                {errors.systemId.message}
              </p>
            )}
          </div>
          <div className="flex flex-col gap-2">
            <Label htmlFor="systemName">시스템명</Label>
            <Input id="systemName" {...register("systemName")} />
            {errors.systemName && (
              <p className="text-sm text-destructive">
                {errors.systemName.message}
              </p>
            )}
          </div>
          <div className="flex flex-col gap-2">
            <Label htmlFor="description">설명</Label>
            <Textarea id="description" {...register("description")} />
          </div>
          <div className="flex flex-col gap-2">
            <Label htmlFor="baseUrl">기본 URL</Label>
            <Input
              id="baseUrl"
              placeholder="https://..."
              {...register("baseUrl")}
            />
            {errors.baseUrl && (
              <p className="text-sm text-destructive">
                {errors.baseUrl.message}
              </p>
            )}
          </div>
          <div className="flex flex-col gap-2">
            <Label htmlFor="embeddedBaseUrl">임베디드 URL</Label>
            <Input
              id="embeddedBaseUrl"
              placeholder="https://..."
              {...register("embeddedBaseUrl")}
            />
            {errors.embeddedBaseUrl && (
              <p className="text-sm text-destructive">
                {errors.embeddedBaseUrl.message}
              </p>
            )}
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
  systemName: z.string().min(1),
  description: z.string().optional(),
  baseUrl: z.string().url(),
  embeddedBaseUrl: z.string().url(),
  enabled: z.boolean(),
});
type EditFormValues = z.infer<typeof editSchema>;

function SystemInfoTab({
  system,
  onDeleted,
}: {
  system: SystemView;
  onDeleted: () => void;
}) {
  const updateMutation = useUpdateSystemMutation();
  const deleteMutation = useDeleteSystemMutation();
  const [confirmDelete, setConfirmDelete] = useState(false);
  // 체크박스는 클릭 즉시 반영되지 않고, 확인창에서 승인해야 폼 값만 바뀐다.
  // 실제 서버 반영은 다른 필드와 마찬가지로 "저장" 버튼을 눌러야 이루어진다.
  const [pendingEnabled, setPendingEnabled] = useState<boolean | null>(null);
  const {
    register,
    handleSubmit,
    control,
    formState: { errors },
  } = useForm<EditFormValues>({
    resolver: zodResolver(editSchema),
    defaultValues: {
      systemName: system.systemName,
      description: system.description ?? "",
      baseUrl: system.baseUrl,
      embeddedBaseUrl: system.embeddedBaseUrl,
      enabled: system.enabled,
    },
  });

  const onSubmit = handleSubmit((values) => {
    updateMutation.mutate(
      { systemId: system.systemId, payload: values },
      {
        onSuccess: () => toast.success("시스템 정보를 수정했습니다."),
        onError: (error) => {
          toast.error(
            error instanceof ApiRequestError
              ? error.message
              : "수정에 실패했습니다.",
          );
        },
      },
    );
  });

  return (
    <form className="flex flex-col gap-4" onSubmit={onSubmit}>
      <div className="flex flex-col gap-2">
        <Label htmlFor="systemName">시스템명</Label>
        <Input id="systemName" {...register("systemName")} />
        {errors.systemName && (
          <p className="text-sm text-destructive">
            {errors.systemName.message}
          </p>
        )}
      </div>
      <div className="flex flex-col gap-2">
        <Label htmlFor="description">설명</Label>
        <Textarea id="description" {...register("description")} />
      </div>
      <div className="flex flex-col gap-2">
        <Label htmlFor="baseUrl">기본 URL</Label>
        <Input id="baseUrl" {...register("baseUrl")} />
        {errors.baseUrl && (
          <p className="text-sm text-destructive">{errors.baseUrl.message}</p>
        )}
      </div>
      <div className="flex flex-col gap-2">
        <Label htmlFor="embeddedBaseUrl">임베디드 URL</Label>
        <Input id="embeddedBaseUrl" {...register("embeddedBaseUrl")} />
      </div>
      <div className="flex items-center gap-2">
        <Controller
          control={control}
          name="enabled"
          render={({ field }) => (
            <>
              <input
                type="checkbox"
                id="enabled"
                checked={field.value}
                onChange={(event) => setPendingEnabled(event.target.checked)}
              />
              <Label htmlFor="enabled">사용 여부</Label>
              <AlertDialog
                open={pendingEnabled !== null}
                onOpenChange={(open) => !open && setPendingEnabled(null)}
              >
                <AlertDialogContent>
                  <AlertDialogHeader>
                    <AlertDialogTitle>
                      {system.systemName} ({system.systemId})을(를){" "}
                      {pendingEnabled ? "활성화" : "비활성화"}하시겠습니까?
                    </AlertDialogTitle>
                  </AlertDialogHeader>
                  <AlertDialogFooter>
                    <AlertDialogCancel
                      onClick={() => setPendingEnabled(null)}
                    >
                      취소
                    </AlertDialogCancel>
                    <AlertDialogAction
                      onClick={(event) => {
                        event.preventDefault();
                        if (pendingEnabled !== null) {
                          field.onChange(pendingEnabled);
                        }
                        setPendingEnabled(null);
                      }}
                    >
                      확인
                    </AlertDialogAction>
                  </AlertDialogFooter>
                </AlertDialogContent>
              </AlertDialog>
            </>
          )}
        />
      </div>
      <Button
        type="submit"
        disabled={updateMutation.isPending}
        className="w-fit"
      >
        {updateMutation.isPending ? "저장 중..." : "저장"}
      </Button>
      {!system.enabled && (
        <div className="mt-2 flex flex-col gap-2 border-t pt-4">
          <p className="text-sm text-muted-foreground">
            비활성화된 시스템은 영구 삭제할 수 있습니다. 메뉴, 권한, 등록 신청,
            SSO 이력이 함께 삭제되며 복구할 수 없습니다.
          </p>
          <Button
            type="button"
            variant="destructive"
            className="w-fit"
            onClick={() => setConfirmDelete(true)}
          >
            시스템 삭제
          </Button>
          <AlertDialog open={confirmDelete} onOpenChange={setConfirmDelete}>
            <AlertDialogContent>
              <AlertDialogHeader>
                <AlertDialogTitle>
                  {system.systemName} ({system.systemId})을(를) 영구
                  삭제하시겠습니까?
                </AlertDialogTitle>
                <AlertDialogDescription>
                  연관된 메뉴, 사용자 권한, 등록 신청, SSO 이력이 모두 삭제되며
                  복구할 수 없습니다.
                </AlertDialogDescription>
              </AlertDialogHeader>
              <AlertDialogFooter>
                <AlertDialogCancel>취소</AlertDialogCancel>
                <AlertDialogAction
                  disabled={deleteMutation.isPending}
                  onClick={(event) => {
                    event.preventDefault();
                    deleteMutation.mutate(system.systemId, {
                      onSuccess: () => {
                        toast.success("업무 시스템을 삭제했습니다.");
                        setConfirmDelete(false);
                        onDeleted();
                      },
                      onError: (error) => {
                        setConfirmDelete(false);
                        toast.error(
                          error instanceof ApiRequestError
                            ? error.message
                            : "삭제에 실패했습니다.",
                        );
                      },
                    });
                  }}
                >
                  {deleteMutation.isPending ? "삭제 중..." : "삭제"}
                </AlertDialogAction>
              </AlertDialogFooter>
            </AlertDialogContent>
          </AlertDialog>
        </div>
      )}
    </form>
  );
}

function MenuSyncTab({ systemId }: { systemId: string }) {
  const { data: runs, isLoading, refetch } = useMenuSyncRuns(systemId);
  const syncMutation = useTriggerMenuSyncMutation();

  const handleSync = () => {
    syncMutation.mutate(systemId, {
      onSuccess: () => {
        toast.success("메뉴 동기화를 요청했습니다.");
        refetch();
      },
      onError: (error) => {
        toast.error(
          error instanceof ApiRequestError
            ? error.message
            : "동기화 요청에 실패했습니다.",
        );
      },
    });
  };

  return (
    <div className="flex flex-col gap-4">
      <Button
        onClick={handleSync}
        disabled={syncMutation.isPending}
        className="w-fit"
        size="sm"
      >
        <RefreshCw className="size-4" />
        {syncMutation.isPending ? "동기화 중..." : "지금 동기화"}
      </Button>

      {isLoading && <LoadingSpinner className="justify-start py-2" />}
      {runs && runs.length === 0 && (
        <EmptyState message="동기화 이력이 없습니다." />
      )}
      {runs && runs.length > 0 && (
        <div className="max-h-[min(55dvh,34rem)] overflow-auto rounded-md border">
          <Table className="min-w-[52rem]">
            <TableHeader>
              <TableRow>
                <TableHead className="sticky top-0 z-10 w-44 bg-background">
                  시작 시각
                </TableHead>
                <TableHead className="sticky top-0 z-10 w-28 bg-background">
                  상태
                </TableHead>
                <TableHead className="sticky top-0 z-10 w-20 bg-background">
                  메뉴 수
                </TableHead>
                <TableHead className="sticky top-0 z-10 w-32 bg-background">
                  신규/변경/비활성
                </TableHead>
                <TableHead className="sticky top-0 z-10 min-w-64 bg-background">
                  오류
                </TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {runs.map((run) => (
                <TableRow key={run.syncRunId}>
                  <TableCell className="whitespace-nowrap">
                    {new Date(run.startedAt).toLocaleString("ko-KR")}
                  </TableCell>
                  <TableCell>
                    <Badge
                      variant={
                        run.status === "SUCCEEDED"
                          ? "default"
                          : run.status === "FAILED"
                            ? "destructive"
                            : "secondary"
                      }
                    >
                      {run.status}
                    </Badge>
                  </TableCell>
                  <TableCell>{run.menuCount}</TableCell>
                  <TableCell className="whitespace-nowrap">
                    {run.addedCount}/{run.updatedCount}/{run.deactivatedCount}
                  </TableCell>
                  <TableCell className="min-w-64 whitespace-normal break-words">
                    {run.errorMessage ?? "-"}
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </div>
      )}
    </div>
  );
}

function SystemDetailDialog({
  system,
  onClose,
}: {
  system: SystemView;
  onClose: () => void;
}) {
  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="flex max-h-[calc(100dvh-1rem)] w-[min(96vw,80rem)] max-w-none flex-col overflow-hidden">
        <DialogHeader>
          <DialogTitle>{system.systemName}</DialogTitle>
        </DialogHeader>
        <Tabs
          defaultValue="info"
          className="flex min-h-0 flex-1 flex-col overflow-hidden"
        >
          <TabsList>
            <TabsTrigger value="info">정보 수정</TabsTrigger>
            <TabsTrigger value="sync">메뉴 동기화</TabsTrigger>
          </TabsList>
          <TabsContent value="info">
            <SystemInfoTab system={system} onDeleted={onClose} />
          </TabsContent>
          <TabsContent value="sync" className="min-h-0 flex-1 overflow-y-auto">
            <MenuSyncTab systemId={system.systemId} />
          </TabsContent>
        </Tabs>
      </DialogContent>
    </Dialog>
  );
}

function SystemsManagementTab() {
  const { data: systems, isLoading, isError, refetch } = useAdminSystems();
  const [selected, setSelected] = useState<SystemView | null>(null);

  return (
    <div className="flex flex-col gap-4">
      <div className="flex justify-end">
        <CreateSystemDialog />
      </div>

      {isLoading && (
        <LoadingSpinner
          className="py-12"
          label="시스템 목록을 불러오는 중..."
        />
      )}
      {isError && <ErrorState onRetry={() => refetch()} />}
      {systems && systems.length === 0 && (
        <EmptyState message="등록된 업무 시스템이 없습니다." />
      )}

      {systems && systems.length > 0 && (
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>시스템 ID</TableHead>
              <TableHead>시스템명</TableHead>
              <TableHead>기본 URL</TableHead>
              <TableHead>사용 여부</TableHead>
              <TableHead>SSO 설정</TableHead>
              <TableHead className="text-right">작업</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {systems.map((system) => (
              <TableRow key={system.systemId}>
                <TableCell>{system.systemId}</TableCell>
                <TableCell>{system.systemName}</TableCell>
                <TableCell className="max-w-48 truncate">
                  {system.baseUrl}
                </TableCell>
                <TableCell>
                  <Badge variant={system.enabled ? "default" : "outline"}>
                    {system.enabled ? "사용" : "중지"}
                  </Badge>
                </TableCell>
                <TableCell>
                  <Badge variant={system.ssoRequired ? "default" : "outline"}>
                    {system.ssoRequired ? "사용" : "미사용"}
                  </Badge>
                </TableCell>
                <TableCell className="text-right">
                  <Button
                    variant="outline"
                    size="sm"
                    onClick={() => setSelected(system)}
                  >
                    관리
                  </Button>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      )}

      {selected && (
        <SystemDetailDialog
          system={selected}
          onClose={() => setSelected(null)}
        />
      )}
    </div>
  );
}

export function AdminSystemsPage() {
  return (
    <div className="flex flex-col gap-4">
      <h1 className="text-xl font-semibold">등록 시스템 관리</h1>

      <Tabs defaultValue="systems">
        <TabsList>
          <TabsTrigger value="systems">시스템 관리</TabsTrigger>
          <TabsTrigger value="menus">메뉴 관리</TabsTrigger>
        </TabsList>
        <TabsContent value="systems">
          <SystemsManagementTab />
        </TabsContent>
        <TabsContent value="menus">
          <AdminMenusPage />
        </TabsContent>
      </Tabs>
    </div>
  );
}
