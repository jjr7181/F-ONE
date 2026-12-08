package com.company.portal.menu.service;

import com.company.portal.menu.dto.MenuMetadataSnapshot;
import com.company.portal.system.domain.SystemEntity;

public interface MenuMetadataClient {

    /** Canonical, fixed path used for menu-metadata snapshot sync for every registered system. */
    String MENU_METADATA_PATH = "/api/portal/menus";

    MenuMetadataSnapshot fetchSnapshot(SystemEntity system);
}
