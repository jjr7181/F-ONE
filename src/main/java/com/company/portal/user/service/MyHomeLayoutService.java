package com.company.portal.user.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.user.domain.UserHomeLayoutEntity;
import com.company.portal.user.dto.HomeLayoutView;
import com.company.portal.user.dto.HomeWidgetPosition;
import com.company.portal.user.repository.UserHomeLayoutRepository;

@Service
public class MyHomeLayoutService {

    static final int MAX_ROWS = 6;
    static final int MAX_COLS = 6;

    // 위젯별 기본 {세로 칸, 가로 칸}. 프론트엔드 homeLayout.ts의 크기 정의와 같아야 한다.
    static final Map<String, int[]> WIDGET_SIZES = Map.of(
            "systems", new int[] {1, 2},
            "applications", new int[] {1, 2},
            "shortcuts", new int[] {1, 1},
            "notices", new int[] {1, 6},
            "memo", new int[] {2, 4},
            "calendar", new int[] {2, 2},
            "clock", new int[] {1, 1},
            "systemStatus", new int[] {1, 2},
            "timer", new int[] {1, 1},
            "recentSystems", new int[] {1, 2});

    private final UserHomeLayoutRepository userHomeLayoutRepository;

    public MyHomeLayoutService(UserHomeLayoutRepository userHomeLayoutRepository) {
        this.userHomeLayoutRepository = userHomeLayoutRepository;
    }

    @Transactional(readOnly = true)
    public HomeLayoutView getLayout(UUID userId) {
        return userHomeLayoutRepository.findById(userId)
                .map(layout -> new HomeLayoutView(parse(layout.getWidgetPositions())))
                .orElseGet(() -> new HomeLayoutView(null));
    }

    @Transactional
    public HomeLayoutView saveLayout(UUID userId, List<HomeWidgetPosition> requested) {
        List<HomeWidgetPosition> positions = requested.stream().map(this::withSize).toList();
        validate(positions);
        Instant now = Instant.now();
        String serialized = serialize(positions);
        UserHomeLayoutEntity layout = userHomeLayoutRepository.findById(userId)
                .orElseGet(() -> new UserHomeLayoutEntity(userId, serialized, now));
        layout.update(serialized, now);
        userHomeLayoutRepository.save(layout);
        return new HomeLayoutView(positions);
    }

    private HomeWidgetPosition withSize(HomeWidgetPosition position) {
        int[] size = WIDGET_SIZES.get(position.widgetId());
        if (size == null) {
            throw new ApiException(ErrorCode.INVALID_REQUEST);
        }
        return new HomeWidgetPosition(position.widgetId(), position.row(), position.col(),
                position.rows() != null ? position.rows() : size[0],
                position.cols() != null ? position.cols() : size[1]);
    }

    private void validate(List<HomeWidgetPosition> positions) {
        Set<String> seen = new HashSet<>();
        boolean[][] occupied = new boolean[MAX_ROWS][MAX_COLS];
        for (HomeWidgetPosition position : positions) {
            if (!seen.add(position.widgetId())
                    || position.rows() < 1 || position.cols() < 1
                    || position.row() + position.rows() > MAX_ROWS
                    || position.col() + position.cols() > MAX_COLS) {
                throw new ApiException(ErrorCode.INVALID_REQUEST);
            }
            for (int r = position.row(); r < position.row() + position.rows(); r++) {
                for (int c = position.col(); c < position.col() + position.cols(); c++) {
                    if (occupied[r][c]) {
                        throw new ApiException(ErrorCode.INVALID_REQUEST);
                    }
                    occupied[r][c] = true;
                }
            }
        }
    }

    private String serialize(List<HomeWidgetPosition> positions) {
        List<String> parts = new ArrayList<>();
        for (HomeWidgetPosition position : positions) {
            parts.add(position.widgetId() + ":" + position.row() + ":" + position.col()
                    + ":" + position.rows() + ":" + position.cols());
        }
        return String.join(";", parts);
    }

    // 크기가 없는 이전 형식("id:row:col")은 위젯 기본 크기로 읽는다.
    private List<HomeWidgetPosition> parse(String stored) {
        List<HomeWidgetPosition> positions = new ArrayList<>();
        if (stored == null || stored.isBlank()) {
            return positions;
        }
        for (String part : stored.split(";")) {
            String[] fields = part.split(":");
            int[] size = WIDGET_SIZES.getOrDefault(fields[0], new int[] {1, 1});
            positions.add(new HomeWidgetPosition(
                    fields[0], Integer.parseInt(fields[1]), Integer.parseInt(fields[2]),
                    fields.length > 4 ? Integer.parseInt(fields[3]) : size[0],
                    fields.length > 4 ? Integer.parseInt(fields[4]) : size[1]));
        }
        return positions;
    }
}
