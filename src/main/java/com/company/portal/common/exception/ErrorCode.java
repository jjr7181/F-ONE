package com.company.portal.common.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "요청 형식이 올바르지 않습니다."),
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "요청값 검증에 실패했습니다."),
    AUTHENTICATION_FAILED(HttpStatus.UNAUTHORIZED, "로그인 정보가 올바르지 않습니다."),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "사용자를 찾을 수 없습니다."),
    DUPLICATE_LOGIN_ID(HttpStatus.CONFLICT, "이미 사용 중인 로그인 ID입니다."),
    LAST_ADMIN_REQUIRED(HttpStatus.CONFLICT, "활성 관리자 계정은 최소 한 개 이상 유지해야 합니다."),
    SYSTEM_NOT_FOUND(HttpStatus.NOT_FOUND, "업무 시스템을 찾을 수 없습니다."),
    SYSTEM_ALREADY_EXISTS(HttpStatus.CONFLICT, "이미 등록된 시스템 ID입니다."),
    SYSTEM_DISABLED(HttpStatus.CONFLICT, "비활성화된 업무 시스템입니다."),
    INVALID_SYSTEM_URL(HttpStatus.BAD_REQUEST, "시스템 URL은 절대 HTTP 또는 HTTPS URL이어야 합니다."),
    SYSTEM_ACCOUNT_CONFLICT(HttpStatus.CONFLICT, "사용자 시스템 계정이 동시에 변경되었습니다. 다시 시도해 주세요."),
    INTEGRATION_CREDENTIAL_NOT_FOUND(HttpStatus.CONFLICT, "하위 시스템 서버 간 인증 정보가 설정되지 않았습니다."),
    INTEGRATION_CREDENTIAL_INVALID(HttpStatus.CONFLICT, "하위 시스템 서버 간 인증 정보를 복호화할 수 없습니다."),
    INSECURE_MENU_ENDPOINT(HttpStatus.BAD_REQUEST, "메뉴 메타데이터 API는 HTTPS를 사용해야 합니다."),
    MENU_SOURCE_UNAVAILABLE(HttpStatus.BAD_GATEWAY, "하위 시스템 메뉴 정보를 가져오지 못했습니다."),
    INVALID_MENU_SNAPSHOT(HttpStatus.BAD_GATEWAY, "하위 시스템 메뉴 스냅샷 형식이 올바르지 않습니다."),
    MENU_SYNC_STORAGE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "메뉴 동기화 결과를 저장하지 못했습니다."),
    MENU_SYNC_RUN_NOT_FOUND(HttpStatus.NOT_FOUND, "메뉴 동기화 실행 결과를 찾을 수 없습니다."),
    MENU_NOT_FOUND(HttpStatus.NOT_FOUND, "메뉴를 찾을 수 없습니다."),
    MENU_INACTIVE(HttpStatus.CONFLICT, "비활성화되었거나 포탈에서 숨겨진 메뉴입니다."),
    MENU_AUTH_REQUEST_NOT_FOUND(HttpStatus.NOT_FOUND, "메뉴 권한 신청을 찾을 수 없습니다."),
    MENU_AUTH_REQUEST_NOT_PENDING(HttpStatus.CONFLICT, "대기 상태인 신청만 처리할 수 있습니다."),
    MENU_AUTH_REQUEST_ALREADY_PENDING(HttpStatus.CONFLICT, "이미 대기 중인 메뉴 권한 신청이 있습니다."),
    MENU_AUTHORIZATION_ALREADY_ACTIVE(HttpStatus.CONFLICT, "이미 승인된 메뉴 권한입니다."),
    MENU_AUTHORIZATION_NOT_ACTIVE(HttpStatus.CONFLICT, "회수할 활성 메뉴 권한이 없습니다."),
    MENU_AUTH_HISTORY_NOT_FOUND(HttpStatus.CONFLICT, "권한 회수에 연결할 승인 이력이 없습니다."),
    MENU_AUTHORIZATION_REQUIRED(HttpStatus.FORBIDDEN, "해당 메뉴에 대한 활성 권한이 없습니다."),
    SYSTEM_ACCOUNT_NOT_CONFIGURED(HttpStatus.CONFLICT, "하위 시스템 사용자 계정이 설정되지 않았습니다."),
    SYSTEM_ACCOUNT_SECRET_INVALID(HttpStatus.CONFLICT, "하위 시스템 사용자 인증 정보를 복호화할 수 없습니다."),
    SSO_TICKET_INVALID(HttpStatus.UNAUTHORIZED, "유효하지 않거나 만료된 SSO 티켓입니다."),
    SSO_REQUEST_AUTH_FAILED(HttpStatus.UNAUTHORIZED, "하위 시스템 요청 인증에 실패했습니다."),
    SSO_REQUEST_REPLAYED(HttpStatus.CONFLICT, "이미 사용된 하위 시스템 요청 nonce입니다."),
    NOTICE_NOT_FOUND(HttpStatus.NOT_FOUND, "공지사항을 찾을 수 없습니다."),
    NOTIFICATION_NOT_FOUND(HttpStatus.NOT_FOUND, "알림을 찾을 수 없습니다."),
    USER_INACTIVE(HttpStatus.FORBIDDEN, "비활성화된 사용자는 요청을 수행할 수 없습니다."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다.");

    private final HttpStatus status;
    private final String message;

    ErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    public HttpStatus status() {
        return status;
    }

    public String message() {
        return message;
    }
}
