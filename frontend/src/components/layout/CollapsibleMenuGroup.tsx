import { useId, useState, type ReactNode } from "react";
import { useLocation } from "react-router-dom";
import { ChevronDown, ChevronRight } from "lucide-react";
import type { LucideIcon } from "lucide-react";
import { cn } from "@/lib/utils";

type CollapsibleMenuGroupProps = {
  label: string;
  icon: LucideIcon;
  activePaths: string[];
  children: ReactNode;
};

export function CollapsibleMenuGroup({
  label,
  icon: Icon,
  activePaths,
  children,
}: CollapsibleMenuGroupProps) {
  const { pathname } = useLocation();
  const contentId = useId();
  const [expanded, setExpanded] = useState(false);
  const isActive = activePaths.some(
    (path) => pathname === path || pathname.startsWith(`${path}/`),
  );

  return (
    <div>
      <button
        type="button"
        aria-expanded={expanded}
        aria-controls={contentId}
        onClick={() => setExpanded((previous) => !previous)}
        className={cn(
          "flex w-full items-center gap-2 rounded-md px-2 py-1.5 text-left text-sm font-medium hover:bg-accent hover:text-accent-foreground",
          isActive && "bg-accent/50 text-accent-foreground",
        )}
      >
        <Icon className="size-4 shrink-0 text-muted-foreground" />
        <span className="flex-1">{label}</span>
        {expanded ? (
          <ChevronDown className="size-3.5 shrink-0" />
        ) : (
          <ChevronRight className="size-3.5 shrink-0" />
        )}
      </button>
      {expanded && (
        <div id={contentId} className="ml-3 rounded-r-md border-l-2 border-border bg-muted/40 py-0.5 pl-2">
          {children}
        </div>
      )}
    </div>
  );
}
