package com.company.portal.user.service;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.company.portal.permission.domain.MenuAuthRequestStatus;
import com.company.portal.permission.repository.MenuAuthRequestRepository;
import com.company.portal.system.domain.SystemIntegrationApplicationStatus;
import com.company.portal.system.repository.SystemIntegrationApplicationRepository;
import com.company.portal.user.dto.MyApplicationSummaryView;

@Service
public class MyApplicationSummaryService {

    private final MenuAuthRequestRepository menuAuthRequestRepository;
    private final SystemIntegrationApplicationRepository systemIntegrationApplicationRepository;

    public MyApplicationSummaryService(
            MenuAuthRequestRepository menuAuthRequestRepository,
            SystemIntegrationApplicationRepository systemIntegrationApplicationRepository) {
        this.menuAuthRequestRepository = menuAuthRequestRepository;
        this.systemIntegrationApplicationRepository = systemIntegrationApplicationRepository;
    }

    @Transactional(readOnly = true)
    public MyApplicationSummaryView getSummary(UUID userId) {
        long menuTotal = menuAuthRequestRepository.countByUserId(userId);
        long systemTotal = systemIntegrationApplicationRepository.countByApplicantUserId(userId);
        long pending = countMenu(userId, MenuAuthRequestStatus.PENDING)
                + countSystem(userId, SystemIntegrationApplicationStatus.PENDING);
        long rejected = countMenu(userId, MenuAuthRequestStatus.REJECTED)
                + countSystem(userId, SystemIntegrationApplicationStatus.REJECTED);
        long approved = countMenu(userId, MenuAuthRequestStatus.APPROVED)
                + countSystem(userId, SystemIntegrationApplicationStatus.APPROVED);
        return new MyApplicationSummaryView(menuTotal + systemTotal, pending, rejected, approved);
    }

    private long countMenu(UUID userId, MenuAuthRequestStatus status) {
        return menuAuthRequestRepository.countByUserIdAndStatus(userId, status);
    }

    private long countSystem(UUID userId, SystemIntegrationApplicationStatus status) {
        return systemIntegrationApplicationRepository.countByApplicantUserIdAndStatus(userId, status);
    }
}
