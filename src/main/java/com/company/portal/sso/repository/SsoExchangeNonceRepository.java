package com.company.portal.sso.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.company.portal.sso.domain.SsoExchangeNonceEntity;

public interface SsoExchangeNonceRepository extends JpaRepository<SsoExchangeNonceEntity, UUID> {
}
