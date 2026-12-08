package com.company.portal.user.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.company.portal.user.domain.UserMemoEntity;
import com.company.portal.user.repository.UserMemoRepository;

@ExtendWith(MockitoExtension.class)
class MyMemoServiceTest {

    @Mock
    private UserMemoRepository userMemoRepository;

    @InjectMocks
    private MyMemoService service;

    @Test
    void returnsEmptyMemoWhenUserHasNone() {
        UUID userId = UUID.randomUUID();
        when(userMemoRepository.findById(userId)).thenReturn(Optional.empty());

        var memo = service.getMemo(userId);

        assertEquals("", memo.content());
        assertNull(memo.updatedAt());
    }

    @Test
    void updatesExistingMemoInsteadOfCreatingAnother() {
        UUID userId = UUID.randomUUID();
        UserMemoEntity existing = new UserMemoEntity(userId, "old", Instant.EPOCH);
        when(userMemoRepository.findById(userId)).thenReturn(Optional.of(existing));

        var memo = service.saveMemo(userId, "new");

        assertEquals("new", memo.content());
        verify(userMemoRepository).save(existing);
    }

    @Test
    void createsMemoOnFirstSave() {
        UUID userId = UUID.randomUUID();
        when(userMemoRepository.findById(userId)).thenReturn(Optional.empty());

        var memo = service.saveMemo(userId, "first");

        assertEquals("first", memo.content());
        verify(userMemoRepository).save(any(UserMemoEntity.class));
    }
}
