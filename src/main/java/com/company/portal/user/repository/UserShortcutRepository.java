package com.company.portal.user.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.company.portal.user.domain.UserShortcutEntity;

public interface UserShortcutRepository extends JpaRepository<UserShortcutEntity, UUID> {
}
