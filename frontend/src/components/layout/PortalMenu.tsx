import { NavLink } from "react-router-dom";
import {
  Home,
  Send,
  ClipboardList,
  Megaphone,
  UserCog,
  PlugZap,
  type LucideIcon,
} from "lucide-react";
import { cn } from "@/lib/utils";
import { CollapsibleMenuGroup } from "@/components/layout/CollapsibleMenuGroup";

type MenuItem = {
  to: string;
  label: string;
  icon: LucideIcon;
  end?: boolean;
};

const homeItem: MenuItem = { to: "/", label: "포탈 홈", icon: Home, end: true };

const items: MenuItem[] = [
  { to: "/notices", label: "공지사항", icon: Megaphone },
  { to: "/profile", label: "계정 정보", icon: UserCog },
];

const applicationItems: MenuItem[] = [
  { to: "/systems/apply", label: "시스템 등록 신청", icon: PlugZap },
  { to: "/requests/new", label: "메뉴 권한 신청", icon: Send },
  { to: "/requests/me", label: "신청 내역", icon: ClipboardList },
];

function MenuItemLink({
  to,
  label,
  icon: Icon,
  end,
  showIcon = true,
}: MenuItem & { showIcon?: boolean }) {
  return (
    <NavLink
      to={to}
      end={end}
      className={({ isActive }) =>
        cn(
          "flex items-center gap-2 rounded-md px-2 py-1.5 text-sm hover:bg-accent hover:text-accent-foreground",
          isActive && "bg-accent font-medium text-accent-foreground",
        )
      }
    >
      {showIcon && <Icon className="size-4 text-muted-foreground" />}
      {label}
    </NavLink>
  );
}

export function PortalMenu() {
  return (
    <nav className="flex flex-col gap-0.5">
      <MenuItemLink {...homeItem} />
      <CollapsibleMenuGroup
        label="신청 관리"
        icon={ClipboardList}
        activePaths={applicationItems.map(({ to }) => to)}
      >
        {applicationItems.map((item) => (
          <MenuItemLink key={item.to} {...item} showIcon={false} />
        ))}
      </CollapsibleMenuGroup>
      {items.map((item) => (
        <MenuItemLink key={item.to} {...item} />
      ))}
    </nav>
  );
}
