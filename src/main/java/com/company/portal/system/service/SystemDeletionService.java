package com.company.portal.system.service;

import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.system.domain.SystemEntity;
import com.company.portal.system.domain.SystemIntegrationApplicationStatus;
import com.company.portal.system.repository.SystemIntegrationApplicationRepository;
import com.company.portal.system.repository.SystemRepository;
import com.company.portal.user.service.AdminActionAuditService;

/**
 * Physically removes a disabled system and everything that references it. Deletion order
 * follows the foreign keys (children first) and runs in a single transaction so a failure
 * leaves the system untouched.
 */
@Service
public class SystemDeletionService {

    private final SystemRepository systemRepository;
    private final SystemIntegrationApplicationRepository applicationRepository;
    private final JdbcTemplate jdbcTemplate;
    private final AdminActionAuditService auditService;

    public SystemDeletionService(
            SystemRepository systemRepository,
            SystemIntegrationApplicationRepository applicationRepository,
            JdbcTemplate jdbcTemplate,
            AdminActionAuditService auditService) {
        this.systemRepository = systemRepository;
        this.applicationRepository = applicationRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.auditService = auditService;
    }

    @Transactional
    public void deleteSystem(String systemId, UUID adminUserId) {
        SystemEntity system = systemRepository.findById(systemId)
                .orElseThrow(() -> new ApiException(ErrorCode.SYSTEM_NOT_FOUND));
        if (system.isEnabled()) {
            throw new ApiException(ErrorCode.SYSTEM_DELETE_REQUIRES_DISABLED);
        }
        if (applicationRepository.existsBySystemIdAndStatus(systemId, SystemIntegrationApplicationStatus.PENDING)) {
            throw new ApiException(ErrorCode.SYSTEM_DELETE_PENDING_APPLICATION);
        }

        delete("DELETE FROM \"TB_SSO_TICKET_AUDIT\" WHERE \"SYSTEM_ID\" = ?", systemId);
        delete("DELETE FROM \"TB_SSO_TICKET\" WHERE \"SYSTEM_ID\" = ?", systemId);
        delete("DELETE FROM \"TB_SSO_EXCHANGE_NONCE\" WHERE \"SYSTEM_ID\" = ?", systemId);
        delete("DELETE FROM \"TB_SSO_ONBOARDING_TEST_TICKET\" WHERE \"SYSTEM_ID\" = ?", systemId);
        delete("DELETE FROM \"TB_USER_MENU_AUTH\" WHERE \"SYSTEM_ID\" = ?", systemId);
        delete("DELETE FROM \"TB_MENU_AUTH_REQUEST\" WHERE \"SYSTEM_ID\" = ?", systemId);
        delete("DELETE FROM \"TB_PORTAL_MENU\" WHERE \"SYSTEM_ID\" = ?", systemId);

        // Integration tests are only reachable through applications, so remove both in one statement.
        jdbcTemplate.update("""
                WITH removed AS (
                    DELETE FROM "TB_SYSTEM_INTEGRATION_APPLICATION" WHERE "SYSTEM_ID" = ? RETURNING "TEST_ID"
                )
                DELETE FROM "TB_SYSTEM_INTEGRATION_TEST" WHERE "TEST_ID" IN (SELECT "TEST_ID" FROM removed)
                """, systemId);

        delete("DELETE FROM \"TB_MENU_SYNC_RUN\" WHERE \"SYSTEM_ID\" = ?", systemId);
        delete("DELETE FROM \"TB_SYSTEM_MENU\" WHERE \"SYSTEM_ID\" = ?", systemId);
        delete("DELETE FROM \"TB_USER_SYSTEM_ACCOUNT\" WHERE \"SYSTEM_ID\" = ?", systemId);
        // TB_SYSTEM_INTEGRATION_CREDENTIAL is removed by ON DELETE CASCADE.
        delete("DELETE FROM \"TB_SYSTEM\" WHERE \"SYSTEM_ID\" = ?", systemId);

        auditService.record(adminUserId, "SYSTEM", systemId, "SYSTEM_DELETED");
    }

    private void delete(String sql, String systemId) {
        jdbcTemplate.update(sql, systemId);
    }
}
