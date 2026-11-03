package com.company.portal.permission.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

@Schema(description = "관리자 신청 처리 사유")
public record MenuDecisionRequest(
        @Size(max = 500)
        @Schema(description = "승인 또는 반려 사유", example = "업무상 필요성을 확인했습니다.", nullable = true)
        String reason) {
}
