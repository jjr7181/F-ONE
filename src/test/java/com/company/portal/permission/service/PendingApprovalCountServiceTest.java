package com.company.portal.permission.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import com.company.portal.permission.domain.MenuAuthRequestStatus;
import com.company.portal.permission.repository.MenuAuthRequestRepository;
import com.company.portal.system.domain.SystemIntegrationApplicationStatus;
import com.company.portal.system.repository.SystemIntegrationApplicationRepository;

class PendingApprovalCountServiceTest {

    @Test
    void sumsPendingMenuRequestsAndSystemApplications() {
        MenuAuthRequestRepository menu = mock(MenuAuthRequestRepository.class);
        SystemIntegrationApplicationRepository system = mock(SystemIntegrationApplicationRepository.class);
        when(menu.countByStatus(MenuAuthRequestStatus.PENDING)).thenReturn(3L);
        when(system.countByStatus(SystemIntegrationApplicationStatus.PENDING)).thenReturn(2L);

        var view = new PendingApprovalCountService(menu, system).count();

        assertThat(view.menuRequests()).isEqualTo(3);
        assertThat(view.systemApplications()).isEqualTo(2);
        assertThat(view.total()).isEqualTo(5);
    }
}
