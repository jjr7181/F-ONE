import { useParams, Link } from "react-router-dom";
import DOMPurify from "dompurify";
import { ArrowLeft, Pin } from "lucide-react";
import { useNotice } from "@/hooks/useNotices";
import { LoadingSpinner } from "@/components/common/LoadingSpinner";
import { ErrorState } from "@/components/common/ErrorState";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";

export function NoticeDetailPage() {
  const { noticeId } = useParams<{ noticeId: string }>();
  const { data: notice, isLoading, isError, refetch } = useNotice(noticeId);

  return (
    <div className="flex flex-col gap-4">
      <Button variant="ghost" size="sm" className="w-fit" asChild>
        <Link to="/notices">
          <ArrowLeft className="size-4" />
          목록으로
        </Link>
      </Button>

      {isLoading && (
        <LoadingSpinner className="py-12" label="공지사항을 불러오는 중..." />
      )}
      {isError && <ErrorState onRetry={() => refetch()} />}

      {notice && (
        <Card>
          <CardHeader>
            <CardTitle className="flex items-center gap-2 text-lg">
              {notice.pinned && <Pin className="size-4 text-primary" />}
              {notice.title}
            </CardTitle>
            <p className="text-xs text-muted-foreground">
              {new Date(notice.createdAt).toLocaleString("ko-KR")}
            </p>
          </CardHeader>
          <CardContent>
            {/* 백엔드에서 1차 sanitize된 값을 렌더링 시점에 DOMPurify로 한 번 더
                정제해 저장형 XSS를 방지한다. */}
            <div
              className="notice-content text-sm"
              dangerouslySetInnerHTML={{
                __html: DOMPurify.sanitize(notice.content),
              }}
            />
          </CardContent>
        </Card>
      )}
    </div>
  );
}
