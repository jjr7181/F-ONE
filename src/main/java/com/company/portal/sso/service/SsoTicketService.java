package com.company.portal.sso.service;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.common.security.HmacRequestSigner;
import com.company.portal.menu.domain.PortalMenuEntity;
import com.company.portal.menu.domain.SystemMenuEntity;
import com.company.portal.menu.repository.PortalMenuRepository;
import com.company.portal.menu.repository.SystemMenuRepository;
import com.company.portal.permission.domain.UserMenuAuthorizationEntity;
import com.company.portal.permission.repository.UserMenuAuthorizationRepository;
import com.company.portal.sso.domain.SsoTicketAuditEntity;
import com.company.portal.sso.domain.SsoTicketEntity;
import com.company.portal.sso.domain.SsoTicketEventType;
import com.company.portal.sso.dto.CreateSsoTicketRequest;
import com.company.portal.sso.dto.ExchangeSsoTicketRequest;
import com.company.portal.sso.dto.SsoTicketExchangeView;
import com.company.portal.sso.dto.SsoTicketView;
import com.company.portal.sso.repository.SsoTicketAuditRepository;
import com.company.portal.sso.repository.SsoTicketRepository;
import com.company.portal.system.domain.SystemEntity;
import com.company.portal.system.service.SystemIntegrationCredentialService;
import com.company.portal.system.service.SystemIntegrationCredentialService.SigningCredential;
import com.company.portal.system.service.SystemService;
import com.company.portal.system.service.UserSystemAccountService;
import com.company.portal.user.domain.UserEntity;
import com.company.portal.user.domain.UserStatus;
import com.company.portal.user.repository.UserRepository;

@Service
public class SsoTicketService {

    private static final Duration TICKET_LIFETIME = Duration.ofSeconds(60);
    private static final long MAX_REQUEST_CLOCK_SKEW_SECONDS = 60;
    private static final String EXCHANGE_PATH = "/api/v1/sso/tickets/exchange";

    private final UserRepository userRepository;
    private final SystemService systemService;
    private final SystemMenuRepository systemMenuRepository;
    private final PortalMenuRepository portalMenuRepository;
    private final UserMenuAuthorizationRepository authorizationRepository;
    private final SsoTicketRepository ticketRepository;
    private final SsoTicketAuditRepository auditRepository;
    private final SystemIntegrationCredentialService integrationCredentialService;
    private final UserSystemAccountService userSystemAccountService;
    private final SsoRequestNonceService requestNonceService;
    private final HmacRequestSigner hmacRequestSigner;
    private final Clock clock;
    private final SecureRandom secureRandom = new SecureRandom();

    public SsoTicketService(
            UserRepository userRepository,
            SystemService systemService,
            SystemMenuRepository systemMenuRepository,
            PortalMenuRepository portalMenuRepository,
            UserMenuAuthorizationRepository authorizationRepository,
            SsoTicketRepository ticketRepository,
            SsoTicketAuditRepository auditRepository,
            SystemIntegrationCredentialService integrationCredentialService,
            UserSystemAccountService userSystemAccountService,
            SsoRequestNonceService requestNonceService,
            HmacRequestSigner hmacRequestSigner,
            Clock clock) {
        this.userRepository = userRepository;
        this.systemService = systemService;
        this.systemMenuRepository = systemMenuRepository;
        this.portalMenuRepository = portalMenuRepository;
        this.authorizationRepository = authorizationRepository;
        this.ticketRepository = ticketRepository;
        this.auditRepository = auditRepository;
        this.integrationCredentialService = integrationCredentialService;
        this.userSystemAccountService = userSystemAccountService;
        this.requestNonceService = requestNonceService;
        this.hmacRequestSigner = hmacRequestSigner;
        this.clock = clock;
    }

    @Transactional
    public SsoTicketView issue(UUID userId, CreateSsoTicketRequest request) {
        UserEntity user = getActiveUserForUpdate(userId);
        SystemEntity system = getEnabledSystem(request.systemId());
        SystemMenuEntity menu = getVisibleMenu(request.systemId(), request.menuCode());
        requireActiveAuthorization(userId, request.systemId(), request.menuCode());
        integrationCredentialService.getSigningCredential(request.systemId());
        userSystemAccountService.requireAccountConfigured(userId, request.systemId());

        Instant now = clock.instant();
        byte[] ticketBytes = new byte[32];
        secureRandom.nextBytes(ticketBytes);
        String rawTicket = Base64.getUrlEncoder().withoutPadding().encodeToString(ticketBytes);
        SsoTicketEntity ticket = new SsoTicketEntity(
                sha256Hex(rawTicket.getBytes(StandardCharsets.US_ASCII)),
                user.getUserId(),
                system.getSystemId(),
                menu.getMenuCode(),
                now,
                now.plus(TICKET_LIFETIME));
        ticketRepository.saveAndFlush(ticket);
        auditRepository.saveAndFlush(new SsoTicketAuditEntity(
                ticket.getTicketId(),
                user.getUserId(),
                system.getSystemId(),
                menu.getMenuCode(),
                SsoTicketEventType.ISSUED,
                now,
                null));
        return new SsoTicketView(rawTicket, ticket.getExpiresAt(), system.getSystemId(), menu.getMenuCode());
    }

    @Transactional
    public SsoTicketExchangeView exchange(
            ExchangeSsoTicketRequest request,
            String apiKeyId,
            String timestamp,
            String nonce,
            String signature,
            URI requestUri) {
        if (!EXCHANGE_PATH.equals(requestUri.getRawPath())
                || requestUri.getRawQuery() != null
                || !isValidNonce(nonce)
                || !isFreshTimestamp(timestamp)) {
            throw new ApiException(ErrorCode.SSO_REQUEST_AUTH_FAILED);
        }

        SigningCredential credential;
        try {
            credential = integrationCredentialService.getSigningCredential(request.systemId());
        } catch (ApiException exception) {
            if (exception.errorCode() == ErrorCode.INTEGRATION_CREDENTIAL_NOT_FOUND
                    || exception.errorCode() == ErrorCode.INTEGRATION_CREDENTIAL_INVALID) {
                throw new ApiException(ErrorCode.SSO_REQUEST_AUTH_FAILED);
            }
            throw exception;
        }
        if (apiKeyId == null
                || !credential.apiKeyId().equals(apiKeyId)
                || !hmacRequestSigner.verify(
                        apiKeyId,
                        credential.apiSecret(),
                        "POST",
                        requestUri,
                        SsoTicketService.canonicalExchangeBody(request),
                        timestamp,
                        nonce,
                        signature)) {
            throw new ApiException(ErrorCode.SSO_REQUEST_AUTH_FAILED);
        }
        requestNonceService.record(request.systemId(), nonce);

        Instant now = clock.instant();
        SsoTicketEntity ticket = ticketRepository
                .findByTicketHashForUpdate(sha256Hex(request.ticket().getBytes(StandardCharsets.US_ASCII)))
                .orElseThrow(() -> new ApiException(ErrorCode.SSO_TICKET_INVALID));
        if (!ticket.getSystemId().equals(request.systemId())
                || ticket.getConsumedAt() != null
                || !ticket.getExpiresAt().isAfter(now)) {
            throw new ApiException(ErrorCode.SSO_TICKET_INVALID);
        }

        UserEntity user = getActiveUserForUpdate(ticket.getUserId());
        getEnabledSystem(ticket.getSystemId());
        getVisibleMenu(ticket.getSystemId(), ticket.getMenuCode());
        requireActiveAuthorization(ticket.getUserId(), ticket.getSystemId(), ticket.getMenuCode());
        UserSystemAccountService.ExchangeAccountCredential account =
                userSystemAccountService.getExchangeCredential(ticket.getUserId(), ticket.getSystemId());

        ticket.consume(now);
        ticketRepository.saveAndFlush(ticket);
        auditRepository.saveAndFlush(new SsoTicketAuditEntity(
                ticket.getTicketId(),
                ticket.getUserId(),
                ticket.getSystemId(),
                ticket.getMenuCode(),
                SsoTicketEventType.EXCHANGED,
                now,
                sha256Hex(nonce.getBytes(StandardCharsets.US_ASCII))));

        return new SsoTicketExchangeView(
                user.getUserId(),
                user.getDisplayName(),
                ticket.getSystemId(),
                ticket.getMenuCode(),
                account.externalLoginId(),
                account.secret(),
                ticket.getIssuedAt(),
                now);
    }

    public static byte[] canonicalExchangeBody(ExchangeSsoTicketRequest request) {
        return (request.systemId() + "\n" + request.ticket()).getBytes(StandardCharsets.UTF_8);
    }

    private UserEntity getActiveUserForUpdate(UUID userId) {
        UserEntity user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ApiException(ErrorCode.USER_INACTIVE);
        }
        return user;
    }

    private SystemEntity getEnabledSystem(String systemId) {
        SystemEntity system = systemService.getSystemEntity(systemId);
        if (!system.isEnabled()) {
            throw new ApiException(ErrorCode.SYSTEM_DISABLED);
        }
        return system;
    }

    private SystemMenuEntity getVisibleMenu(String systemId, String menuCode) {
        SystemMenuEntity menu = systemMenuRepository.findBySystemIdAndMenuCode(systemId, menuCode)
                .orElseThrow(() -> new ApiException(ErrorCode.MENU_NOT_FOUND));
        PortalMenuEntity portalMenu = portalMenuRepository.findBySystemIdAndMenuCode(systemId, menuCode)
                .orElse(null);
        if (!menu.isActive() || portalMenu == null || !portalMenu.isVisible()) {
            throw new ApiException(ErrorCode.MENU_INACTIVE);
        }
        return menu;
    }

    private void requireActiveAuthorization(UUID userId, String systemId, String menuCode) {
        UserMenuAuthorizationEntity authorization = authorizationRepository
                .findForUpdate(userId, systemId, menuCode)
                .orElse(null);
        if (authorization == null || !authorization.isActive()) {
            throw new ApiException(ErrorCode.MENU_AUTHORIZATION_REQUIRED);
        }
    }

    private boolean isFreshTimestamp(String timestamp) {
        if (timestamp == null || !timestamp.matches("^[0-9]{10,12}$")) {
            return false;
        }
        try {
            long signedAt = Long.parseLong(timestamp);
            long now = clock.instant().getEpochSecond();
            return signedAt >= now - MAX_REQUEST_CLOCK_SKEW_SECONDS
                    && signedAt <= now + MAX_REQUEST_CLOCK_SKEW_SECONDS;
        } catch (NumberFormatException exception) {
            return false;
        }
    }

    private boolean isValidNonce(String nonce) {
        return nonce != null && nonce.matches("^[A-Za-z0-9_-]{24,128}$");
    }

    private String sha256Hex(byte[] value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

}
