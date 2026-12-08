package com.company.portal.user.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.company.portal.user.domain.UserMemoEntity;

public interface UserMemoRepository extends JpaRepository<UserMemoEntity, UUID> {
}
