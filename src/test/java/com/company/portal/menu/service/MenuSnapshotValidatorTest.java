package com.company.portal.menu.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.menu.dto.MenuMetadataItem;
import com.company.portal.menu.dto.MenuMetadataSnapshot;

class MenuSnapshotValidatorTest {

    private final MenuSnapshotValidator validator = new MenuSnapshotValidator();

    @Test
    void acceptsValidSnapshotWithParentAndRelativeMenuUrls() {
        MenuMetadataSnapshot snapshot = new MenuMetadataSnapshot(
                "DISASTER",
                1,
                List.of(
                        new MenuMetadataItem("TRAINING", null, "훈련", "/embed/training", 1, "Y"),
                        new MenuMetadataItem(
                                "TRAINING_LIST",
                                "TRAINING",
                                "훈련 현황",
                                "/embed/training/list",
                                1,
                                "Y")));

        assertDoesNotThrow(() -> validator.validate("DISASTER", snapshot));
    }

    @Test
    void rejectsDuplicateMenuCodesAndMissingParents() {
        MenuMetadataSnapshot duplicate = new MenuMetadataSnapshot(
                "DISASTER",
                1,
                List.of(
                        new MenuMetadataItem("LIST", null, "목록", "/list", 1, "Y"),
                        new MenuMetadataItem("LIST", null, "중복", "/other", 2, "Y")));

        ApiException duplicateException = assertThrows(
                ApiException.class,
                () -> validator.validate("DISASTER", duplicate));
        assertEquals(ErrorCode.INVALID_MENU_SNAPSHOT, duplicateException.errorCode());

        MenuMetadataSnapshot missingParent = new MenuMetadataSnapshot(
                "DISASTER",
                1,
                List.of(new MenuMetadataItem(
                        "CHILD",
                        "MISSING",
                        "하위 메뉴",
                        "/child",
                        1,
                        "Y")));
        assertThrows(ApiException.class, () -> validator.validate("DISASTER", missingParent));
    }

    @Test
    void rejectsCyclesAndExternalUrls() {
        MenuMetadataSnapshot cycle = new MenuMetadataSnapshot(
                "DISASTER",
                1,
                List.of(
                        new MenuMetadataItem("A", "B", "A", "/a", 1, "Y"),
                        new MenuMetadataItem("B", "A", "B", "/b", 2, "Y")));
        assertThrows(ApiException.class, () -> validator.validate("DISASTER", cycle));

        MenuMetadataSnapshot externalUrl = new MenuMetadataSnapshot(
                "DISASTER",
                1,
                List.of(new MenuMetadataItem(
                        "EXTERNAL",
                        null,
                        "외부",
                        "https://attacker.example",
                        1,
                        "Y")));
        assertThrows(ApiException.class, () -> validator.validate("DISASTER", externalUrl));
    }
}
