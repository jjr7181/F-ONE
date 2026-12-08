package com.company.portal.user.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

// rows/cols가 없으면 위젯의 기본 크기를 사용한다.
public record HomeWidgetPosition(
        @NotBlank String widgetId,
        @Min(0) @Max(5) int row,
        @Min(0) @Max(5) int col,
        @Min(1) @Max(6) Integer rows,
        @Min(1) @Max(6) Integer cols) {
}
