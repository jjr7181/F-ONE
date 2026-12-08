package com.company.portal.user.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.company.portal.common.response.ApiResponse;
import com.company.portal.permission.dto.MyMenuAccessView;
import com.company.portal.permission.service.MenuPermissionService;
import com.company.portal.user.dto.ChangeMyPasswordRequest;
import com.company.portal.user.dto.MyApplicationSummaryView;
import com.company.portal.user.dto.HomeLayoutView;
import com.company.portal.user.dto.MyMemoView;
import com.company.portal.user.dto.ShortcutsView;
import com.company.portal.user.dto.UpdateHomeLayoutRequest;
import com.company.portal.user.dto.UpdateShortcutsRequest;
import com.company.portal.user.service.MyHomeLayoutService;
import com.company.portal.user.service.MyShortcutService;
import com.company.portal.user.dto.UpdateMyMemoRequest;
import com.company.portal.user.service.MyMemoService;
import com.company.portal.user.service.PortalUserPrincipal;
import com.company.portal.user.service.MyApplicationSummaryService;
import com.company.portal.user.service.UserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/me")
@SecurityRequirement(name = "sessionCookie")
@Tag(name = "My Profile", description = "로그인 사용자 본인 정보 관리 API")
public class MyProfileController {

    private final UserService userService;
    private final MenuPermissionService menuPermissionService;
    private final MyApplicationSummaryService myApplicationSummaryService;
    private final MyMemoService myMemoService;
    private final MyHomeLayoutService myHomeLayoutService;
    private final MyShortcutService myShortcutService;

    public MyProfileController(
            UserService userService,
            MenuPermissionService menuPermissionService,
            MyApplicationSummaryService myApplicationSummaryService,
            MyMemoService myMemoService,
            MyHomeLayoutService myHomeLayoutService,
            MyShortcutService myShortcutService) {
        this.userService = userService;
        this.menuPermissionService = menuPermissionService;
        this.myApplicationSummaryService = myApplicationSummaryService;
        this.myMemoService = myMemoService;
        this.myHomeLayoutService = myHomeLayoutService;
        this.myShortcutService = myShortcutService;
    }

    @PatchMapping("/password")
    @SecurityRequirement(name = "csrfToken")
    @Operation(summary = "본인 비밀번호 변경", description = "현재 비밀번호를 검증한 뒤 비밀번호를 변경하고 기존 세션을 만료합니다.")
    public ApiResponse<Void> changePassword(
            @AuthenticationPrincipal PortalUserPrincipal principal,
            @Valid @RequestBody ChangeMyPasswordRequest request) {
        userService.changePassword(principal.userId(), request);
        return ApiResponse.success("비밀번호를 변경했습니다. 다시 로그인해 주세요.", null);
    }

    @GetMapping("/menu-authorizations")
    @Operation(summary = "내 시스템·메뉴 권한 조회", description = "현재 로그인 사용자의 시스템 및 메뉴별 승인 상태를 조회합니다.")
    public ApiResponse<List<MyMenuAccessView>> getMyMenuAccess(
            @AuthenticationPrincipal PortalUserPrincipal principal) {
        return ApiResponse.success(
                "내 시스템·메뉴 권한을 조회했습니다.",
                menuPermissionService.findMyMenuAccess(principal.userId()));
    }

    @GetMapping("/application-summary")
    @Operation(summary = "내 신청 건수 요약", description = "메뉴 권한 및 시스템 등록 신청의 전체·상태별 건수를 조회합니다.")
    public ApiResponse<MyApplicationSummaryView> getMyApplicationSummary(
            @AuthenticationPrincipal PortalUserPrincipal principal) {
        return ApiResponse.success(
                "내 신청 건수를 조회했습니다.",
                myApplicationSummaryService.getSummary(principal.userId()));
    }

    @GetMapping("/memo")
    @Operation(summary = "내 메모 조회", description = "로그인 사용자 본인의 메모를 조회합니다.")
    public ApiResponse<MyMemoView> getMyMemo(@AuthenticationPrincipal PortalUserPrincipal principal) {
        return ApiResponse.success("내 메모를 조회했습니다.", myMemoService.getMemo(principal.userId()));
    }

    @PutMapping("/memo")
    @SecurityRequirement(name = "csrfToken")
    @Operation(summary = "내 메모 저장", description = "로그인 사용자 본인의 메모를 저장합니다.")
    public ApiResponse<MyMemoView> saveMyMemo(
            @AuthenticationPrincipal PortalUserPrincipal principal,
            @Valid @RequestBody UpdateMyMemoRequest request) {
        return ApiResponse.success(
                "내 메모를 저장했습니다.",
                myMemoService.saveMemo(principal.userId(), request.content()));
    }

    @GetMapping("/home-layout")
    @Operation(summary = "내 홈 화면 배치 조회", description = "홈 화면 위젯의 저장된 순서를 조회합니다. 저장된 값이 없으면 기본 순서를 반환합니다.")
    public ApiResponse<HomeLayoutView> getMyHomeLayout(
            @AuthenticationPrincipal PortalUserPrincipal principal) {
        return ApiResponse.success("홈 화면 배치를 조회했습니다.", myHomeLayoutService.getLayout(principal.userId()));
    }

    @PutMapping("/home-layout")
    @SecurityRequirement(name = "csrfToken")
    @Operation(summary = "내 홈 화면 배치 저장", description = "홈 화면 위젯의 순서를 저장합니다.")
    public ApiResponse<HomeLayoutView> saveMyHomeLayout(
            @AuthenticationPrincipal PortalUserPrincipal principal,
            @Valid @RequestBody UpdateHomeLayoutRequest request) {
        return ApiResponse.success(
                "홈 화면 배치를 저장했습니다.",
                myHomeLayoutService.saveLayout(principal.userId(), request.positions()));
    }

    @GetMapping("/shortcuts")
    @Operation(summary = "내 바로가기 조회", description = "홈 화면 바로가기 목록을 조회합니다. 저장된 값이 없으면 shortcuts가 null입니다.")
    public ApiResponse<ShortcutsView> getMyShortcuts(
            @AuthenticationPrincipal PortalUserPrincipal principal) {
        return ApiResponse.success("바로가기를 조회했습니다.", myShortcutService.getShortcuts(principal.userId()));
    }

    @PutMapping("/shortcuts")
    @SecurityRequirement(name = "csrfToken")
    @Operation(summary = "내 바로가기 저장", description = "홈 화면 바로가기 목록 전체를 저장합니다. 외부 주소는 http/https만 허용합니다.")
    public ApiResponse<ShortcutsView> saveMyShortcuts(
            @AuthenticationPrincipal PortalUserPrincipal principal,
            @Valid @RequestBody UpdateShortcutsRequest request) {
        return ApiResponse.success(
                "바로가기를 저장했습니다.",
                myShortcutService.saveShortcuts(principal.userId(), request.shortcuts(), request.layout()));
    }
}
