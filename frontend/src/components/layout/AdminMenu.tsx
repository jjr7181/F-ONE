import { NavLink } from "react-router-dom";
import {
  Users,
  Server,
  FileCheck2,
  Megaphone,
} from "lucide-react";
import { cn } from "@/lib/utils";
import { usePendingApprovalCount } from "@/hooks/useAdminPermissions";
import { CollapsibleMenuGroup } from "@/components/layout/CollapsibleMenuGroup";

// 접속/운영 이력, 관리자 변경 이력 메뉴는 대응하는 백엔드 API가 없어 제외함 (docs 참고)
const items = [
  { to: "/admin/requests", label: "신청 승인 관리", icon: FileCheck2 },
  { to: "/admin/systems", label: "등록 시스템 관리", icon: Server },
  { to: "/admin/notices", label: "공지사항 관리", icon: Megaphone },
];

export function AdminMenu() {
  const pendingTotal = usePendingApprovalCount().data?.total ?? 0;
  return (
    <nav className="flex flex-col gap-0.5">
      <CollapsibleMenuGroup
        label="사용자 관리"
        icon={Users}
        activePaths={["/admin/users", "/admin/permissions"]}
      >
        <NavLink
          to="/admin/users"
          className={({ isActive }) =>
            cn(
              "flex items-center rounded-md px-2 py-1.5 text-sm hover:bg-accent hover:text-accent-foreground",
              isActive && "bg-accent font-medium text-accent-foreground",
            )
          }
        >
          계정 관리
        </NavLink>
        <NavLink
          to="/admin/permissions"
          className={({ isActive }) =>
            cn(
              "flex items-center rounded-md px-2 py-1.5 text-sm hover:bg-accent hover:text-accent-foreground",
              isActive && "bg-accent font-medium text-accent-foreground",
            )
          }
        >
          사용자 권한 관리
        </NavLink>
      </CollapsibleMenuGroup>
      {items.map(({ to, label, icon: Icon }) => (
        <NavLink
          key={to}
          to={to}
          className={({ isActive }) =>
            cn(
              "flex items-center gap-2 rounded-md px-2 py-1.5 text-sm hover:bg-accent hover:text-accent-foreground",
              isActive && "bg-accent font-medium text-accent-foreground",
            )
          }
        >
          <Icon className="size-4 text-muted-foreground" />
          <span className="flex-1">{label}</span>
          {to === "/admin/requests" && pendingTotal > 0 && (
            <span
              aria-label={`승인 대기 ${pendingTotal}건`}
              className="min-w-5 rounded-full bg-destructive px-1.5 text-center text-[11px] font-semibold leading-5 text-white"
            >
              {pendingTotal > 99 ? "99+" : pendingTotal}
            </span>
          )}
        </NavLink>
      ))}
    </nav>
  );
}
