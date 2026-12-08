# F-ONE 외부 시스템 SSO handoff 규격

## 인증 흐름

1. 로그인 사용자가 승인된 시스템 메뉴를 선택합니다.
2. F-ONE Frontend가 `POST /api/v1/sso/handoff`에 `systemId`, `menuCode`를 보냅니다. 세션 쿠키와 CSRF 토큰이 필요합니다.
3. F-ONE Backend는 로그인 사용자, 사용자 활성 상태, 시스템/메뉴 활성 상태와 메뉴 권한을 검증합니다. 사용자 사번은 F-ONE DB의 `LOGIN_ID`에서 가져옵니다.
4. F-ONE Backend는 사번, 시스템 ID, 메뉴 코드를 외부 Backend에 직접 전달합니다. 사번은 브라우저 응답이나 URL에 포함하지 않습니다.
5. 외부 Backend는 공유 비밀값과 사용자/시스템/메뉴를 확인하고 짧은 TTL의 단회 handoff code를 반환합니다.
6. F-ONE은 code를 외부 URL fragment로 iframe에 전달합니다. 외부 Frontend는 fragment를 읽고 즉시 지운 뒤 외부 Backend에 제출합니다.
7. 외부 Backend는 code를 한 번만 소비하고 자체 세션 쿠키를 발급합니다. 기존 업무 화면은 그 세션을 사용합니다.

F-ONE 메뉴 접근 권한과 외부 시스템 내부 역할은 별개입니다. 외부 시스템은 로컬 활성 계정의 역할을 적용해야 하며, 계정을 자동 생성하거나 활성화하지 않습니다.

## 외부 Backend login API

```http
POST {baseUrl}/api/auth/f-one/login
Content-Type: application/json
X-FONE-Integration-Key: <server-only shared secret>
```

```json
{
  "employeeNo": "1180540",
  "systemId": "DUMMY_EXTERNAL",
  "menuCode": "WORK_LIST"
}
```

성공 응답은 F-ONE의 공통 API envelope에 다음 데이터를 포함합니다.

```json
{
  "success": true,
  "data": {
    "handoffCode": "opaque-single-use-code",
    "consumePath": "/sso/consume"
  }
}
```

F-ONE은 응답의 `consumePath`가 `/sso/consume`인지 확인하고 code를 `embeddedBaseUrl`에 이어 `#code=...` fragment로 붙입니다. Code는 충분한 난수성을 가져야 하고 짧은 TTL 및 단회 소비를 적용해야 합니다. 사용하지 않은 code도 서버 재시작 시 무효화될 수 있습니다.

## 브라우저 세션 consume

외부 Frontend는 `#code=...`를 읽은 즉시 history에서 fragment를 지운 다음 다음 API를 호출합니다.

```http
POST /api/auth/f-one/consume
Content-Type: application/json
```

```json
{ "handoffCode": "opaque-single-use-code" }
```

성공 시 외부 Backend는 자체 HttpOnly 세션을 생성합니다. 만료, 재사용, 잘못된 code, 비활성 계정은 실패해야 하며 세션을 만들면 안 됩니다. Handoff code를 query parameter, localStorage, sessionStorage, 서버 로그 또는 오류 메시지에 기록하지 않습니다. `/api/sso/consume`은 별도의 온보딩 테스트 용도이며 로그인 handoff에 사용하지 않습니다.

## 서버 설정과 전송

- `FONE_SSO_SHARED_SECRET`은 F-ONE과 외부 Backend에만 동일하게 설정합니다. 최소 길이는 32자이며 프론트엔드 빌드 변수로 전달하지 않습니다.
- F-ONE은 local 개발 프로파일에서 loopback/RFC1918 대상의 HTTP를 허용할 수 있습니다. Dummy의 비보안 요청은 개발 설정(`ALLOW_INSECURE_F_ONE_LOGIN_FOR_DEV=true`)과 호출 출발지가 loopback 또는 사설 IP라는 조건을 모두 만족해야 합니다.
- 그 외 환경에서는 HTTPS를 사용합니다. 운영에서 HTTP를 허용하거나 공유 비밀값을 React 코드에 넣지 않습니다.
- F-ONE 응답이나 iframe URL에서 사번을 전달하지 않습니다. URL fragment에는 단회 handoff code만 잠시 포함됩니다.
- iframe을 허용하도록 CSP `frame-ancestors` 및 쿠키의 `SameSite`/`Secure` 설정을 실제 브라우저 환경에 맞춥니다.

## 기존 Ticket API

SSO Ticket 발급·교환 및 온보딩 테스트 티켓 API는 제거되었고 handoff 방식으로 대체되었습니다. SSO 연결 검증은 시스템 등록 신청의 전체 연결 테스트(`EXTERNAL_LOGIN` 단계)에서 수행합니다.
