package com.company.portal.permission.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.company.portal.permission.domain.MenuAuthRequestStatus;
import com.company.portal.permission.dto.PendingApprovalCountView;
import com.company.portal.permission.repository.MenuAuthRequestRepository;
import com.company.portal.system.domain.SystemIntegrationApplicationStatus;
import com.company.portal.system.repository.SystemIntegrationApplicationRepository;

@Service
public class PendingApprovalCountService {

    private final MenuAuthRequestRepository menuRequests;
    private final SystemIntegrationApplicationRepository systemApplications;

    public PendingApprovalCountService(
            MenuAuthRequestRepository menuRequests,
            SystemIntegrationApplicationRepository systemApplications) {
        this.menuRequests = menuRequests;
        this.systemApplications = systemApplications;
    }

    @Transactional(readOnly = true)
    public PendingApprovalCountView count() {
        long menu = menuRequests.countByStatus(MenuAuthRequestStatus.PENDING);
        long system = systemApplications.countByStatus(SystemIntegrationApplicationStatus.PENDING);
        return new PendingApprovalCountView(menu, system, menu + system);
    }
}
