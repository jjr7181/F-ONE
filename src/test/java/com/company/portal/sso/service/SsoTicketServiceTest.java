package com.company.portal.sso.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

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

class SsoTicketServiceTest {

    private static final UUID USER_ID = UUID.fromString("8be7ea52-94f8-44c2-9cbf-69aaab2c4f38");
    private static final String SYSTEM_ID = "DISASTER";
    private static final String MENU_CODE = "TRAINING_LIST";
    private static final String API_KEY_ID = "disaster-portal";
    private static final String API_SECRET = "0123456789abcdef0123456789abcdef";
    private static final URI EXCHANGE_URI = URI.create("/api/v1/sso/tickets/exchange");
    private static final Instant NOW = Instant.parse("2026-11-03T00:00:00Z");

    private final UserRepository userRepository = mock(UserRepository.class);
    private final SystemService systemService = mock(SystemService.class);
    private final SystemMenuRepository systemMenuRepository = mock(SystemMenuRepository.class);
    private final PortalMenuRepository portalMenuRepository = mock(PortalMenuRepository.class);
    private final UserMenuAuthorizationRepository authorizationRepository =
            mock(UserMenuAuthorizationRepository.class);
    private final SsoTicketRepository ticketRepository = mock(SsoTicketRepository.class);
    private final SsoTicketAuditRepository auditRepository = mock(SsoTicketAuditRepository.class);
    private final SystemIntegrationCredentialService integrationCredentialService =
            mock(SystemIntegrationCredentialService.class);
    private final UserSystemAccountService userSystemAccountService = mock(UserSystemAccountService.class);
    private final SsoRequestNonceService requestNonceService = mock(SsoRequestNonceService.class);
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private final HmacRequestSigner signer = mock(HmacRequestSigner.class);

    private SsoTicketService service;

    @BeforeEach
    void setUp() {
        service = new SsoTicketService(
                userRepository,
                systemService,
                systemMenuRepository,
                portalMenuRepository,
                authorizationRepository,
                ticketRepository,
                auditRepository,
                integrationCredentialService,
                userSystemAccountService,
                requestNonceService,
                signer,
                clock);
    }

    @Test
    void issuesShortLivedTicketAndStoresOnlyItsHash() throws Exception {
        mockAuthorizedUser();
        SsoTicketView result = service.issue(
                USER_ID,
                new CreateSsoTicketRequest(SYSTEM_ID, MENU_CODE));

        ArgumentCaptor<SsoTicketEntity> ticketCaptor = ArgumentCaptor.forClass(SsoTicketEntity.class);
        verify(ticketRepository).saveAndFlush(ticketCaptor.capture());
        SsoTicketEntity storedTicket = ticketCaptor.getValue();
        assertEquals(43, result.ticket().length());
        assertNotEquals(result.ticket(), storedTicket.getTicketHash());
        assertEquals(
                HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                        .digest(result.ticket().getBytes(StandardCharsets.US_ASCII))),
                storedTicket.getTicketHash());
        assertEquals(NOW.plusSeconds(60), result.expiresAt());

        ArgumentCaptor<SsoTicketAuditEntity> auditCaptor = ArgumentCaptor.forClass(SsoTicketAuditEntity.class);
        verify(auditRepository).saveAndFlush(auditCaptor.capture());
        assertEquals(SsoTicketEventType.ISSUED, auditCaptor.getValue().getEventType());
        assertEquals(storedTicket.getTicketId(), auditCaptor.getValue().getTicketId());
    }

    @Test
    void exchangeValidatesSignatureAndConsumesTicketWithAudit() throws Exception {
        String rawTicket = "A".repeat(43);
        String ticketHash = sha256(rawTicket);
        SsoTicketEntity ticket = new SsoTicketEntity(
                ticketHash,
                USER_ID,
                SYSTEM_ID,
                MENU_CODE,
                NOW.minusSeconds(10),
                NOW.plusSeconds(50));
        when(ticketRepository.findByTicketHashForUpdate(ticketHash)).thenReturn(Optional.of(ticket));

        UserEntity user = mock(UserEntity.class);
        when(user.getUserId()).thenReturn(USER_ID);
        when(user.getDisplayName()).thenReturn("Portal User");
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user));
        when(systemService.getSystemEntity(SYSTEM_ID)).thenReturn(enabledSystem());
        when(systemMenuRepository.findBySystemIdAndMenuCode(SYSTEM_ID, MENU_CODE))
                .thenReturn(Optional.of(activeMenu()));
        when(portalMenuRepository.findBySystemIdAndMenuCode(SYSTEM_ID, MENU_CODE))
                .thenReturn(Optional.of(new PortalMenuEntity(SYSTEM_ID, MENU_CODE)));
        when(authorizationRepository.findForUpdate(USER_ID, SYSTEM_ID, MENU_CODE))
                .thenReturn(Optional.of(new UserMenuAuthorizationEntity(
                        USER_ID, SYSTEM_ID, MENU_CODE, USER_ID)));
        when(userSystemAccountService.getExchangeCredential(USER_ID, SYSTEM_ID))
                .thenReturn(new UserSystemAccountService.ExchangeAccountCredential(
                        "downstream-user",
                        "downstream-secret"));
        SigningCredential credential = mock(SigningCredential.class);
        when(credential.apiKeyId()).thenReturn(API_KEY_ID);
        when(credential.apiSecret()).thenReturn(API_SECRET);
        when(integrationCredentialService.getSigningCredential(SYSTEM_ID)).thenReturn(credential);

        ExchangeSsoTicketRequest request = new ExchangeSsoTicketRequest(SYSTEM_ID, rawTicket);
        allowSignature();
        String nonce = "n".repeat(24);
        String timestamp = Long.toString(NOW.getEpochSecond());

        SsoTicketExchangeView result = service.exchange(
                request,
                API_KEY_ID,
                timestamp,
                nonce,
                "f".repeat(64),
                EXCHANGE_URI);

        assertEquals(USER_ID, result.userId());
        assertEquals("downstream-user", result.externalLoginId());
        assertEquals("downstream-secret", result.externalSecret());
        assertEquals(NOW, result.exchangedAt());
        assertEquals(NOW, ticket.getConsumedAt());
        verify(requestNonceService).record(SYSTEM_ID, nonce);
        ArgumentCaptor<byte[]> signedBodyCaptor = ArgumentCaptor.forClass(byte[].class);
        verify(signer).verify(
                eq(API_KEY_ID),
                eq(API_SECRET),
                eq("POST"),
                eq(EXCHANGE_URI),
                signedBodyCaptor.capture(),
                eq(timestamp),
                eq(nonce),
                eq("f".repeat(64)));
        assertArrayEquals(
                (SYSTEM_ID + "\n" + rawTicket).getBytes(StandardCharsets.UTF_8),
                signedBodyCaptor.getValue());

        ArgumentCaptor<SsoTicketAuditEntity> auditCaptor = ArgumentCaptor.forClass(SsoTicketAuditEntity.class);
        verify(auditRepository).saveAndFlush(auditCaptor.capture());
        SsoTicketAuditEntity audit = auditCaptor.getValue();
        assertEquals(SsoTicketEventType.EXCHANGED, audit.getEventType());
        assertEquals(sha256(nonce), audit.getRequestNonceHash());
    }

    @Test
    void rejectsTamperedRequestBeforeLookingUpTicket() {
        ExchangeSsoTicketRequest request = new ExchangeSsoTicketRequest(SYSTEM_ID, "A".repeat(43));
        SigningCredential credential = mock(SigningCredential.class);
        when(credential.apiKeyId()).thenReturn(API_KEY_ID);
        when(credential.apiSecret()).thenReturn(API_SECRET);
        when(integrationCredentialService.getSigningCredential(SYSTEM_ID)).thenReturn(credential);

        ApiException exception = assertThrows(
                ApiException.class,
                () -> service.exchange(
                        request,
                        API_KEY_ID,
                        Long.toString(NOW.getEpochSecond()),
                        "n".repeat(24),
                        "0".repeat(64),
                        EXCHANGE_URI));

        assertEquals(ErrorCode.SSO_REQUEST_AUTH_FAILED, exception.errorCode());
        verify(ticketRepository, org.mockito.Mockito.never()).findByTicketHashForUpdate(anyString());
        verify(requestNonceService, org.mockito.Mockito.never()).record(anyString(), anyString());
    }

    @Test
    void rejectsExpiredTicket() {
        String rawTicket = "B".repeat(43);
        String ticketHash = sha256(rawTicket);
        SsoTicketEntity ticket = new SsoTicketEntity(
                ticketHash,
                USER_ID,
                SYSTEM_ID,
                MENU_CODE,
                NOW.minusSeconds(100),
                NOW);
        when(ticketRepository.findByTicketHashForUpdate(ticketHash)).thenReturn(Optional.of(ticket));
        ExchangeSsoTicketRequest request = requestFor(rawTicket);
        allowSignature();
        SigningCredential credential = mock(SigningCredential.class);
        when(credential.apiKeyId()).thenReturn(API_KEY_ID);
        when(credential.apiSecret()).thenReturn(API_SECRET);
        when(integrationCredentialService.getSigningCredential(SYSTEM_ID)).thenReturn(credential);

        ApiException exception = assertThrows(
                ApiException.class,
                () -> service.exchange(
                        request,
                        API_KEY_ID,
                        Long.toString(NOW.getEpochSecond()),
                        "x".repeat(24),
                        "f".repeat(64),
                        EXCHANGE_URI));

        assertEquals(ErrorCode.SSO_TICKET_INVALID, exception.errorCode());
        assertNull(ticket.getConsumedAt());
    }

    @Test
    void rejectsAlreadyConsumedTicket() {
        String rawTicket = "C".repeat(43);
        String ticketHash = sha256(rawTicket);
        SsoTicketEntity ticket = new SsoTicketEntity(
                ticketHash,
                USER_ID,
                SYSTEM_ID,
                MENU_CODE,
                NOW.minusSeconds(10),
                NOW.plusSeconds(50));
        ticket.consume(NOW.minusSeconds(1));
        when(ticketRepository.findByTicketHashForUpdate(ticketHash)).thenReturn(Optional.of(ticket));
        ExchangeSsoTicketRequest request = requestFor(rawTicket);
        allowSignature();
        SigningCredential credential = mock(SigningCredential.class);
        when(credential.apiKeyId()).thenReturn(API_KEY_ID);
        when(credential.apiSecret()).thenReturn(API_SECRET);
        when(integrationCredentialService.getSigningCredential(SYSTEM_ID)).thenReturn(credential);

        ApiException exception = assertThrows(
                ApiException.class,
                () -> service.exchange(
                        request,
                        API_KEY_ID,
                        Long.toString(NOW.getEpochSecond()),
                        "x".repeat(24),
                        "f".repeat(64),
                        EXCHANGE_URI));

        assertEquals(ErrorCode.SSO_TICKET_INVALID, exception.errorCode());
        assertEquals(NOW.minusSeconds(1), ticket.getConsumedAt());
    }

    private void mockAuthorizedUser() {
        UserEntity user = mock(UserEntity.class);
        when(user.getUserId()).thenReturn(USER_ID);
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user));
        when(systemService.getSystemEntity(SYSTEM_ID)).thenReturn(enabledSystem());
        when(systemMenuRepository.findBySystemIdAndMenuCode(SYSTEM_ID, MENU_CODE))
                .thenReturn(Optional.of(activeMenu()));
        when(portalMenuRepository.findBySystemIdAndMenuCode(SYSTEM_ID, MENU_CODE))
                .thenReturn(Optional.of(new PortalMenuEntity(SYSTEM_ID, MENU_CODE)));
        when(authorizationRepository.findForUpdate(USER_ID, SYSTEM_ID, MENU_CODE))
                .thenReturn(Optional.of(new UserMenuAuthorizationEntity(
                        USER_ID, SYSTEM_ID, MENU_CODE, USER_ID)));
    }

    private SystemEntity enabledSystem() {
        return new SystemEntity(
                SYSTEM_ID,
                "Disaster",
                null,
                "https://system.example.com",
                "https://system.example.com/embed",
                "https://system.example.com/api/portal/auth",
                true);
    }

    private SystemMenuEntity activeMenu() {
        return new SystemMenuEntity(
                SYSTEM_ID,
                MENU_CODE,
                null,
                "Training",
                "/training",
                1,
                "Y",
                1,
                NOW);
    }

    private ExchangeSsoTicketRequest requestFor(String ticket) {
        return new ExchangeSsoTicketRequest(SYSTEM_ID, ticket);
    }

    private void allowSignature() {
        when(signer.verify(
                anyString(),
                anyString(),
                eq("POST"),
                eq(EXCHANGE_URI),
                any(byte[].class),
                anyString(),
                anyString(),
                anyString())).thenReturn(true);
    }

    private String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
