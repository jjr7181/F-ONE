package com.company.portal.user.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateMyMemoRequest(@NotNull @Size(max = 5000) String content) {
}
