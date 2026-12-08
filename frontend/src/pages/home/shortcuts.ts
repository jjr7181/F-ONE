import type { ShortcutItem } from "@/api/me";

export const MAX_SHORTCUTS = 100;

// 사이드바 "포탈 서비스" 메뉴(PortalMenu.tsx)와 같은 경로. 백엔드 MyShortcutService.PORTAL_PATHS와도 같아야 한다.
export const PORTAL_SHORTCUTS: ShortcutItem[] = [
  { type: "PORTAL", label: "공지사항", target: "/notices" },
  { type: "PORTAL", label: "계정 정보", target: "/profile" },
  { type: "PORTAL", label: "시스템 등록 신청", target: "/systems/apply" },
  { type: "PORTAL", label: "메뉴 권한 신청", target: "/requests/new" },
  { type: "PORTAL", label: "신청 내역", target: "/requests/me" },
];

export const DEFAULT_SHORTCUTS: ShortcutItem[] = [
  PORTAL_SHORTCUTS[2],
  PORTAL_SHORTCUTS[3],
  { type: "PORTAL", label: "나의 신청 내역", target: "/requests/me" },
];

// 스킴이 없으면 https를 붙인다. http/https가 아니거나 형식이 틀리면 null.
export function normalizeExternalUrl(raw: string): string | null {
  const value = raw.trim();
  if (!value) return null;
  const hasScheme = /^[a-z][a-z0-9+.-]*:\/\//i.test(value);
  if (!hasScheme && /^[a-z][a-z0-9+.-]*:(?!\d+(\/|$))/i.test(value)) {
    return null;
  }
  try {
    const url = new URL(hasScheme ? value : `https://${value}`);
    if (!["http:", "https:"].includes(url.protocol) || url.username) {
      return null;
    }
    return url.hostname ? url.toString().replace(/\/$/, "") : null;
  } catch {
    return null;
  }
}
