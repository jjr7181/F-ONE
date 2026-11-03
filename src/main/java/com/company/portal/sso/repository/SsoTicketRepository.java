package com.company.portal.sso.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.company.portal.sso.domain.SsoTicketEntity;

import jakarta.persistence.LockModeType;

public interface SsoTicketRepository extends JpaRepository<SsoTicketEntity, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select ticket from SsoTicketEntity ticket where ticket.ticketHash = :ticketHash")
    Optional<SsoTicketEntity> findByTicketHashForUpdate(@Param("ticketHash") String ticketHash);
}
