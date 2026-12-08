package com.company.portal.user.service;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.company.portal.user.domain.AdminActionAuditEntity;
import com.company.portal.user.repository.AdminActionAuditRepository;

@Service
public class AdminActionAuditService {

    private final AdminActionAuditRepository repository;

    public AdminActionAuditService(AdminActionAuditRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void record(UUID actorUserId, String targetType, String targetId, String action) {
        repository.save(new AdminActionAuditEntity(actorUserId, targetType, targetId, action));
    }
}
