package com.company.portal.sso.service;

import java.net.URI;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.menu.domain.PortalMenuEntity;
import com.company.portal.menu.domain.SystemMenuEntity;
import com.company.portal.sso.dto.MenuAccessRequest;
import com.company.portal.sso.dto.MenuAccessView;
import com.company.portal.system.domain.SystemEntity;

@Service
public class SsoTicketService {

    private final SystemMenuAccessValidator accessValidator;

    public SsoTicketService(SystemMenuAccessValidator accessValidator) {
        this.accessValidator = accessValidator;
    }

    /**
     * Backend-side re-verification of menu access for systems that do not use SSO.
     * Returns the fully resolved, Backend-computed target URL for the menu; Frontend
     * must never be trusted to supply or reuse a URL on its own for this access path.
     */
    @Transactional
    public MenuAccessView verifyMenuAccess(UUID userId, MenuAccessRequest request) {
        SystemMenuAccessValidator.MenuAccessContext context = accessValidator.validate(
                userId, request.systemId(), request.menuCode());
        SystemEntity system = context.system();
        if (system.isSsoRequired()) {
            throw new ApiException(ErrorCode.SSO_REQUIRED_FOR_SYSTEM);
        }
        SystemMenuEntity systemMenu = context.systemMenu();
        PortalMenuEntity portalMenu = context.portalMenu();
        String relativeMenuUrl = portalMenu.getDisplayUrl() == null
                ? systemMenu.getMenuUrl()
                : portalMenu.getDisplayUrl();
        String targetUrl = URI.create(system.getEmbeddedBaseUrl()).resolve(relativeMenuUrl).toString();
        return new MenuAccessView(system.getSystemId(), systemMenu.getMenuCode(), targetUrl);
    }
}
