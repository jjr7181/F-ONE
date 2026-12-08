package com.company.portal.system.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentMatchers;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.system.dto.CreateSystemRequest;
import com.company.portal.system.domain.SystemEntity;
import com.company.portal.system.repository.SystemRepository;
import com.company.portal.user.service.AdminActionAuditService;

@ExtendWith(MockitoExtension.class)
class SystemServiceTest {

    @Mock
    private SystemRepository systemRepository;

    @Mock
    private AdminActionAuditService auditService;

    @InjectMocks
    private SystemService systemService;

        @Test
        void preservesEmbeddedPathDuringSystemCreation() {
        when(systemRepository.existsById("DISASTER")).thenReturn(false);
        when(systemRepository.saveAndFlush(ArgumentMatchers.any()))
            .thenAnswer(invocation -> invocation.getArgument(0));

        systemService.createSystem(new CreateSystemRequest("DISASTER", "Disaster", null,
            "https://disaster.example.com", "https://disaster.example.com/embed/", true, true, null));

        verify(systemRepository).saveAndFlush(ArgumentMatchers.argThat(system ->
            "https://disaster.example.com/embed/".equals(system.getEmbeddedBaseUrl())));
        }

    @Test
    void rejectsNonHttpSystemUrlsBeforePersistence() {
        CreateSystemRequest request = new CreateSystemRequest(
                "DISASTER",
                "장애모의훈련 포탈",
                null,
                "javascript:alert(1)",
                "https://disaster.example.com/embed",
                true,
                true,
                null);

        ApiException exception = assertThrows(
                ApiException.class,
                () -> systemService.createSystem(request));

        assertEquals(ErrorCode.INVALID_SYSTEM_URL, exception.errorCode());
        verify(systemRepository, never()).saveAndFlush(org.mockito.ArgumentMatchers.any());
    }

        @Test
        void rejectsContextPathQueryAndFragmentInSystemUrls() {
        for (String invalidUrl : new String[] {
            "https://disaster.example.com/portal",
            "https://disaster.example.com?tenant=one",
            "https://disaster.example.com/#section"
        }) {
            CreateSystemRequest request = new CreateSystemRequest(
                "DISASTER",
                "장애모의훈련 포탈",
                null,
                invalidUrl,
                "https://disaster.example.com",
                true,
                true,
                null);

            ApiException exception = assertThrows(
                ApiException.class,
                () -> systemService.createSystem(request));

            assertEquals(ErrorCode.INVALID_SYSTEM_URL, exception.errorCode());
        }
        verify(systemRepository, never()).saveAndFlush(ArgumentMatchers.any());
        }

        @Test
        void normalizesOriginOnlyUrlsWithTrailingSlash() {
        when(systemRepository.existsById("DISASTER")).thenReturn(false);
        when(systemRepository.saveAndFlush(ArgumentMatchers.any()))
            .thenAnswer(invocation -> invocation.getArgument(0));

        systemService.createSystem(new CreateSystemRequest(
            "DISASTER",
            "장애모의훈련 포탈",
            null,
            "https://disaster.example.com",
            "https://disaster.example.com/",
            true,
            true,
            null));

        verify(systemRepository).saveAndFlush(ArgumentMatchers.argThat(system ->
            "https://disaster.example.com/".equals(system.getBaseUrl())
                && "https://disaster.example.com/".equals(system.getEmbeddedBaseUrl())
                && system.getAuthApiUrl() == null));
        }
}
