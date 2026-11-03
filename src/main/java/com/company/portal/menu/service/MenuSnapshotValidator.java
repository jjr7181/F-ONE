package com.company.portal.menu.service;

import java.net.URI;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.menu.dto.MenuMetadataItem;
import com.company.portal.menu.dto.MenuMetadataSnapshot;

@Component
public class MenuSnapshotValidator {

    private static final int MAX_MENU_COUNT = 10_000;

    public void validate(String expectedSystemId, MenuMetadataSnapshot snapshot) {
        if (snapshot == null
                || !expectedSystemId.equals(snapshot.systemId())
                || snapshot.version() < 1
                || snapshot.menus() == null
                || snapshot.menus().size() > MAX_MENU_COUNT) {
            throw invalidSnapshot();
        }

        Map<String, MenuMetadataItem> menusByCode = new HashMap<>();
        for (MenuMetadataItem item : snapshot.menus()) {
            validateItem(item);
            if (menusByCode.putIfAbsent(item.menuCode(), item) != null) {
                throw invalidSnapshot();
            }
        }

        for (MenuMetadataItem item : menusByCode.values()) {
            if (item.parentCode() != null && !menusByCode.containsKey(item.parentCode())) {
                throw invalidSnapshot();
            }
        }
        validateParentTree(menusByCode);
    }

    private void validateItem(MenuMetadataItem item) {
        if (item == null
                || item.menuCode() == null
                || !item.menuCode().matches("^[A-Za-z0-9._-]{1,100}$")
                || (item.parentCode() != null
                        && !item.parentCode().matches("^[A-Za-z0-9._-]{1,100}$"))
                || item.menuName() == null
                || item.menuName().isBlank()
                || item.menuName().length() > 200
                || item.menuUrl() == null
                || item.menuUrl().length() > 2048
                || item.sortOrder() < 0
                || (!"Y".equals(item.useYn()) && !"N".equals(item.useYn()))) {
            throw invalidSnapshot();
        }

        URI uri;
        try {
            uri = URI.create(item.menuUrl());
        } catch (IllegalArgumentException exception) {
            throw invalidSnapshot();
        }
        String path = uri.getPath();
        if (uri.isAbsolute()
                || uri.getRawAuthority() != null
                || uri.getFragment() != null
                || path == null
                || !path.startsWith("/")
                || path.startsWith("//")) {
            throw invalidSnapshot();
        }
        for (String segment : path.split("/")) {
            if ("..".equals(segment)) {
                throw invalidSnapshot();
            }
        }
    }

    private void validateParentTree(Map<String, MenuMetadataItem> menusByCode) {
        Set<String> resolved = new HashSet<>();
        for (String startCode : menusByCode.keySet()) {
            if (resolved.contains(startCode)) {
                continue;
            }
            ArrayDeque<String> path = new ArrayDeque<>();
            Set<String> currentPath = new HashSet<>();
            String currentCode = startCode;
            while (currentCode != null && !resolved.contains(currentCode)) {
                if (!currentPath.add(currentCode)) {
                    throw invalidSnapshot();
                }
                path.push(currentCode);
                currentCode = menusByCode.get(currentCode).parentCode();
            }
            resolved.addAll(path);
        }
    }

    private ApiException invalidSnapshot() {
        return new ApiException(ErrorCode.INVALID_MENU_SNAPSHOT);
    }
}
