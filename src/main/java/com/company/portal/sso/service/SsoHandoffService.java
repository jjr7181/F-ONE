package com.company.portal.sso.service;

import java.net.URI;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.sso.dto.SsoHandoffRequest;
import com.company.portal.sso.dto.SsoHandoffView;
import com.company.portal.system.domain.SystemEntity;
import com.company.portal.user.domain.UserEntity;

@Service
public class SsoHandoffService {

    private static final String CONSUME_PATH = "/sso/consume";

    private final SystemMenuAccessValidator accessValidator;
    private final ExternalLoginHandoffClient externalLoginClient;

    public SsoHandoffService(
            SystemMenuAccessValidator accessValidator,
            ExternalLoginHandoffClient externalLoginClient) {
        this.accessValidator = accessValidator;
        this.externalLoginClient = externalLoginClient;
    }

    @Transactional
    public SsoHandoffView create(UUID userId, SsoHandoffRequest request) {
        var context = accessValidator.validate(userId, request.systemId(), request.menuCode());
        SystemEntity system = context.system();
        if (!system.isSsoRequired()) {
            throw new ApiException(ErrorCode.SSO_NOT_REQUIRED_FOR_SYSTEM);
        }
        UserEntity account = context.user();
        try {
            String code = externalLoginClient.request(
                    system.getBaseUrl(), account.getLoginId(), request.menuCode());
            URI iframeUri = URI.create(system.getEmbeddedBaseUrl()).resolve(CONSUME_PATH);
            return new SsoHandoffView(iframeUri + "#code=" + code);
        } catch (ApiException exception) {
            throw exception;
        } catch (IllegalArgumentException exception) {
            throw new ApiException(ErrorCode.SSO_HANDOFF_FAILED);
        }
    }

}
