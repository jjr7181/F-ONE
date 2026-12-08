package com.company.portal.system.service;

import java.net.URI;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.menu.dto.MenuMetadataItem;
import com.company.portal.menu.dto.MenuMetadataSnapshot;
import com.company.portal.menu.service.MenuSnapshotValidator;
import com.company.portal.sso.service.ExternalLoginHandoffClient;
import com.company.portal.system.domain.SystemIntegrationApplicationEntity;
import com.company.portal.system.domain.SystemIntegrationApplicationStatus;
import com.company.portal.system.domain.SystemIntegrationTestEntity;
import com.company.portal.system.dto.IntegrationTestStepView;
import com.company.portal.system.dto.SubmitSystemIntegrationApplicationRequest;
import com.company.portal.system.dto.SystemIntegrationApplicationView;
import com.company.portal.system.dto.SystemIntegrationConfigRequest;
import com.company.portal.system.dto.SystemIntegrationTestView;
import com.company.portal.system.repository.SystemIntegrationApplicationRepository;
import com.company.portal.system.repository.SystemIntegrationTestRepository;
import com.company.portal.user.domain.UserEntity;
import com.company.portal.user.domain.UserStatus;
import com.company.portal.user.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class SystemIntegrationApplicationService {

    private static final Duration TEST_TTL = Duration.ofMinutes(10);
    private static final String SYSTEM_ID_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int SYSTEM_ID_SUFFIX_LENGTH = 8;
    private static final SecureRandom SYSTEM_ID_RANDOM = new SecureRandom();

    private final SafeExternalHttpClient httpClient;
    private final MenuSnapshotValidator snapshotValidator;
    private final ObjectMapper objectMapper;
    private final SystemIntegrationTestRepository testRepository;
    private final SystemIntegrationApplicationRepository applicationRepository;
    private final SystemService systemService;
    private final UserRepository userRepository;
    private final ExternalIntegrationNetworkPolicy networkPolicy;
    private final ExternalLoginHandoffClient externalLoginClient;

    public SystemIntegrationApplicationService(
            SafeExternalHttpClient httpClient,
            MenuSnapshotValidator snapshotValidator,
            ObjectMapper objectMapper,
            SystemIntegrationTestRepository testRepository,
            SystemIntegrationApplicationRepository applicationRepository,
            SystemService systemService,
            UserRepository userRepository,
            ExternalIntegrationNetworkPolicy networkPolicy,
            ExternalLoginHandoffClient externalLoginClient) {
        this.httpClient = httpClient;
        this.snapshotValidator = snapshotValidator;
        this.objectMapper = objectMapper;
        this.testRepository = testRepository;
        this.applicationRepository = applicationRepository;
        this.systemService = systemService;
        this.userRepository = userRepository;
        this.networkPolicy = networkPolicy;
        this.externalLoginClient = externalLoginClient;
    }

    public SystemIntegrationTestView test(UUID applicantUserId, SystemIntegrationConfigRequest config, boolean ssoRequired) {
        return test(applicantUserId, config, ssoRequired, true);
    }

    private SystemIntegrationTestView test(
            UUID applicantUserId,
            SystemIntegrationConfigRequest config,
            boolean ssoRequired,
            boolean verifyExternalLogin) {
        UserEntity applicant = userRepository.findById(applicantUserId)
            .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));
        if (applicant.getStatus() != UserStatus.ACTIVE) throw new ApiException(ErrorCode.USER_INACTIVE);
        Instant started = Instant.now();
        List<IntegrationTestStepView> steps = new ArrayList<>();
        URI baseUri;
        try {
            baseUri = normalizeOrigin(config.baseUrl());
            httpClient.validatePublicAddress(normalizeEmbeddedUrl(config.embeddedBaseUrl()));
            if (ssoRequired) {
                validateMenuPath(config.menuApiPath());
            }
            steps.add(success("URL_FORMAT", "화면 확인 버튼으로 화면이 정상 표시되는지 직접 확인해 주세요.", started, null));
        } catch (Exception exception) {
            steps.add(failure("URL_FORMAT", "입력한 URL 또는 등록 설정을 확인해 주세요. (사유: " + reasonOf(exception) + ")", started, null));
            return new SystemIntegrationTestView(false, null, null, List.copyOf(steps));
        }

        if (!ssoRequired) {
            // SSO 미사용 시스템은 메뉴 API 경로를 신청 시점에 수집하지 않으므로, 메뉴 API
            // 호출/응답 검증 단계를 건너뛰고 URL/iframe 검증만으로 연동 테스트를 통과시킨다.
            Instant passedAt = Instant.now();
            SystemIntegrationTestEntity test = testRepository.saveAndFlush(new SystemIntegrationTestEntity(
                    applicantUserId, configurationHash(config), passedAt, passedAt.plus(TEST_TTL)));
            return new SystemIntegrationTestView(true, test.getTestId(), test.getExpiresAt(), List.copyOf(steps));
        }

        SafeExternalHttpClient.Response menuResponse;
        try {
            URI menuUri = baseUri.resolve(config.menuApiPath());
            menuResponse = httpClient.get(menuUri, Map.of());
            if (menuResponse.status() < 200 || menuResponse.status() >= 300) {
                steps.add(failure("MENU_API", "메뉴 API가 HTTP " + menuResponse.status() + " 응답을 반환했습니다. API 경로, HTTPS 인증서 및 출발지 IP 허용 정책을 확인해 주세요.", started, menuResponse.status()));
                return new SystemIntegrationTestView(false, null, null, List.copyOf(steps));
            }
            steps.add(success("MENU_API", "허용된 메뉴 API에 연결했습니다.", started, menuResponse.status()));
        } catch (Exception exception) {
            steps.add(failure("MENU_API", "메뉴 API에 연결할 수 없습니다. (사유: " + reasonOf(exception) + ")", started, null));
            return new SystemIntegrationTestView(false, null, null, List.copyOf(steps));
        }
        MenuMetadataSnapshot snapshot;
        try {
            snapshot = objectMapper.readValue(menuResponse.body(), MenuMetadataSnapshot.class);
            snapshotValidator.validate(snapshot);
            steps.add(success("MENU_RESPONSE", "메뉴 응답 구조와 필수 필드를 확인했습니다.", started, menuResponse.status()));
        } catch (Exception exception) {
            steps.add(failure("MENU_RESPONSE", "메뉴 응답을 검증하지 못했습니다. 메뉴 스냅샷과 시스템 ID를 확인해 주세요. (사유: " + reasonOf(exception) + ")", started, null));
            return new SystemIntegrationTestView(false, null, null, List.copyOf(steps));
        }

        if (verifyExternalLogin) {
            MenuMetadataItem testMenu = snapshot.menus().stream()
                    .filter(menu -> "Y".equals(menu.useYn()))
                    .min(Comparator.comparingInt(MenuMetadataItem::sortOrder)
                            .thenComparing(MenuMetadataItem::menuCode))
                    .orElse(null);
            if (testMenu == null) {
                steps.add(failure("EXTERNAL_LOGIN", "활성 메뉴가 없어 로그인 요청을 보낼 수 없습니다.", started, null));
                return new SystemIntegrationTestView(false, null, null, List.copyOf(steps));
            }

            try {
                externalLoginClient.request(
                        baseUri.toString(), applicant.getLoginId(), testMenu.menuCode());
                steps.add(success("EXTERNAL_LOGIN", "외부 시스템이 로그인 요청을 승인했습니다.", started, null));
            } catch (ApiException exception) {
                steps.add(failure("EXTERNAL_LOGIN", "외부 시스템이 로그인 요청을 승인하지 않았습니다. (사유: " + exception.errorCode().message() + ")", started, null));
                return new SystemIntegrationTestView(false, null, null, List.copyOf(steps));
            }
        }

        Instant passedAt = Instant.now();
        SystemIntegrationTestEntity test = testRepository.saveAndFlush(new SystemIntegrationTestEntity(
                applicantUserId, configurationHash(config), passedAt, passedAt.plus(TEST_TTL)));
        return new SystemIntegrationTestView(true, test.getTestId(), test.getExpiresAt(), List.copyOf(steps));
    }

    @Transactional
    public SystemIntegrationApplicationView submit(UUID applicantUserId, SubmitSystemIntegrationApplicationRequest request) {
        ensureActiveUser(applicantUserId);
        SystemIntegrationConfigRequest config = request.config();
        String baseUrl = normalizeOrigin(config.baseUrl()).toString();
        requireUnusedBaseUrl(baseUrl, null);
        SystemIntegrationTestEntity test = testRepository.findByIdForUpdate(request.testId())
                .orElseThrow(() -> new ApiException(ErrorCode.INVALID_REQUEST));
        if (!test.isUsableBy(applicantUserId, configurationHash(config), Instant.now())) {
            throw new ApiException(ErrorCode.INVALID_REQUEST);
        }
        SystemIntegrationApplicationEntity application = applicationRepository.saveAndFlush(
                new SystemIntegrationApplicationEntity(applicantUserId, generateSystemId(), config.systemName(),
                        config.description(), baseUrl,
                        normalizeEmbeddedUrl(config.embeddedBaseUrl()).toString(), config.menuApiPath(),
                        test.getTestId(), request.ssoRequired() == null || request.ssoRequired(),
                        request.requestMessage()));
        test.consume(Instant.now());
        return toView(application);
    }

    @Transactional(readOnly = true)
    public Page<SystemIntegrationApplicationView> findMine(UUID applicantUserId, int page, int size) {
        return applicationRepository.findAllByApplicantUserIdOrderBySubmittedAtDesc(applicantUserId,
                        PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "submittedAt")))
                .map(this::toView);
    }

    @Transactional(readOnly = true)
    public Page<SystemIntegrationApplicationView> findAdminQueue(SystemIntegrationApplicationStatus status, int page, int size) {
        return applicationRepository.findAllByStatusOrderBySubmittedAtAsc(status,
                        PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "submittedAt")))
                .map(this::toView);
    }

    @Transactional(readOnly = true)
    public SystemIntegrationApplicationView findApplication(UUID applicationId) {
        return applicationRepository.findById(applicationId)
                .map(this::toView)
                .orElseThrow(() -> new ApiException(ErrorCode.INVALID_REQUEST));
    }

    @Transactional
    public SystemIntegrationApplicationView approve(UUID adminUserId, UUID applicationId) {
        SystemIntegrationApplicationEntity application = applicationRepository.findByIdForUpdate(applicationId)
                .orElseThrow(() -> new ApiException(ErrorCode.INVALID_REQUEST));
        if (application.getStatus() != SystemIntegrationApplicationStatus.PENDING) throw new ApiException(ErrorCode.INVALID_REQUEST);
        if (systemService.systemExists(application.getSystemId())) throw new ApiException(ErrorCode.SYSTEM_ALREADY_EXISTS);
        requireUnusedBaseUrl(application.getBaseUrl(), application.getApplicationId());
        UserEntity admin = userRepository.findByIdForUpdate(adminUserId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));
        if (admin.getStatus() != UserStatus.ACTIVE) throw new ApiException(ErrorCode.USER_INACTIVE);

        SystemIntegrationTestView recheck = test(application.getApplicantUserId(),
            new SystemIntegrationConfigRequest(application.getSystemId(), application.getSystemName(),
                application.getDescription(), application.getBaseUrl(), application.getEmbeddedBaseUrl(),
                application.getMenuApiPath()),
            application.getSsoRequired(),
            false);
        if (!recheck.success()) throw new ApiException(ErrorCode.MENU_SOURCE_UNAVAILABLE);
        testRepository.findByIdForUpdate(recheck.testId()).ifPresent(test -> test.consume(Instant.now()));
        systemService.createSystem(new com.company.portal.system.dto.CreateSystemRequest(
                application.getSystemId(), application.getSystemName(), application.getDescription(),
                application.getBaseUrl(), application.getEmbeddedBaseUrl(), true, application.getSsoRequired(),
                application.getSsoRequired() ? application.getMenuApiPath() : null));
        application.approve(adminUserId, Instant.now());
        applicationRepository.saveAndFlush(application);
        return toView(application);
    }

    @Transactional
    public SystemIntegrationApplicationView reject(UUID adminUserId, UUID applicationId, String reason) {
        if (!StringUtils.hasText(reason)) throw new ApiException(ErrorCode.INVALID_REQUEST);
        SystemIntegrationApplicationEntity application = applicationRepository.findByIdForUpdate(applicationId)
                .orElseThrow(() -> new ApiException(ErrorCode.INVALID_REQUEST));
        if (application.getStatus() != SystemIntegrationApplicationStatus.PENDING) throw new ApiException(ErrorCode.INVALID_REQUEST);
        application.reject(adminUserId, reason.trim(), Instant.now());
        return toView(applicationRepository.saveAndFlush(application));
    }

    @Transactional
    public SystemIntegrationApplicationView cancel(UUID applicantUserId, UUID applicationId) {
        SystemIntegrationApplicationEntity application = applicationRepository.findByIdForUpdate(applicationId)
                .orElseThrow(() -> new ApiException(ErrorCode.SYSTEM_INTEGRATION_APPLICATION_NOT_FOUND));
        if (!application.getApplicantUserId().equals(applicantUserId)) {
            throw new ApiException(ErrorCode.SYSTEM_INTEGRATION_APPLICATION_NOT_FOUND);
        }
        if (application.getStatus() != SystemIntegrationApplicationStatus.PENDING) {
            throw new ApiException(ErrorCode.SYSTEM_INTEGRATION_APPLICATION_NOT_PENDING);
        }
        application.cancel();
        return toView(applicationRepository.saveAndFlush(application));
    }

    @Transactional
    public void recordMenuSync(UUID applicationId, UUID syncRunId, String status, String error) {
        SystemIntegrationApplicationEntity application = applicationRepository.findByIdForUpdate(applicationId)
                .orElseThrow(() -> new ApiException(ErrorCode.INVALID_REQUEST));
        application.recordMenuSync(syncRunId, status, error);
    }

    private SystemIntegrationApplicationView toView(SystemIntegrationApplicationEntity application) {
        String loginId = userRepository.findById(application.getApplicantUserId()).map(UserEntity::getLoginId).orElse("unknown");
        return SystemIntegrationApplicationView.from(application, loginId);
    }

    private void ensureActiveUser(UUID userId) {
        UserEntity user = userRepository.findByIdForUpdate(userId).orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));
        if (user.getStatus() != UserStatus.ACTIVE) throw new ApiException(ErrorCode.USER_INACTIVE);
    }

    private String generateSystemId() {
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder id = new StringBuilder("SYS_");
            for (int i = 0; i < SYSTEM_ID_SUFFIX_LENGTH; i++) {
                id.append(SYSTEM_ID_CHARS.charAt(SYSTEM_ID_RANDOM.nextInt(SYSTEM_ID_CHARS.length())));
            }
            String candidate = id.toString();
            if (!systemService.systemExists(candidate) && !applicationRepository.existsBySystemId(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Unable to generate a unique system id");
    }

    private void requireUnusedBaseUrl(String baseUrl, UUID excludedApplicationId) {
        String key = SystemUrlKey.of(baseUrl);
        boolean registered = systemService.baseUrlExists(key);
        boolean pending = applicationRepository.findAllByStatus(SystemIntegrationApplicationStatus.PENDING).stream()
                .filter(application -> !application.getApplicationId().equals(excludedApplicationId))
                .anyMatch(application -> key.equals(SystemUrlKey.of(application.getBaseUrl())));
        if (registered || pending) {
            throw new ApiException(ErrorCode.SYSTEM_URL_ALREADY_EXISTS);
        }
    }

    private void validateMenuPath(String path) {
        if (!StringUtils.hasText(path) || !path.startsWith("/") || path.startsWith("//")
                || path.contains("..") || path.contains("?") || path.contains("#")
                || path.contains("\\") || path.contains("\r") || path.contains("\n")) {
            throw new IllegalArgumentException("Invalid menu API path");
        }
    }

    private URI normalizeOrigin(String value) {
        URI uri = normalizeEmbeddedUrl(value);
        if (uri.getPath() != null && !uri.getPath().isEmpty() && !"/".equals(uri.getPath())) {
            throw new IllegalArgumentException("Invalid system URL");
        }
        return uri;
    }

    private URI normalizeEmbeddedUrl(String value) {
        URI uri = URI.create(value);
        String scheme = uri.getScheme();
        if (uri.getHost() == null || uri.getRawUserInfo() != null || uri.getRawQuery() != null
                || uri.getRawFragment() != null
                || !("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))) {
            throw new IllegalArgumentException("Invalid system URL");
        }
        if ("http".equalsIgnoreCase(scheme) && !networkPolicy.isLocalDevelopment()) {
            throw new IllegalArgumentException("Invalid system URL");
        }
        return uri;
    }

    private String configurationHash(SystemIntegrationConfigRequest config) {
        return SystemIntegrationConfigHash.calculate(objectMapper, config);
    }

    private String reasonOf(Exception exception) {
        String message = exception.getMessage() == null ? "" : exception.getMessage();
        if (exception instanceof java.net.UnknownHostException) return "호스트 이름을 찾을 수 없습니다.";
        if (exception instanceof java.net.ConnectException) return "연결이 거부되었거나 서버가 응답하지 않습니다.";
        if (exception instanceof java.net.SocketTimeoutException) return "응답 시간이 초과되었습니다.";
        if (exception instanceof javax.net.ssl.SSLException) return "TLS 인증서 검증에 실패했습니다.";
        if (message.contains("non-public network")) return "공인 주소가 아닌 내부망 주소는 허용되지 않습니다.";
        if (message.contains("public IPv4")) return "IPv4 주소로 해석되지 않습니다.";
        if (message.contains("HTTP is only allowed")) return "현재 환경에서는 HTTPS만 허용됩니다.";
        if (message.contains("public HTTP/HTTPS ports")) return "허용되지 않는 포트입니다. (80/443만 허용)";
        if (message.contains("size limit")) return "응답 크기가 제한을 초과했습니다.";
        if (message.equals("Invalid menu API path")) return "메뉴 API 경로 형식이 올바르지 않습니다.";
        if (message.equals("Invalid system URL") || exception instanceof IllegalArgumentException) {
            return "URL 형식이 올바르지 않거나 허용되지 않는 URL입니다. (경로 없이 http(s)://호스트:포트 형식)";
        }
        if (exception instanceof com.fasterxml.jackson.core.JsonProcessingException) return "응답이 올바른 JSON 형식이 아닙니다.";
        return "알 수 없는 오류(" + exception.getClass().getSimpleName() + ")";
    }

    private IntegrationTestStepView success(String code, String message, Instant started, Integer status) {
        return new IntegrationTestStepView(code, "SUCCESS", message, Duration.between(started, Instant.now()).toMillis(), status);
    }

    private IntegrationTestStepView failure(String code, String message, Instant started, Integer status) {
        return new IntegrationTestStepView(code, "FAILED", message, Duration.between(started, Instant.now()).toMillis(), status);
    }

}
