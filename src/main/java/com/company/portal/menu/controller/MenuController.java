package com.company.portal.menu.controller;

import org.springframework.data.domain.Page;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.company.portal.common.response.ApiResponse;
import com.company.portal.common.response.PageResponse;
import com.company.portal.menu.dto.MenuView;
import com.company.portal.menu.service.MenuQueryService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@Validated
@RestController
@RequestMapping("/api/v1/menus")
@SecurityRequirement(name = "sessionCookie")
@Tag(name = "Menus", description = "관리자용 동기화 메뉴 조회 API")
public class MenuController {

    private final MenuQueryService menuQueryService;

    public MenuController(MenuQueryService menuQueryService) {
        this.menuQueryService = menuQueryService;
    }

    @GetMapping
    @Operation(summary = "전체 동기화 메뉴 조회", description = "전체 업무 시스템의 원본 메뉴와 포탈 표시 정보를 페이지 단위로 조회합니다.")
    public ApiResponse<PageResponse<MenuView>> getAllMenus(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        Page<MenuView> menus = menuQueryService.findAllMenus(page, size);
        return ApiResponse.success(
                "전체 메뉴를 조회했습니다.",
                PageResponse.from(menus, menus.getContent()));
    }
}
