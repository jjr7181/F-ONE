package com.company.portal.user.dto;

import java.util.List;

// positions가 null이면 저장된 배치 없음, 빈 목록이면 모든 위젯을 숨긴 상태다.
public record HomeLayoutView(List<HomeWidgetPosition> positions) {
}
