package com.company.portal.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SystemIntegrationConfigRequest(
        @Pattern(regexp = "^[A-Z][A-Z0-9_]{1,49}$") String systemId,
        @NotBlank @Size(max = 100) String systemName,
        @Size(max = 2000) String description,
        @NotBlank @Size(max = 2048) String baseUrl,
        @NotBlank @Size(max = 2048) String embeddedBaseUrl,
        @Pattern(regexp = "^/(?!/)[A-Za-z0-9._~!$&'()*+,;=:@%/-]{1,511}$")
        String menuApiPath) {
}
