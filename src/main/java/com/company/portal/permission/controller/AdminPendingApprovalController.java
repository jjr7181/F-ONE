package com.company.portal.permission.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.company.portal.common.response.ApiResponse;
import com.company.portal.permission.dto.PendingApprovalCountView;
import com.company.portal.permission.service.PendingApprovalCountService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/admin/approvals")
@SecurityRequirement(name = "sessionCookie")
@Tag(name = "Admin Approvals", description = "ADMIN 역할이 필요한 승인 대기 건수 API")
public class AdminPendingApprovalController {

    private final PendingApprovalCountService service;

    public AdminPendingApprovalController(PendingApprovalCountService service) {
        this.service = service;
    }

    @GetMapping("/pending-count")
    @Operation(summary = "승인 대기 건수 조회", description = "메뉴 권한 신청과 시스템 등록 신청의 PENDING 건수를 반환합니다.")
    public ApiResponse<PendingApprovalCountView> getPendingCount() {
        return ApiResponse.success("승인 대기 건수를 조회했습니다.", service.count());
    }
}
