package com.company.portal.user.service;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.company.portal.user.domain.UserMemoEntity;
import com.company.portal.user.dto.MyMemoView;
import com.company.portal.user.repository.UserMemoRepository;

@Service
public class MyMemoService {

    private final UserMemoRepository userMemoRepository;

    public MyMemoService(UserMemoRepository userMemoRepository) {
        this.userMemoRepository = userMemoRepository;
    }

    @Transactional(readOnly = true)
    public MyMemoView getMemo(UUID userId) {
        return userMemoRepository.findById(userId)
                .map(memo -> new MyMemoView(memo.getContent(), memo.getUpdatedAt()))
                .orElseGet(() -> new MyMemoView("", null));
    }

    @Transactional
    public MyMemoView saveMemo(UUID userId, String content) {
        Instant now = Instant.now();
        UserMemoEntity memo = userMemoRepository.findById(userId)
                .orElseGet(() -> new UserMemoEntity(userId, content, now));
        memo.update(content, now);
        userMemoRepository.save(memo);
        return new MyMemoView(memo.getContent(), memo.getUpdatedAt());
    }
}
