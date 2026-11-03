package com.company.portal.user.controller;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.company.portal.common.response.ApiResponse;
import com.company.portal.common.response.PageResponse;
import com.company.portal.user.dto.CreateUserRequest;
import com.company.portal.user.dto.UpdateUserRequest;
import com.company.portal.user.dto.UserView;
import com.company.portal.user.service.UserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@Validated
@RestController
@RequestMapping("/api/v1/users")
@SecurityRequirement(name = "sessionCookie")
@Tag(name = "Users", description = "ADMIN 역할이 필요한 사용자 관리 API")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @Operation(summary = "사용자 목록 조회", description = "관리자 권한으로 사용자 목록을 페이지 단위로 조회합니다.")
    public ApiResponse<PageResponse<UserView>> getUsers(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        Page<UserView> users = userService.findUsers(page, size);
        return ApiResponse.success(
                "사용자 목록을 조회했습니다.",
                PageResponse.from(users, users.getContent()));
    }

    @GetMapping("/{userId}")
    @Operation(summary = "사용자 상세 조회", description = "사용자 ID로 기본 정보를 조회합니다.")
    public ApiResponse<UserView> getUser(@PathVariable UUID userId) {
        return ApiResponse.success("사용자 정보를 조회했습니다.", userService.findUser(userId));
    }

    @PostMapping
    @SecurityRequirement(name = "csrfToken")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "사용자 등록", description = "관리자가 사용자를 등록하고 최초 비밀번호를 설정합니다.")
    public ApiResponse<UserView> createUser(@Valid @RequestBody CreateUserRequest request) {
        return ApiResponse.success("사용자를 등록했습니다.", userService.createUser(request));
    }

    @PatchMapping("/{userId}")
    @SecurityRequirement(name = "csrfToken")
    @Operation(summary = "사용자 수정", description = "사용자 표시명, 이메일, 역할 또는 활성 상태를 수정합니다.")
    public ApiResponse<UserView> updateUser(
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateUserRequest request) {
        return ApiResponse.success("사용자 정보를 수정했습니다.", userService.updateUser(userId, request));
    }
}
