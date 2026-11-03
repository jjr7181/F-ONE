package com.company.portal.menu.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.company.portal.common.response.ApiResponse;
import com.company.portal.menu.dto.MenuView;
import com.company.portal.menu.service.MenuQueryService;
import com.company.portal.user.service.PortalUserPrincipal;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/me/menus")
@SecurityRequirement(name = "sessionCookie")
@Tag(name = "My Menus", description = "로그인 사용자의 승인된 업무 메뉴 API")
public class MyMenuController {

    private final MenuQueryService menuQueryService;

    public MyMenuController(MenuQueryService menuQueryService) {
        this.menuQueryService = menuQueryService;
    }

    @GetMapping
    @Operation(
            summary = "내 승인 메뉴 조회",
            description = "승인된 권한, 활성 시스템/메뉴, 포탈 표시 여부를 모두 만족하는 메뉴만 반환합니다.")
    public ApiResponse<List<MenuView>> getMyMenus(
            @AuthenticationPrincipal PortalUserPrincipal principal) {
        return ApiResponse.success(
                "승인된 메뉴를 조회했습니다.",
                menuQueryService.findUserMenus(principal.userId()));
    }
}
