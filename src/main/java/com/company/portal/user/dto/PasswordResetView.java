package com.company.portal.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "1회만 확인할 수 있는 임시 비밀번호")
public record PasswordResetView(
        @Schema(description = "임시 비밀번호. 전달 후 저장하거나 로그에 기록하지 마세요.")
        String temporaryPassword) {
}
