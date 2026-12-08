import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  createAdminNotice,
  deleteAdminNotice,
  getAdminNotices,
  updateAdminNotice,
  type SaveNoticeRequest,
} from "@/api/admin/notices";

export function useAdminNotices(page: number, size = 20) {
  return useQuery({
    queryKey: ["admin", "notices", page, size],
    queryFn: () => getAdminNotices(page, size),
  });
}

export function useCreateNoticeMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: SaveNoticeRequest) => createAdminNotice(payload),
    onSuccess: () =>
      queryClient.invalidateQueries({ queryKey: ["admin", "notices"] }),
  });
}

export function useUpdateNoticeMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({
      noticeId,
      payload,
    }: {
      noticeId: string;
      payload: SaveNoticeRequest;
    }) => updateAdminNotice(noticeId, payload),
    onSuccess: () =>
      queryClient.invalidateQueries({ queryKey: ["admin", "notices"] }),
  });
}

export function useDeleteNoticeMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (noticeId: string) => deleteAdminNotice(noticeId),
    onSuccess: () =>
      queryClient.invalidateQueries({ queryKey: ["admin", "notices"] }),
  });
}
