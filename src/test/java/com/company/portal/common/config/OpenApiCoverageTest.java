package com.company.portal.common.config;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;

import com.company.portal.auth.controller.AuthController;
import com.company.portal.auth.controller.CsrfController;
import com.company.portal.menu.controller.MenuController;
import com.company.portal.menu.controller.MenuSyncController;
import com.company.portal.menu.controller.MyMenuController;
import com.company.portal.notice.controller.AdminNoticeController;
import com.company.portal.notice.controller.NoticeController;
import com.company.portal.notice.controller.NotificationController;
import com.company.portal.permission.controller.AdminMenuPermissionController;
import com.company.portal.permission.controller.MenuRequestController;
import com.company.portal.sso.controller.SsoTicketController;
import com.company.portal.system.controller.SystemController;
import com.company.portal.system.controller.SystemIntegrationCredentialController;
import com.company.portal.system.controller.UserSystemAccountController;
import com.company.portal.user.controller.UserController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.models.OpenAPI;

class OpenApiCoverageTest {

    private static final List<Class<?>> CONTROLLERS = List.of(
            AuthController.class,
            CsrfController.class,
            UserController.class,
            SystemController.class,
            SystemIntegrationCredentialController.class,
            UserSystemAccountController.class,
            MenuController.class,
            MenuSyncController.class,
            MyMenuController.class,
            MenuRequestController.class,
            AdminMenuPermissionController.class,
            SsoTicketController.class,
            NoticeController.class,
            AdminNoticeController.class,
            NotificationController.class);

    @Test
    void everyRestEndpointHasSwaggerSummaryAndDescription() {
        List<Method> endpoints = CONTROLLERS.stream()
                .flatMap(controller -> Arrays.stream(controller.getDeclaredMethods()))
                .filter(OpenApiCoverageTest::isRequestHandler)
                .toList();

        assertFalse(endpoints.isEmpty());
        endpoints.forEach(endpoint -> {
            Operation operation = endpoint.getAnnotation(Operation.class);
            assertNotNull(operation, () -> endpoint.toGenericString() + " has no @Operation");
            assertFalse(operation.summary().isBlank(), () -> endpoint.toGenericString() + " has no summary");
            assertFalse(operation.description().isBlank(), () -> endpoint.toGenericString() + " has no description");
        });
    }

    @Test
    void generatedOperationsIncludeCommonErrorStatusAndEnvelopeExample() {
        var operation = new io.swagger.v3.oas.models.Operation()
                .responses(new io.swagger.v3.oas.models.responses.ApiResponses());
        OpenAPI openApi = new OpenAPI().paths(new io.swagger.v3.oas.models.Paths()
                .addPathItem("/api/v1/notices", new io.swagger.v3.oas.models.PathItem().get(operation)));

        new OpenApiConfig().standardErrorResponses().customise(openApi);

        var responses = operation.getResponses();
        assertTrue(responses.containsKey("400"));
        assertTrue(responses.containsKey("401"));
        assertTrue(responses.containsKey("403"));
        assertTrue(responses.containsKey("404"));
        assertTrue(responses.containsKey("409"));
        assertTrue(responses.containsKey("500"));
        assertTrue(responses.containsKey("502"));
        assertNotNull(responses.get("400").getContent().get("application/json").getExample());
    }

    private static boolean isRequestHandler(Method method) {
        return method.isAnnotationPresent(GetMapping.class)
                || method.isAnnotationPresent(PostMapping.class)
                || method.isAnnotationPresent(PutMapping.class)
                || method.isAnnotationPresent(PatchMapping.class)
                || method.isAnnotationPresent(DeleteMapping.class);
    }
}
