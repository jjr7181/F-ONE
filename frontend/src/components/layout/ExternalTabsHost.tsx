import { useEffect, useRef, useState } from "react";
import { ApiRequestError } from "@/api/client";
import { createSsoHandoff, verifyMenuAccess } from "@/api/sso";
import type { MySystemView } from "@/api/systems";
import { ErrorState } from "@/components/common/ErrorState";
import { LoadingSpinner } from "@/components/common/LoadingSpinner";
import { useMySystems } from "@/hooks/useMySystems";
import { cn } from "@/lib/utils";
import { type ExternalTab, useTabStore } from "@/stores/tabStore";

type Connection =
  | { attempt: string; status: "ready"; url: string }
  | { attempt: string; status: "error"; message: string };

async function connect(system: MySystemView, tab: ExternalTab) {
  if (system.ssoRequired) {
    return (await createSsoHandoff(tab.systemId, tab.menuCode)).iframeUrl;
  }
  return (await verifyMenuAccess(tab.systemId, tab.menuCode)).targetUrl;
}

function ExternalSystemTab({
  tab,
  system,
  active,
}: {
  tab: ExternalTab;
  system: MySystemView;
  active: boolean;
}) {
  const [connection, setConnection] = useState<Connection | null>(null);
  const startedFor = useRef<string | null>(null);
  const reconnectTab = useTabStore((state) => state.reconnectTab);
  const attempt = String(tab.reloadToken);
  const current = connection?.attempt === attempt ? connection : null;

  // 처음 활성화될 때(복원된 탭 포함)와 재연결 요청 때만 연결한다.
  // 탭을 전환하는 것만으로는 handoff를 다시 요청하지 않는다.
  useEffect(() => {
    if (!active || startedFor.current === attempt) return;
    startedFor.current = attempt;
    const settle = (next: Connection) => {
      // 재연결로 더 새로운 시도가 시작되었다면 이전 결과는 버린다.
      if (startedFor.current === attempt) setConnection(next);
    };
    connect(system, tab).then(
      (url) => settle({ attempt, status: "ready", url }),
      (error) =>
        settle({
          attempt,
          status: "error",
          message:
            error instanceof ApiRequestError
              ? error.message
              : "외부 시스템 세션 연결을 시작하지 못했습니다.",
        }),
    );
  }, [active, attempt, system, tab]);

  return (
    <div className={cn("h-full min-h-0 w-full", !active && "hidden")}>
      {current?.status === "ready" ? (
        <iframe
          key={attempt}
          title={`외부 업무 시스템 ${tab.key}`}
          src={current.url}
          className="block h-full min-h-0 w-full border-0"
        />
      ) : current?.status === "error" ? (
        <ErrorState
          message={current.message}
          onRetry={() => reconnectTab(tab.key)}
        />
      ) : (
        <LoadingSpinner fullScreen label="외부 시스템 인증 중..." />
      )}
    </div>
  );
}

// 열린 탭의 iframe을 라우트와 무관하게 계속 마운트해 두어 작업 상태를 유지한다.
export function ExternalTabsHost({ activeKey }: { activeKey: string | null }) {
  const tabs = useTabStore((state) => state.tabs);
  const { data: systems } = useMySystems();

  return (
    <>
      {tabs.map((tab) => {
        const system = systems?.find((item) => item.systemId === tab.systemId);
        if (!system) return null;
        return (
          <ExternalSystemTab
            key={tab.key}
            tab={tab}
            system={system}
            active={tab.key === activeKey}
          />
        );
      })}
    </>
  );
}
