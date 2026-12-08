import { Badge } from "@/components/ui/badge";
import type { MenuAuthRequestStatus } from "@/types/permission";

const STATUS_LABEL: Record<MenuAuthRequestStatus, string> = {
  PENDING: "승인 대기",
  APPROVED: "승인 완료",
  REJECTED: "반려",
  CANCELLED: "취소됨",
  REVOKED: "권한 회수",
};

const STATUS_VARIANT: Record<
  MenuAuthRequestStatus,
  "default" | "secondary" | "destructive" | "outline"
> = {
  PENDING: "secondary",
  APPROVED: "default",
  REJECTED: "destructive",
  CANCELLED: "outline",
  REVOKED: "destructive",
};

interface StatusBadgeProps {
  status: MenuAuthRequestStatus;
}

export function StatusBadge({ status }: StatusBadgeProps) {
  return <Badge variant={STATUS_VARIANT[status]}>{STATUS_LABEL[status]}</Badge>;
}
