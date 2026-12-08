package com.company.portal.user.service;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.user.domain.UserShortcutEntity;
import com.company.portal.user.dto.ShortcutItem;
import com.company.portal.user.dto.ShortcutLayout;
import com.company.portal.user.dto.ShortcutType;
import com.company.portal.user.dto.ShortcutsView;
import com.company.portal.user.repository.UserShortcutRepository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class MyShortcutService {

    // 프론트엔드 포탈 서비스 메뉴(PortalMenu.tsx)의 경로와 같아야 한다.
    static final Set<String> PORTAL_PATHS = Set.of(
            "/notices", "/profile", "/systems/apply", "/requests/new", "/requests/me");

    private static final TypeReference<List<ShortcutItem>> ITEM_LIST = new TypeReference<>() {
    };

    private final UserShortcutRepository userShortcutRepository;
    private final ObjectMapper objectMapper;

    public MyShortcutService(UserShortcutRepository userShortcutRepository, ObjectMapper objectMapper) {
        this.userShortcutRepository = userShortcutRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public ShortcutsView getShortcuts(UUID userId) {
        return userShortcutRepository.findById(userId)
                .map(saved -> new ShortcutsView(read(saved.getShortcuts()), saved.getLayout()))
                .orElseGet(() -> new ShortcutsView(null, ShortcutLayout.VERTICAL));
    }

    @Transactional
    public ShortcutsView saveShortcuts(UUID userId, List<ShortcutItem> requested, ShortcutLayout requestedLayout) {
        List<ShortcutItem> shortcuts = requested.stream().map(this::normalize).toList();
        Instant now = Instant.now();
        String serialized = write(shortcuts);
        UserShortcutEntity saved = userShortcutRepository.findById(userId).orElse(null);
        ShortcutLayout layout = requestedLayout != null ? requestedLayout
                : saved != null ? saved.getLayout() : ShortcutLayout.VERTICAL;
        if (saved == null) {
            saved = new UserShortcutEntity(userId, serialized, layout, now);
        }
        saved.update(serialized, layout, now);
        userShortcutRepository.save(saved);
        return new ShortcutsView(shortcuts, layout);
    }

    private ShortcutItem normalize(ShortcutItem item) {
        String label = item.label().strip();
        if (label.isEmpty()) {
            throw new ApiException(ErrorCode.INVALID_REQUEST);
        }
        if (item.type() == ShortcutType.PORTAL) {
            if (!PORTAL_PATHS.contains(item.target())) {
                throw new ApiException(ErrorCode.INVALID_REQUEST);
            }
            return new ShortcutItem(ShortcutType.PORTAL, label, item.target());
        }
        return new ShortcutItem(ShortcutType.EXTERNAL, label, normalizeUrl(item.target()));
    }

    // 스킴이 없으면 https를 붙이고, http/https 외의 스킴(javascript: 등)과 계정정보가 든 주소는 거절한다.
    static String normalizeUrl(String raw) {
        String value = raw.strip();
        if (!value.toLowerCase(Locale.ROOT).matches("^[a-z][a-z0-9+.-]*://.*")) {
            if (value.matches("^[A-Za-z][A-Za-z0-9+.-]*:(?!\\d+(/|$)).*")) {
                throw new ApiException(ErrorCode.INVALID_REQUEST);
            }
            value = "https://" + value;
        }
        try {
            URI uri = new URI(value);
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            if ((!scheme.equals("http") && !scheme.equals("https"))
                    || uri.getHost() == null || uri.getUserInfo() != null) {
                throw new ApiException(ErrorCode.INVALID_REQUEST);
            }
            return uri.toString();
        } catch (URISyntaxException e) {
            throw new ApiException(ErrorCode.INVALID_REQUEST);
        }
    }

    private String write(List<ShortcutItem> shortcuts) {
        try {
            return objectMapper.writeValueAsString(shortcuts);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("바로가기를 직렬화하지 못했습니다.", e);
        }
    }

    private List<ShortcutItem> read(String stored) {
        try {
            return objectMapper.readValue(stored, ITEM_LIST);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("저장된 바로가기를 읽지 못했습니다.", e);
        }
    }
}
