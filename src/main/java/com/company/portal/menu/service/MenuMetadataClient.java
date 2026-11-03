package com.company.portal.menu.service;

import com.company.portal.menu.dto.MenuMetadataSnapshot;
import com.company.portal.system.domain.SystemEntity;

public interface MenuMetadataClient {

    MenuMetadataSnapshot fetchSnapshot(SystemEntity system);
}
