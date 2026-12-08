package com.company.portal.system.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.InOrder;
import org.springframework.jdbc.core.JdbcTemplate;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.system.domain.SystemEntity;
import com.company.portal.system.domain.SystemIntegrationApplicationStatus;
import com.company.portal.system.repository.SystemIntegrationApplicationRepository;
import com.company.portal.system.repository.SystemRepository;
import com.company.portal.user.service.AdminActionAuditService;

class SystemDeletionServiceTest {

    private final SystemRepository systemRepository = mock(SystemRepository.class);
    private final SystemIntegrationApplicationRepository applicationRepository =
            mock(SystemIntegrationApplicationRepository.class);
    private final JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
    private final AdminActionAuditService auditService = mock(AdminActionAuditService.class);
    private final SystemDeletionService service =
            new SystemDeletionService(systemRepository, applicationRepository, jdbcTemplate, auditService);

    private SystemEntity system(boolean enabled) {
        return new SystemEntity("DISASTER", "Disaster", null,
                "https://disaster.example.com/", "https://disaster.example.com/", null, enabled, true);
    }

    @Test
    void rejectsMissingSystem() {
        when(systemRepository.findById("DISASTER")).thenReturn(Optional.empty());

        ApiException exception = assertThrows(ApiException.class,
                () -> service.deleteSystem("DISASTER", UUID.randomUUID()));

        assertEquals(ErrorCode.SYSTEM_NOT_FOUND, exception.errorCode());
    }

    @Test
    void rejectsEnabledSystemWithoutTouchingData() {
        when(systemRepository.findById("DISASTER")).thenReturn(Optional.of(system(true)));

        ApiException exception = assertThrows(ApiException.class,
                () -> service.deleteSystem("DISASTER", UUID.randomUUID()));

        assertEquals(ErrorCode.SYSTEM_DELETE_REQUIRES_DISABLED, exception.errorCode());
        verify(jdbcTemplate, never()).update(anyString(), ArgumentMatchers.<Object[]>any());
    }

    @Test
    void rejectsWhenPendingApplicationExists() {
        when(systemRepository.findById("DISASTER")).thenReturn(Optional.of(system(false)));
        when(applicationRepository.existsBySystemIdAndStatus("DISASTER", SystemIntegrationApplicationStatus.PENDING))
                .thenReturn(true);

        ApiException exception = assertThrows(ApiException.class,
                () -> service.deleteSystem("DISASTER", UUID.randomUUID()));

        assertEquals(ErrorCode.SYSTEM_DELETE_PENDING_APPLICATION, exception.errorCode());
        verify(jdbcTemplate, never()).update(anyString(), ArgumentMatchers.<Object[]>any());
    }

    @Test
    void deletesChildrenBeforeSystemAndRecordsAudit() {
        UUID adminId = UUID.randomUUID();
        when(systemRepository.findById("DISASTER")).thenReturn(Optional.of(system(false)));

        service.deleteSystem("DISASTER", adminId);

        InOrder order = inOrder(jdbcTemplate, auditService);
        order.verify(jdbcTemplate).update(ArgumentMatchers.contains("\"TB_SSO_TICKET_AUDIT\""), ArgumentMatchers.<Object[]>any());
        order.verify(jdbcTemplate).update(ArgumentMatchers.contains("\"TB_SYSTEM_MENU\""), ArgumentMatchers.<Object[]>any());
        order.verify(jdbcTemplate).update(ArgumentMatchers.startsWith("DELETE FROM \"TB_SYSTEM\" "), ArgumentMatchers.<Object[]>any());
        order.verify(auditService).record(adminId, "SYSTEM", "DISASTER", "SYSTEM_DELETED");
    }
}
