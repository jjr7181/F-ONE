package com.company.portal.user.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.company.portal.permission.domain.MenuAuthRequestStatus;
import com.company.portal.permission.repository.MenuAuthRequestRepository;
import com.company.portal.system.domain.SystemIntegrationApplicationStatus;
import com.company.portal.system.repository.SystemIntegrationApplicationRepository;

@ExtendWith(MockitoExtension.class)
class MyApplicationSummaryServiceTest {

    @Mock
    private MenuAuthRequestRepository menuAuthRequestRepository;

    @Mock
    private SystemIntegrationApplicationRepository systemIntegrationApplicationRepository;

    @InjectMocks
    private MyApplicationSummaryService service;

    @Test
    void combinesBothApplicationTypesAndCountsAllHistoricalStatusesInTotal() {
        UUID userId = UUID.randomUUID();
        when(menuAuthRequestRepository.countByUserId(userId)).thenReturn(7L);
        when(systemIntegrationApplicationRepository.countByApplicantUserId(userId)).thenReturn(5L);

        when(menuAuthRequestRepository.countByUserIdAndStatus(userId, MenuAuthRequestStatus.PENDING))
                .thenReturn(2L);
        when(systemIntegrationApplicationRepository.countByApplicantUserIdAndStatus(
                userId, SystemIntegrationApplicationStatus.PENDING)).thenReturn(1L);
        when(menuAuthRequestRepository.countByUserIdAndStatus(userId, MenuAuthRequestStatus.REJECTED))
                .thenReturn(1L);
        when(systemIntegrationApplicationRepository.countByApplicantUserIdAndStatus(
                userId, SystemIntegrationApplicationStatus.REJECTED)).thenReturn(2L);
        when(menuAuthRequestRepository.countByUserIdAndStatus(userId, MenuAuthRequestStatus.APPROVED))
                .thenReturn(3L);
        when(systemIntegrationApplicationRepository.countByApplicantUserIdAndStatus(
                userId, SystemIntegrationApplicationStatus.APPROVED)).thenReturn(2L);

        var summary = service.getSummary(userId);

        assertEquals(12L, summary.totalCount());
        assertEquals(3L, summary.pendingCount());
        assertEquals(3L, summary.rejectedCount());
        assertEquals(5L, summary.approvedCount());
    }
}
