package com.company.portal.user.dto;

import java.time.Instant;

public record MyMemoView(String content, Instant updatedAt) {
}
