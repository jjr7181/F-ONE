package com.company.portal.user.dto;

import java.util.List;

// shortcuts가 null이면 저장된 목록 없음(기본 바로가기 사용), 빈 목록이면 모두 삭제한 상태다.
public record ShortcutsView(List<ShortcutItem> shortcuts, ShortcutLayout layout) {
}
