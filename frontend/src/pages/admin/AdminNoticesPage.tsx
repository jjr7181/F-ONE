import { useState } from "react";
import { useForm, Controller } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { toast } from "sonner";
import { Plus } from "lucide-react";
import {
  useAdminNotices,
  useCreateNoticeMutation,
  useDeleteNoticeMutation,
  useUpdateNoticeMutation,
} from "@/hooks/useAdminNotices";
import { LoadingSpinner } from "@/components/common/LoadingSpinner";
import { ErrorState } from "@/components/common/ErrorState";
import { EmptyState } from "@/components/common/EmptyState";
import { Pagination } from "@/components/common/Pagination";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { RichTextEditor } from "@/components/common/rich-text/RichTextEditor";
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
import type { NoticeView } from "@/types/notice";

const schema = z.object({
  title: z.string().min(1, "제목을 입력해 주세요.").max(200),
  content: z
    .string()
    .min(1, "내용을 입력해 주세요.")
    .refine(
      (value) => stripHtml(value).trim().length > 0,
      "내용을 입력해 주세요.",
    )
    .max(500000, "내용이 너무 깁니다."),
  pinned: z.boolean().optional(),
});
type FormValues = z.infer<typeof schema>;

function stripHtml(html: string) {
  return html.replace(/<[^>]*>/g, "");
}

function NoticeFormDialog({
  notice,
  onClose,
}: {
  notice: NoticeView | null;
  onClose: () => void;
}) {
  const isEdit = Boolean(notice);
  const createMutation = useCreateNoticeMutation();
  const updateMutation = useUpdateNoticeMutation();
  const {
    register,
    control,
    handleSubmit,
    formState: { errors },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: {
      title: notice?.title ?? "",
      content: notice?.content ?? "",
      pinned: notice?.pinned ?? false,
    },
  });

  const onSubmit = handleSubmit((values) => {
    const onSuccess = () => {
      toast.success(
        isEdit ? "공지사항을 수정했습니다." : "공지사항을 등록했습니다.",
      );
      onClose();
    };
    const onError = (error: unknown) => {
      toast.error(
        error instanceof ApiRequestError
          ? error.message
          : "저장에 실패했습니다.",
      );
    };

    if (isEdit && notice) {
      updateMutation.mutate(
        { noticeId: notice.noticeId, payload: values },
        { onSuccess, onError },
      );
    } else {
      createMutation.mutate(values, { onSuccess, onError });
    }
  });

  const isPending = createMutation.isPending || updateMutation.isPending;

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="flex h-[min(80dvh,48rem)] w-[min(85vw,192rem)] max-w-none sm:max-w-none flex-col overflow-hidden">
        <DialogHeader>
          <DialogTitle>
            {isEdit ? "공지사항 수정" : "공지사항 등록"}
          </DialogTitle>
        </DialogHeader>
        <form
          className="flex min-h-0 flex-1 flex-col gap-4 overflow-hidden"
          onSubmit={onSubmit}
        >
          <div className="flex min-h-0 flex-1 flex-col overflow-y-auto pr-1">
            <div className="flex min-h-full flex-col gap-4">
              <div className="flex flex-col gap-2">
                <Label htmlFor="title">제목</Label>
                <Input id="title" {...register("title")} />
                {errors.title && (
                  <p className="text-sm text-destructive">
                    {errors.title.message}
                  </p>
                )}
              </div>
              <div className="flex min-h-0 flex-1 flex-col gap-2">
                <Label>내용</Label>
                <Controller
                  control={control}
                  name="content"
                  render={({ field }) => (
                    <RichTextEditor
                      value={field.value}
                      onChange={field.onChange}
                      className="min-h-[20rem]"
                    />
                  )}
                />
                {errors.content && (
                  <p className="text-sm text-destructive">
                    {errors.content.message}
                  </p>
                )}
              </div>
            </div>
          </div>
          <DialogFooter className="sm:items-center sm:justify-between">
            <div className="flex items-center gap-2">
              <input type="checkbox" id="pinned" {...register("pinned")} />
              <Label htmlFor="pinned">상단 고정</Label>
            </div>
            <Button type="submit" disabled={isPending}>
              {isPending ? "저장 중..." : "저장"}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}

export function AdminNoticesPage() {
  const [page, setPage] = useState(0);
  const [formTarget, setFormTarget] = useState<NoticeView | null | undefined>(
    undefined,
  );
  const [deleteTarget, setDeleteTarget] = useState<NoticeView | null>(null);
  const { data, isLoading, isError, refetch } = useAdminNotices(page);
  const deleteMutation = useDeleteNoticeMutation();

  const handleDelete = () => {
    if (!deleteTarget) return;
    deleteMutation.mutate(deleteTarget.noticeId, {
      onSuccess: () => {
        toast.success("공지사항을 삭제했습니다.");
        setDeleteTarget(null);
      },
      onError: (error) => {
        toast.error(
          error instanceof ApiRequestError
            ? error.message
            : "삭제에 실패했습니다.",
        );
      },
    });
  };

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-center justify-between">
        <h1 className="text-xl font-semibold">공지사항 관리</h1>
        <Button size="sm" onClick={() => setFormTarget(null)}>
          <Plus className="size-4" />
          공지 등록
        </Button>
      </div>

      {isLoading && (
        <LoadingSpinner className="py-12" label="공지사항을 불러오는 중..." />
      )}
      {isError && <ErrorState onRetry={() => refetch()} />}
      {data && data.content.length === 0 && (
        <EmptyState message="등록된 공지사항이 없습니다." />
      )}

      {data && data.content.length > 0 && (
        <>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>제목</TableHead>
                <TableHead>고정</TableHead>
                <TableHead>삭제 여부</TableHead>
                <TableHead>등록일</TableHead>
                <TableHead className="text-right">작업</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {data.content.map((notice) => (
                <TableRow key={notice.noticeId}>
                  <TableCell className="max-w-64 truncate">
                    {notice.title}
                  </TableCell>
                  <TableCell>
                    {notice.pinned ? <Badge>고정</Badge> : "-"}
                  </TableCell>
                  <TableCell>
                    {notice.deleted ? (
                      <Badge variant="destructive">삭제됨</Badge>
                    ) : (
                      "-"
                    )}
                  </TableCell>
                  <TableCell>
                    {new Date(notice.createdAt).toLocaleDateString("ko-KR")}
                  </TableCell>
                  <TableCell className="flex justify-end gap-2">
                    {!notice.deleted && (
                      <>
                        <Button
                          variant="outline"
                          size="sm"
                          onClick={() => setFormTarget(notice)}
                        >
                          수정
                        </Button>
                        <Button
                          variant="outline"
                          size="sm"
                          onClick={() => setDeleteTarget(notice)}
                        >
                          삭제
                        </Button>
                      </>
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

      {formTarget !== undefined && (
        <NoticeFormDialog
          notice={formTarget}
          onClose={() => setFormTarget(undefined)}
        />
      )}

      <AlertDialog
        open={!!deleteTarget}
        onOpenChange={(open) => !open && setDeleteTarget(null)}
      >
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>
              "{deleteTarget?.title}" 공지사항을 삭제하시겠습니까?
            </AlertDialogTitle>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>취소</AlertDialogCancel>
            <AlertDialogAction onClick={handleDelete}>삭제</AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  );
}
