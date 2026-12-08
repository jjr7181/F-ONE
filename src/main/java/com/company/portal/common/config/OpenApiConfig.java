package com.company.portal.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.BooleanSchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springdoc.core.customizers.OpenApiCustomizer;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI portalOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("F-ONE API")
                        .version("v1")
                        .description("F-ONE 금융운영 업무 통합 포탈 Backend API 명세"))
                .components(new Components()
                        .addSecuritySchemes("sessionCookie", new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.COOKIE)
                                .name("JSESSIONID"))
                        .addSecuritySchemes("csrfToken", new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name("X-XSRF-TOKEN")));
    }

    @Bean
    OpenApiCustomizer standardErrorResponses() {
        Map<String, ErrorResponse> responses = Map.of(
                "400", new ErrorResponse("VALIDATION_FAILED", "요청값 검증에 실패했습니다."),
                "401", new ErrorResponse("AUTHENTICATION_FAILED", "인증이 필요하거나 인증 정보가 올바르지 않습니다."),
                "403", new ErrorResponse("ACCESS_DENIED", "요청을 수행할 권한이 없습니다."),
                "404", new ErrorResponse("RESOURCE_NOT_FOUND", "요청한 리소스를 찾을 수 없습니다."),
                "409", new ErrorResponse("RESOURCE_CONFLICT", "현재 상태와 충돌하는 요청입니다."),
                "500", new ErrorResponse("INTERNAL_ERROR", "서버 내부 오류가 발생했습니다."),
                "502", new ErrorResponse("UPSTREAM_ERROR", "하위 시스템 연동에 실패했습니다."));

        return openApi -> openApi.getPaths().values().stream()
                .flatMap(pathItem -> pathItem.readOperations().stream())
                .forEach(operation -> responses.forEach((status, error) -> {
                    if (operation.getResponses().get(status) == null) {
                        operation.getResponses().addApiResponse(
                                status,
                                new ApiResponse()
                                       .description(error.description())
                                       .content(new Content().addMediaType(
                                               "application/json",
                                               new MediaType()
                                                       .schema(errorSchema())
                                                       .example(errorExample(error)))));
                    }
                }));
    }

    private Schema<Object> errorSchema() {
        BooleanSchema successSchema = new BooleanSchema();
        successSchema.setExample(false);
        StringSchema codeSchema = new StringSchema();
        codeSchema.setExample("VALIDATION_FAILED");
        StringSchema messageSchema = new StringSchema();
        messageSchema.setExample("요청값 검증에 실패했습니다.");
        Schema<Object> dataSchema = new Schema<>();
        dataSchema.setType("object");
        dataSchema.setNullable(true);

        ObjectSchema errorSchema = new ObjectSchema();
        errorSchema.addProperty("success", successSchema);
        errorSchema.addProperty("code", codeSchema);
        errorSchema.addProperty("message", messageSchema);
        errorSchema.addProperty("data", dataSchema);
        return errorSchema;
    }

    private Map<String, Object> errorExample(ErrorResponse error) {
        Map<String, Object> example = new LinkedHashMap<>();
        example.put("success", false);
        example.put("code", error.code());
        example.put("message", error.description());
        example.put("data", null);
        return example;
    }

    private record ErrorResponse(String code, String description) {
    }
}
