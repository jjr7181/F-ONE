package com.company.portal.user.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateHomeLayoutRequest(@NotNull @Size(max = 20) List<@Valid HomeWidgetPosition> positions) {
}
