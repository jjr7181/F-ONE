package com.company.portal.system.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.company.portal.common.response.ApiResponse;
import com.company.portal.system.dto.MySystemView;
import com.company.portal.menu.service.MenuQueryService;
import com.company.portal.user.service.PortalUserPrincipal;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/me/systems")
@SecurityRequirement(name = "sessionCookie")
@Tag(name = "My Systems", description = "로그인 사용자가 접근 가능한 업무 시스템 API")
public class MySystemController {

    private final MenuQueryService menuQueryService;

    public MySystemController(MenuQueryService menuQueryService) {
        this.menuQueryService = menuQueryService;
    }

    @GetMapping
    @Operation(summary = "내 업무 시스템 조회", description = "활성 권한과 노출 가능한 메뉴가 있는 활성 시스템만 반환합니다.")
    public ApiResponse<List<MySystemView>> getMySystems(
            @AuthenticationPrincipal PortalUserPrincipal principal) {
        return ApiResponse.success(
                "접근 가능한 업무 시스템을 조회했습니다.",
                menuQueryService.findUserSystems(principal.userId()));
    }
}
