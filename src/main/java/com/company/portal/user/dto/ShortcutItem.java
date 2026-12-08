package com.company.portal.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// type이 PORTAL이면 target은 포탈 내부 경로, EXTERNAL이면 http(s) 주소다.
public record ShortcutItem(
        @NotNull ShortcutType type,
        @NotBlank @Size(max = 30) String label,
        @NotBlank @Size(max = 500) String target) {
}
