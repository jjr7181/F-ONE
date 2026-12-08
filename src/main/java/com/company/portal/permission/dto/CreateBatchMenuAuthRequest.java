package com.company.portal.permission.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

@Schema(description = "메뉴 권한 일괄 신청")
public record CreateBatchMenuAuthRequest(
        @NotBlank
        @Size(max = 50)
        @Pattern(regexp = "^[A-Z][A-Z0-9_]*$")
        @Schema(description = "업무 시스템 ID", example = "DISASTER")
        String systemId,

        @NotEmpty
        @Size(max = 100)
        @Schema(description = "신청할 메뉴 코드 목록", example = "[\"TRAINING_LIST\", \"TRAINING_DETAIL\"]")
        List<@NotBlank @Size(max = 100) @Pattern(regexp = "^[A-Za-z0-9._-]+$") String> menuCodes,

        @Size(max = 500)
        @Schema(description = "신청 사유", example = "담당 업무 수행을 위해 필요합니다.", nullable = true)
        String requestMessage) {
}
