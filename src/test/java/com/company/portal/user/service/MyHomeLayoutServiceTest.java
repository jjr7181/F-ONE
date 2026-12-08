package com.company.portal.user.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.company.portal.common.exception.ApiException;
import com.company.portal.user.domain.UserHomeLayoutEntity;
import com.company.portal.user.dto.HomeWidgetPosition;
import com.company.portal.user.repository.UserHomeLayoutRepository;

@ExtendWith(MockitoExtension.class)
class MyHomeLayoutServiceTest {

    @Mock
    private UserHomeLayoutRepository repository;

    @InjectMocks
    private MyHomeLayoutService service;

    private static HomeWidgetPosition p(String id, int row, int col) {
        return new HomeWidgetPosition(id, row, col, null, null);
    }

    private static HomeWidgetPosition p(String id, int row, int col, int rows, int cols) {
        return new HomeWidgetPosition(id, row, col, rows, cols);
    }

    @Test
    void returnsNullWhenNothingSaved() {
        UUID userId = UUID.randomUUID();
        when(repository.findById(userId)).thenReturn(Optional.empty());

        assertNull(service.getLayout(userId).positions());
    }

    @Test
    void savedEmptyLayoutMeansAllWidgetsHidden() {
        UUID userId = UUID.randomUUID();
        when(repository.findById(userId)).thenReturn(Optional.of(
                new UserHomeLayoutEntity(userId, "", java.time.Instant.EPOCH)));

        assertEquals(List.of(), service.getLayout(userId).positions());
        assertEquals(List.of(), service.saveLayout(userId, List.of()).positions());
    }

    @Test
    void parsesStoredPositions() {
        UUID userId = UUID.randomUUID();
        when(repository.findById(userId)).thenReturn(Optional.of(
                new UserHomeLayoutEntity(userId, "memo:0:3;notices:0:0", java.time.Instant.EPOCH)));

        assertEquals(List.of(p("memo", 0, 3, 2, 4), p("notices", 0, 0, 1, 6)),
                service.getLayout(userId).positions());
    }

    @Test
    void savesPositionsWithGapsAllowed() {
        UUID userId = UUID.randomUUID();
        List<HomeWidgetPosition> positions = List.of(p("memo", 3, 2), p("notices", 5, 0));
        when(repository.findById(userId)).thenReturn(Optional.empty());

        assertEquals(List.of(p("memo", 3, 2, 2, 4), p("notices", 5, 0, 1, 6)),
                service.saveLayout(userId, positions).positions());
        verify(repository).save(any(UserHomeLayoutEntity.class));
    }

    @Test
    void rejectsUnknownDuplicateOverflowingOrOverlappingWidgets() {
        UUID userId = UUID.randomUUID();

        assertThrows(ApiException.class, () -> service.saveLayout(userId, List.of(p("hack", 0, 0))));
        assertThrows(ApiException.class,
                () -> service.saveLayout(userId, List.of(p("memo", 0, 0), p("memo", 2, 0))));
        // 메모(가로 4칸)는 열 4에서 시작하면 6칸을 넘는다.
        assertThrows(ApiException.class, () -> service.saveLayout(userId, List.of(p("memo", 0, 4))));
        // 메모(세로 2칸)는 행 5에서 시작하면 6칸을 넘는다.
        assertThrows(ApiException.class, () -> service.saveLayout(userId, List.of(p("memo", 5, 0))));
        assertThrows(ApiException.class,
                () -> service.saveLayout(userId, List.of(p("memo", 0, 0), p("calendar", 1, 3))));
        verify(repository, never()).save(any());
    }

    @Test
    void savesResizedWidgetsAndRejectsInvalidSizes() {
        UUID userId = UUID.randomUUID();
        when(repository.findById(userId)).thenReturn(Optional.empty());

        List<HomeWidgetPosition> resized = List.of(p("memo", 0, 0, 6, 1), p("notices", 0, 1, 1, 5));
        assertEquals(resized, service.saveLayout(userId, resized).positions());

        assertThrows(ApiException.class, () -> service.saveLayout(userId, List.of(p("memo", 0, 0, 0, 1))));
        assertThrows(ApiException.class, () -> service.saveLayout(userId, List.of(p("memo", 0, 4, 1, 3))));
        assertThrows(ApiException.class,
                () -> service.saveLayout(userId, List.of(p("memo", 0, 0, 2, 2), p("notices", 1, 1, 1, 1))));
    }
}
