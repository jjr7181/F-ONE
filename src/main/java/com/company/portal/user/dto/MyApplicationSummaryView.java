package com.company.portal.user.dto;

public record MyApplicationSummaryView(
        long totalCount,
        long pendingCount,
        long rejectedCount,
        long approvedCount) {
}
