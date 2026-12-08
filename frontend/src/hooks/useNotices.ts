import { useQuery } from "@tanstack/react-query";
import { getNotice, getNotices } from "@/api/notices";

export function useNotices(page: number, size = 20) {
  return useQuery({
    queryKey: ["notices", page, size],
    queryFn: () => getNotices(page, size),
  });
}

export function useNotice(noticeId: string | undefined) {
  return useQuery({
    queryKey: ["notices", noticeId],
    queryFn: () => getNotice(noticeId as string),
    enabled: Boolean(noticeId),
  });
}
