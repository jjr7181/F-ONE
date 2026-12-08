package com.company.portal.user.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.company.portal.user.domain.UserHomeLayoutEntity;

public interface UserHomeLayoutRepository extends JpaRepository<UserHomeLayoutEntity, UUID> {
}
