package com.company.portal.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "하위 시스템 서버 간 인증 설정")
public record SaveSystemIntegrationCredentialRequest(
        @NotBlank
        @Size(max = 128)
        @Schema(description = "하위 시스템에서 발급한 API Key 식별자", example = "portal-sync-prod")
        String apiKeyId,

        @NotBlank
        @Size(min = 32, max = 256)
        @Schema(
                description = "공유 HMAC 비밀키 (최소 32자). 암호화 저장되며 응답에는 반환되지 않습니다.",
                accessMode = Schema.AccessMode.WRITE_ONLY)
        String apiSecret) {
}
