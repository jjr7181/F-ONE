package com.company.portal.system.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.system.dto.CreateSystemRequest;
import com.company.portal.system.repository.SystemRepository;

@ExtendWith(MockitoExtension.class)
class SystemServiceTest {

    @Mock
    private SystemRepository systemRepository;

    @InjectMocks
    private SystemService systemService;

    @Test
    void rejectsNonHttpSystemUrlsBeforePersistence() {
        CreateSystemRequest request = new CreateSystemRequest(
                "DISASTER",
                "장애모의훈련 포탈",
                null,
                "javascript:alert(1)",
                "https://disaster.example.com/embed",
                "https://disaster.example.com/api/portal/auth",
                true);

        ApiException exception = assertThrows(
                ApiException.class,
                () -> systemService.createSystem(request));

        assertEquals(ErrorCode.INVALID_SYSTEM_URL, exception.errorCode());
        verify(systemRepository, never()).saveAndFlush(org.mockito.ArgumentMatchers.any());
    }
}
