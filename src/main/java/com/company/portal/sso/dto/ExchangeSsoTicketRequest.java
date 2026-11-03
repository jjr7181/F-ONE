package com.company.portal.sso.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Size;

@Schema(description = "하위 시스템의 SSO 티켓 교환 요청")
public record ExchangeSsoTicketRequest(
        @NotBlank
        @Size(min = 2, max = 50)
        @Pattern(regexp = "^[A-Z][A-Z0-9_]*$")
        @Schema(description = "등록된 하위 시스템 ID", example = "DISASTER")
        String systemId,

        @NotBlank
        @Size(min = 43, max = 43)
        @Pattern(regexp = "^[A-Za-z0-9_-]{43}$")
        @Schema(
                description = "브라우저에서 전달받은 단회용 티켓",
                example = "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA")
        String ticket) {
}
