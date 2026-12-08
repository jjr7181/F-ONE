export interface RecentVisit {
  systemId: string;
  menuCode: string;
  visitedAt: number;
}

export const MAX_RECENT_VISITS = 10;

const key = (userId: string) => `f-one:recent-visits:${userId}`;

export function readRecentVisits(userId: string): RecentVisit[] {
  try {
    const parsed: unknown = JSON.parse(localStorage.getItem(key(userId)) ?? "[]");
    if (!Array.isArray(parsed)) return [];
    return parsed
      .filter(
        (item): item is RecentVisit =>
          typeof item?.systemId === "string" &&
          typeof item?.menuCode === "string" &&
          typeof item?.visitedAt === "number",
      )
      .slice(0, MAX_RECENT_VISITS);
  } catch {
    return [];
  }
}

// 시스템·메뉴 조합별로 가장 최근 한 건만 남긴다. 시스템 ID와 메뉴 코드만 저장하며 계정 정보는 저장하지 않는다.
export function recordRecentVisit(
  userId: string,
  systemId: string,
  menuCode: string,
) {
  try {
    const others = readRecentVisits(userId).filter(
      (visit) => !(visit.systemId === systemId && visit.menuCode === menuCode),
    );
    const next = [{ systemId, menuCode, visitedAt: Date.now() }, ...others];
    localStorage.setItem(
      key(userId),
      JSON.stringify(next.slice(0, MAX_RECENT_VISITS)),
    );
  } catch {
    // 저장소를 쓸 수 없어도 시스템 접속에는 영향을 주지 않는다.
  }
}

export function formatVisitedAt(visitedAt: number, now = Date.now()) {
  const minutes = Math.floor((now - visitedAt) / 60_000);
  if (minutes < 1) return "방금 전";
  if (minutes < 60) return `${minutes}분 전`;
  const hours = Math.floor(minutes / 60);
  if (hours < 24) return `${hours}시간 전`;
  return `${Math.floor(hours / 24)}일 전`;
}
