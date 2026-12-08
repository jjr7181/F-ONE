package com.company.portal.user.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// layout을 생략하면 저장된 배열 방향을 유지한다(저장된 값이 없으면 세로).
public record UpdateShortcutsRequest(
        @NotNull @Size(max = 100) List<@Valid ShortcutItem> shortcuts,
        ShortcutLayout layout) {
}
