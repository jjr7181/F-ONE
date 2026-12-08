import { useState } from "react";
import { Link } from "react-router-dom";
import { Pin } from "lucide-react";
import { useNotices } from "@/hooks/useNotices";
import { LoadingSpinner } from "@/components/common/LoadingSpinner";
import { ErrorState } from "@/components/common/ErrorState";
import { EmptyState } from "@/components/common/EmptyState";
import { Pagination } from "@/components/common/Pagination";
import { Card, CardContent } from "@/components/ui/card";

export function NoticesPage() {
  const [page, setPage] = useState(0);
  const { data, isLoading, isError, refetch } = useNotices(page);

  return (
    <div className="flex flex-col gap-4">
      <h1 className="text-xl font-semibold">공지사항</h1>

      {isLoading && (
        <LoadingSpinner className="py-12" label="공지사항을 불러오는 중..." />
      )}
      {isError && <ErrorState onRetry={() => refetch()} />}
      {data && data.content.length === 0 && (
        <EmptyState message="등록된 공지사항이 없습니다." />
      )}

      {data && data.content.length > 0 && (
        <>
          <div className="flex flex-col gap-2">
            {data.content.map((notice) => (
              <Link key={notice.noticeId} to={`/notices/${notice.noticeId}`}>
                <Card className="transition-colors hover:bg-accent/50">
                  <CardContent className="flex items-center justify-between gap-4 py-3">
                    <div className="flex min-w-0 items-center gap-2">
                      {notice.pinned && (
                        <Pin className="size-4 shrink-0 text-primary" />
                      )}
                      <span className="truncate font-medium">
                        {notice.title}
                      </span>
                    </div>
                    <span className="shrink-0 text-xs text-muted-foreground">
                      {new Date(notice.createdAt).toLocaleDateString("ko-KR")}
                    </span>
                  </CardContent>
                </Card>
              </Link>
            ))}
          </div>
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
