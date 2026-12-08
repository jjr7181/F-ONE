package com.company.portal.system.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.net.URI;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.menu.service.MenuSnapshotValidator;
import com.company.portal.system.domain.SystemIntegrationApplicationEntity;
import com.company.portal.system.domain.SystemIntegrationTestEntity;
import com.company.portal.system.dto.SubmitSystemIntegrationApplicationRequest;
import com.company.portal.system.dto.SystemIntegrationConfigRequest;
import com.company.portal.system.repository.SystemIntegrationApplicationRepository;
import com.company.portal.system.repository.SystemIntegrationTestRepository;
import com.company.portal.sso.service.ExternalLoginHandoffClient;
import com.company.portal.user.domain.PortalRole;
import com.company.portal.user.domain.UserEntity;
import com.company.portal.user.domain.UserStatus;
import com.company.portal.user.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class SystemIntegrationApplicationServiceTest {

    @Mock SafeExternalHttpClient httpClient;
        @Mock MenuSnapshotValidator snapshotValidator;
        @Spy ObjectMapper objectMapper = new ObjectMapper();
    @Mock SystemIntegrationTestRepository testRepository;
    @Mock SystemIntegrationApplicationRepository applicationRepository;
    @Mock SystemService systemService;
    @Mock UserRepository userRepository;
    @Mock ExternalIntegrationNetworkPolicy networkPolicy;
    @Mock ExternalLoginHandoffClient externalLoginClient;
    @InjectMocks SystemIntegrationApplicationService service;

    @Test
    void rejectsInvalidSchemeBeforeContactingMenuApi() throws Exception {
        UUID applicantId = UUID.randomUUID();
        when(userRepository.findById(applicantId)).thenReturn(Optional.of(
                new UserEntity("applicant", "Applicant", null, PortalRole.USER, UserStatus.ACTIVE)));
        var result = service.test(applicantId, new SystemIntegrationConfigRequest(
                "NEW_PORTAL", "New Portal", null, "http://public.example.com/",
                "https://public.example.com/embed/", "/api/portal/menus"), true);
        assertEquals("FAILED", result.steps().get(0).status());
        verify(httpClient, never()).get(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void fullConnectionTestChecksExternalLoginForTheFirstEnabledMenu() throws Exception {
        UUID applicantId = UUID.randomUUID();
        when(userRepository.findById(applicantId)).thenReturn(Optional.of(
                new UserEntity("1180540", "Applicant", null, PortalRole.USER, UserStatus.ACTIVE)));
        URI menuUri = URI.create("https://public.example.com/api/portal/menus");
        when(httpClient.get(menuUri, Map.of())).thenReturn(new SafeExternalHttpClient.Response(200, Map.of(), """
                {"systemId":"NEW_PORTAL","version":1,"menus":[
                  {"menuCode":"DISABLED","parentCode":null,"menuName":"Disabled","menuUrl":"/embed/disabled","sortOrder":0,"useYn":"N"},
                  {"menuCode":"HOME","parentCode":null,"menuName":"Home","menuUrl":"/embed/home","sortOrder":2,"useYn":"Y"},
                  {"menuCode":"WORK","parentCode":null,"menuName":"Work","menuUrl":"/embed/work","sortOrder":1,"useYn":"Y"}
                ]}
                """));
        when(externalLoginClient.request("https://public.example.com/", "1180540", "WORK"))
                .thenReturn("AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA");

        when(testRepository.saveAndFlush(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> invocation.getArgument(0));
        var result = service.test(applicantId, new SystemIntegrationConfigRequest(
                "NEW_PORTAL", "New Portal", null, "https://public.example.com/",
                "https://public.example.com/embed/", "/api/portal/menus"), true);

        assertTrue(result.success());
        assertTrue(result.testId() != null);
        assertTrue(result.steps().stream()
                .anyMatch(step -> step.code().equals("EXTERNAL_LOGIN") && step.status().equals("SUCCESS")));
        verify(externalLoginClient).request("https://public.example.com/", "1180540", "WORK");
    }

    @Test
    void fullConnectionTestDoesNotIssueProofWhenExternalLoginIsRejected() throws Exception {
        UUID applicantId = UUID.randomUUID();
        when(userRepository.findById(applicantId)).thenReturn(Optional.of(
                new UserEntity("1180540", "Applicant", null, PortalRole.USER, UserStatus.ACTIVE)));
        when(httpClient.get(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(new SafeExternalHttpClient.Response(200, Map.of(), """
                        {"systemId":"NEW_PORTAL","version":1,"menus":[
                          {"menuCode":"HOME","parentCode":null,"menuName":"Home","menuUrl":"/embed/home","sortOrder":1,"useYn":"Y"}
                        ]}
                        """));
        when(externalLoginClient.request(
                "https://public.example.com/", "1180540", "HOME"))
                .thenThrow(new ApiException(ErrorCode.SSO_HANDOFF_FAILED));

        var result = service.test(applicantId, new SystemIntegrationConfigRequest(
                "NEW_PORTAL", "New Portal", null, "https://public.example.com/",
                "https://public.example.com/embed/", "/api/portal/menus"), true);

        assertEquals(false, result.success());
        assertEquals(null, result.testId());
        assertEquals("FAILED", result.steps().get(result.steps().size() - 1).status());
        verify(testRepository, never()).saveAndFlush(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void allowsHttpUrlsWhenLocalDevelopmentPolicyIsActive() throws Exception {
        UUID applicantId = UUID.randomUUID();
        when(networkPolicy.isLocalDevelopment()).thenReturn(true);
        when(userRepository.findById(applicantId)).thenReturn(Optional.of(
                new UserEntity("applicant", "Applicant", null, PortalRole.USER, UserStatus.ACTIVE)));
        SystemIntegrationConfigRequest config = new SystemIntegrationConfigRequest(
                "DUMMY_EXTERNAL", "Dummy External System", null, "http://localhost:8090",
                "http://localhost:3100/embed", "/api/portal/menus");
        URI menuUri = URI.create("http://localhost:8090/api/portal/menus");
        when(httpClient.get(menuUri, Map.of())).thenReturn(new SafeExternalHttpClient.Response(200, Map.of(),
                "{\"systemId\":\"DUMMY_EXTERNAL\",\"version\":1,\"menus\":[{\"menuCode\":\"HOME\",\"parentCode\":null,\"menuName\":\"Home\",\"menuUrl\":\"/embed/home\",\"sortOrder\":1,\"useYn\":\"Y\"}]}"));
        when(testRepository.saveAndFlush(org.mockito.ArgumentMatchers.any())).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.test(applicantId, config, true);
        assertTrue(result.success());
    }

    @Test
    void rejectsHttpUrlsWhenLocalDevelopmentPolicyIsNotActive() throws Exception {
        UUID applicantId = UUID.randomUUID();
        when(userRepository.findById(applicantId)).thenReturn(Optional.of(
                new UserEntity("applicant", "Applicant", null, PortalRole.USER, UserStatus.ACTIVE)));
        var result = service.test(applicantId, new SystemIntegrationConfigRequest(
                "DUMMY_EXTERNAL", "Dummy External System", null, "http://localhost:8090",
                "http://localhost:3100/embed", "/api/portal/menus"), true);
        assertEquals("FAILED", result.steps().get(0).status());
        verify(httpClient, never()).get(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void menuConnectionFailureDoesNotIssueProof() throws Exception {
        UUID applicantId = UUID.randomUUID();
        when(userRepository.findById(applicantId)).thenReturn(Optional.of(
                new UserEntity("applicant", "Applicant", null, PortalRole.USER, UserStatus.ACTIVE)));
        when(httpClient.get(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenThrow(new java.io.IOException("unreachable"));
        var result = service.test(applicantId, new SystemIntegrationConfigRequest(
                "NEW_PORTAL", "New Portal", null, "https://public.example.com/",
                "https://public.example.com/embed/", "/api/portal/menus"), true);
        assertEquals(false, result.success());
        assertTrue(result.steps().stream().anyMatch(step -> step.code().equals("MENU_API") && step.status().equals("FAILED")));
        verify(testRepository, never()).saveAndFlush(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void testsMenuWithoutRequestingBaseUrlAndAllowsEmbeddedPath() throws Exception {
        UUID applicantId = UUID.randomUUID();
        SystemIntegrationConfigRequest config = new SystemIntegrationConfigRequest(
                "NEW_PORTAL", "New Portal", null, "https://public.example.com/",
                "https://public.example.com/embed/", "/api/portal/menus");
        when(userRepository.findById(applicantId)).thenReturn(Optional.of(
                new UserEntity("applicant", "Applicant", null, PortalRole.USER, UserStatus.ACTIVE)));
        URI menuUri = URI.create("https://public.example.com/api/portal/menus");
        when(httpClient.get(menuUri, Map.of())).thenReturn(new SafeExternalHttpClient.Response(200, Map.of(),
                "{\"systemId\":\"NEW_PORTAL\",\"version\":1,\"menus\":[{\"menuCode\":\"HOME\",\"parentCode\":null,\"menuName\":\"Home\",\"menuUrl\":\"/embed/home\",\"sortOrder\":1,\"useYn\":\"Y\"}]}"));
        when(testRepository.saveAndFlush(org.mockito.ArgumentMatchers.any())).thenAnswer(invocation -> invocation.getArgument(0));

        assertTrue(service.test(applicantId, config, true).success());
        verify(httpClient, never()).get(URI.create("https://public.example.com/"), Map.of());
    }

    @Test
    void submissionRejectsAnotherUsersTestProof() {
        UUID applicantId = UUID.randomUUID();
        UUID otherUserId = UUID.randomUUID();
        UUID testId = UUID.randomUUID();
        SystemIntegrationConfigRequest config = new SystemIntegrationConfigRequest(
                "NEW_PORTAL", "New Portal", null, "https://public.example.com/",
                "https://public.example.com/embed/", "/api/portal/menus");
        when(userRepository.findByIdForUpdate(applicantId)).thenReturn(Optional.of(
                new UserEntity("applicant", "Applicant", null, PortalRole.USER, UserStatus.ACTIVE)));
        when(testRepository.findByIdForUpdate(testId)).thenReturn(Optional.of(new SystemIntegrationTestEntity(
                otherUserId, "some-hash", Instant.now(), Instant.now().plusSeconds(600))));

        ApiException exception = assertThrows(ApiException.class, () -> service.submit(applicantId,
                new SubmitSystemIntegrationApplicationRequest(testId, config, true, "연동 신청")));

        assertEquals(ErrorCode.INVALID_REQUEST, exception.errorCode());
        verify(applicationRepository, never()).saveAndFlush(org.mockito.ArgumentMatchers.any());
    }

    @Test
        void submissionRejectsExpiredOrChangedConfigurationProof() throws Exception {
        UUID applicantId = UUID.randomUUID();
        UUID testId = UUID.randomUUID();
        SystemIntegrationConfigRequest config = new SystemIntegrationConfigRequest(
                "NEW_PORTAL", "New Portal", null, "https://public.example.com/",
                "https://public.example.com/embed/", "/api/portal/menus");
        when(userRepository.findByIdForUpdate(applicantId)).thenReturn(Optional.of(
                new UserEntity("applicant", "Applicant", null, PortalRole.USER, UserStatus.ACTIVE)));
        String configHash = java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                .digest(objectMapper.writeValueAsBytes(config)));
        when(testRepository.findByIdForUpdate(testId))
                .thenReturn(Optional.of(new SystemIntegrationTestEntity(applicantId, configHash,
                        Instant.now().minusSeconds(1200), Instant.now().minusSeconds(600))))
                .thenReturn(Optional.of(new SystemIntegrationTestEntity(applicantId, "different-configuration-hash",
                        Instant.now(), Instant.now().plusSeconds(600))));

        ApiException exception = assertThrows(ApiException.class, () -> service.submit(applicantId,
                new SubmitSystemIntegrationApplicationRequest(testId, config, true, "연동 신청")));
        assertEquals(ErrorCode.INVALID_REQUEST, exception.errorCode());
        ApiException changedException = assertThrows(ApiException.class, () -> service.submit(applicantId,
                new SubmitSystemIntegrationApplicationRequest(testId, config, true, "연동 신청")));
        assertEquals(ErrorCode.INVALID_REQUEST, changedException.errorCode());
        verify(applicationRepository, never()).saveAndFlush(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void submissionRejectsBaseUrlAlreadyRegisteredOrPending() throws Exception {
        UUID applicantId = UUID.randomUUID();
        UUID testId = UUID.randomUUID();
        SystemIntegrationConfigRequest config = new SystemIntegrationConfigRequest(
                null, "New Portal", null, "https://Public.example.com:443",
                "https://public.example.com/embed/", "/api/portal/menus");
        when(userRepository.findByIdForUpdate(applicantId)).thenReturn(Optional.of(
                new UserEntity("applicant", "Applicant", null, PortalRole.USER, UserStatus.ACTIVE)));
        when(systemService.baseUrlExists("https://public.example.com:443")).thenReturn(true);

        ApiException exception = assertThrows(ApiException.class, () -> service.submit(applicantId,
                new SubmitSystemIntegrationApplicationRequest(testId, config, true, null)));

        assertEquals(ErrorCode.SYSTEM_URL_ALREADY_EXISTS, exception.errorCode());
        verify(applicationRepository, never()).saveAndFlush(org.mockito.ArgumentMatchers.any());
    }

    @Test
        void submitPersistsSelectedSsoRequiredFlag() throws Exception {
        UUID applicantId = UUID.randomUUID();
        UUID testId = UUID.randomUUID();
        SystemIntegrationConfigRequest config = new SystemIntegrationConfigRequest(
                "NEW_PORTAL", "New Portal", null, "https://public.example.com/",
                "https://public.example.com/embed/", "/api/portal/menus");
        when(userRepository.findByIdForUpdate(applicantId)).thenReturn(Optional.of(
                new UserEntity("applicant", "Applicant", null, PortalRole.USER, UserStatus.ACTIVE)));
        String configHash = java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                .digest(objectMapper.writeValueAsBytes(config)));
        when(testRepository.findByIdForUpdate(testId)).thenReturn(Optional.of(new SystemIntegrationTestEntity(
                applicantId, configHash, Instant.now(), Instant.now().plusSeconds(600))));
        when(applicationRepository.saveAndFlush(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(userRepository.findById(applicantId)).thenReturn(Optional.of(
                new UserEntity("applicant", "Applicant", null, PortalRole.USER, UserStatus.ACTIVE)));

        var ssoResult = service.submit(applicantId,
                new SubmitSystemIntegrationApplicationRequest(testId, config, false, "비SSO 신청"));
        assertEquals(false, ssoResult.ssoRequired());
        assertTrue(ssoResult.systemId().matches("^SYS_[A-Z0-9]{8}$"));

        when(testRepository.findByIdForUpdate(testId)).thenReturn(Optional.of(new SystemIntegrationTestEntity(
                applicantId, configHash, Instant.now(), Instant.now().plusSeconds(600))));
        var ssoDefaultResult = service.submit(applicantId,
                new SubmitSystemIntegrationApplicationRequest(testId, config, true, "SSO 신청"));
        assertEquals(true, ssoDefaultResult.ssoRequired());
    }

    @Test
    void approveAppliesApplicantSelectedSsoRequiredToNewSystem() throws Exception {
        UUID applicantId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        UUID applicationId = UUID.randomUUID();
        UUID testId = UUID.randomUUID();
        SystemIntegrationApplicationEntity application = new SystemIntegrationApplicationEntity(
                applicantId, "NEW_PORTAL", "New Portal", null, "https://public.example.com",
                "https://public.example.com/embed", "/api/portal/menus", testId, false, "비SSO 신청");
        when(applicationRepository.findByIdForUpdate(applicationId)).thenReturn(Optional.of(application));
        when(systemService.systemExists("NEW_PORTAL")).thenReturn(false);
        when(userRepository.findByIdForUpdate(adminId)).thenReturn(Optional.of(
                new UserEntity("admin", "Admin", null, PortalRole.ADMIN, UserStatus.ACTIVE)));
        when(userRepository.findById(applicantId)).thenReturn(Optional.of(
                new UserEntity("applicant", "Applicant", null, PortalRole.USER, UserStatus.ACTIVE)));
        // Non-SSO applications skip the MENU_API/MENU_RESPONSE recheck steps entirely,
        // so no httpClient stubbing is needed here.
        when(testRepository.saveAndFlush(org.mockito.ArgumentMatchers.any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(applicationRepository.saveAndFlush(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.approve(adminId, applicationId);

        org.mockito.ArgumentCaptor<com.company.portal.system.dto.CreateSystemRequest> captor =
                org.mockito.ArgumentCaptor.forClass(com.company.portal.system.dto.CreateSystemRequest.class);
        verify(systemService).createSystem(captor.capture());
        assertEquals(false, captor.getValue().ssoRequired());
        assertEquals(null, captor.getValue().menuApiPath());
        verify(httpClient, never()).get(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void cancelMarksOwnPendingApplicationAsCancelled() {
        UUID applicantId = UUID.randomUUID();
        UUID applicationId = UUID.randomUUID();
        SystemIntegrationApplicationEntity application = new SystemIntegrationApplicationEntity(
                applicantId, "NEW_PORTAL", "New Portal", null, "https://public.example.com",
                "https://public.example.com/embed", "/api/portal/menus", UUID.randomUUID(), true, "연동 신청");
        when(applicationRepository.findByIdForUpdate(applicationId)).thenReturn(Optional.of(application));
        when(applicationRepository.saveAndFlush(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(userRepository.findById(applicantId)).thenReturn(Optional.of(
                new UserEntity("applicant", "Applicant", null, PortalRole.USER, UserStatus.ACTIVE)));

        var result = service.cancel(applicantId, applicationId);

        assertEquals("CANCELLED", result.status());
    }

    @Test
    void cancelRejectsOtherUsersApplication() {
        UUID applicantId = UUID.randomUUID();
        UUID otherUserId = UUID.randomUUID();
        UUID applicationId = UUID.randomUUID();
        SystemIntegrationApplicationEntity application = new SystemIntegrationApplicationEntity(
                applicantId, "NEW_PORTAL", "New Portal", null, "https://public.example.com",
                "https://public.example.com/embed", "/api/portal/menus", UUID.randomUUID(), true, "연동 신청");
        when(applicationRepository.findByIdForUpdate(applicationId)).thenReturn(Optional.of(application));

        ApiException exception = assertThrows(ApiException.class,
                () -> service.cancel(otherUserId, applicationId));

        assertEquals(ErrorCode.SYSTEM_INTEGRATION_APPLICATION_NOT_FOUND, exception.errorCode());
        verify(applicationRepository, never()).saveAndFlush(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void cancelRejectsAlreadyDecidedApplication() {
        UUID applicantId = UUID.randomUUID();
        UUID applicationId = UUID.randomUUID();
        SystemIntegrationApplicationEntity application = new SystemIntegrationApplicationEntity(
                applicantId, "NEW_PORTAL", "New Portal", null, "https://public.example.com",
                "https://public.example.com/embed", "/api/portal/menus", UUID.randomUUID(), true, "연동 신청");
        application.approve(UUID.randomUUID(), Instant.now());
        when(applicationRepository.findByIdForUpdate(applicationId)).thenReturn(Optional.of(application));

        ApiException exception = assertThrows(ApiException.class,
                () -> service.cancel(applicantId, applicationId));

        assertEquals(ErrorCode.SYSTEM_INTEGRATION_APPLICATION_NOT_PENDING, exception.errorCode());
        verify(applicationRepository, never()).saveAndFlush(org.mockito.ArgumentMatchers.any());
    }
}
