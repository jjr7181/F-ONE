import { useMemo, useState } from "react";
import { NavLink } from "react-router-dom";
import { ChevronDown, ChevronRight, Folder, FileText } from "lucide-react";
import type { MenuView } from "@/types/menu";
import type { MySystemView } from "@/api/systems";
import { cn } from "@/lib/utils";

interface SystemNode extends MenuView {
  children: SystemNode[];
}

function buildTree(menus: MenuView[]): Map<string, SystemNode[]> {
  const bySystem = new Map<string, MenuView[]>();
  for (const menu of menus) {
    const list = bySystem.get(menu.systemId) ?? [];
    list.push(menu);
    bySystem.set(menu.systemId, list);
  }

  const result = new Map<string, SystemNode[]>();
  for (const [systemId, systemMenus] of bySystem) {
    const sorted = [...systemMenus].sort((a, b) => a.sortOrder - b.sortOrder);
    const nodeByCode = new Map<string, SystemNode>(
      sorted.map((menu) => [menu.menuCode, { ...menu, children: [] }]),
    );
    const roots: SystemNode[] = [];
    for (const node of nodeByCode.values()) {
      if (node.parentCode && nodeByCode.has(node.parentCode)) {
        nodeByCode.get(node.parentCode)!.children.push(node);
      } else {
        roots.push(node);
      }
    }
    result.set(systemId, roots);
  }
  return result;
}

function MenuNode({ node, depth }: { node: SystemNode; depth: number }) {
  const [expanded, setExpanded] = useState(true);
  const hasChildren = node.children.length > 0;

  return (
    <div>
      <div className="flex items-center" style={{ paddingLeft: depth * 12 }}>
        <NavLink
          to={`/systems/${node.systemId}/${node.menuCode}`}
          className={({ isActive }) =>
            cn(
              "flex min-w-0 flex-1 items-center gap-2 truncate rounded-md px-2 py-1.5 text-sm hover:bg-accent hover:text-accent-foreground",
              isActive && "bg-accent font-medium text-accent-foreground",
            )
          }
        >
          <FileText className="size-3.5 shrink-0 text-muted-foreground" />
          <span className="truncate">{node.menuName}</span>
        </NavLink>
        {hasChildren && (
          <button
            type="button"
            onClick={() => setExpanded((prev) => !prev)}
            className="flex size-5 shrink-0 items-center justify-center text-muted-foreground"
            aria-label={expanded ? "접기" : "펼치기"}
          >
            {expanded ? (
              <ChevronDown className="size-3.5" />
            ) : (
              <ChevronRight className="size-3.5" />
            )}
          </button>
        )}
      </div>
      {hasChildren && expanded && (
        <div>
          {node.children.map((child) => (
            <MenuNode
              key={`${child.systemId}-${child.menuCode}`}
              node={child}
              depth={depth + 1}
            />
          ))}
        </div>
      )}
    </div>
  );
}

function SystemGroup({
  systemId,
  systemName,
  nodes,
}: {
  systemId: string;
  systemName?: string;
  nodes: SystemNode[];
}) {
  const [expanded, setExpanded] = useState(true);

  return (
    <div>
      <button
        type="button"
        onClick={() => setExpanded((prev) => !prev)}
        className="flex w-full items-center gap-2 rounded-md px-2 py-1.5 text-sm font-medium hover:bg-accent"
      >
        <Folder className="size-4 text-muted-foreground" />
        {/* /api/v1/me/menus 응답에 systemName이 없어 일반 사용자에게는 systemId만 표시 가능 */}
        <span className="flex-1 truncate text-left">
          {systemName ?? systemId}
        </span>
        {expanded ? (
          <ChevronDown className="size-3.5 shrink-0" />
        ) : (
          <ChevronRight className="size-3.5 shrink-0" />
        )}
      </button>
      {expanded && (
        <div className="mt-0.5">
          {nodes.map((node) => (
            <MenuNode
              key={`${node.systemId}-${node.menuCode}`}
              node={node}
              depth={1}
            />
          ))}
        </div>
      )}
    </div>
  );
}

interface SystemTreeProps {
  menus: MenuView[];
  systems?: MySystemView[];
}

export function SystemTree({ menus, systems = [] }: SystemTreeProps) {
  const tree = useMemo(
    () => buildTree(menus.filter((menu) => menu.active && menu.visible)),
    [menus],
  );

  if (tree.size === 0) {
    return (
      <p className="px-2 py-3 text-xs text-muted-foreground">
        이용 가능한 업무 시스템이 없습니다.
      </p>
    );
  }

  return (
    <div className="flex flex-col gap-2">
      {[...tree.entries()].map(([systemId, nodes]) => (
        <SystemGroup
          key={systemId}
          systemId={systemId}
          systemName={
            systems.find((system) => system.systemId === systemId)?.systemName
          }
          nodes={nodes}
        />
      ))}
    </div>
  );
}
