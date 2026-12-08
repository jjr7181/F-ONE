# F-ONE 외부 시스템 연동 가이드

이 문서는 실제 소스 코드(`ExternalIntegrationNetworkPolicy`, `SafeExternalHttpClient`,
`SystemIntegrationApplicationService`, `SsoHandoffService`, `SsoTicketController`,
`MenuSnapshotValidator`)를 기준으로 작성되었습니다. 코드와 문서가 어긋나면 코드가 우선합니다.

## 0. 동일 와이파이망의 타 PC(LAN IP)로 연동 테스트가 가능한가

**결론: 기능별로 가능 여부가 다릅니다. 하나의 정책이 아니라 3곳의 서로 다른 검증 로직이 각각 적용됩니다.**

F-ONE 로컬 개발 프로파일(`SPRING_PROFILES_ACTIVE=local`)을 기준으로 정리하면:

| 기능 | 화면/API | 검증 로직 | 같은 와이파이망 타 PC LAN IP(`http://192.168.x.x:PORT`)로 가능? |
|---|---|---|---|
| 전체 연결 테스트 (URL_FORMAT / MENU_API / MENU_RESPONSE / EXTERNAL_LOGIN) | "전체 연결 테스트" 버튼 → `POST /api/v1/system-applications/test` → F-ONE Backend가 외부 `POST /api/auth/f-one/login` 직접 호출 | [SystemIntegrationApplicationService.java](/Users/jrc/Documents/소스코드/F-ONE/src/main/java/com/company/portal/system/service/SystemIntegrationApplicationService.java) `test()` + [ExternalLoginHandoffClient.java](/Users/jrc/Documents/소스코드/F-ONE/src/main/java/com/company/portal/sso/service/ExternalLoginHandoffClient.java) | 자동 로그인 사용 시 메뉴 API 응답과 활성 메뉴를 검증한 뒤 로그인 세션 사용자의 `LOGIN_ID`를 전달합니다. 서버 간 공유 키 설정과 `SafeExternalHttpClient` 네트워크 정책을 적용합니다. 외부가 발급한 일회용 연결 코드는 응답·브라우저에 전달하지 않으며 iframe 세션 연결은 검증하지 않습니다. |
| 로그인 handoff (F-ONE → 외부 시스템) | 사용자 메뉴 선택 → F-ONE `POST /api/v1/sso/handoff` → 외부 `POST /api/auth/f-one/login` | [SsoHandoffService.java](/Users/jrc/Documents/소스코드/F-ONE/src/main/java/com/company/portal/sso/service/SsoHandoffService.java), [SafeExternalHttpClient.java](/Users/jrc/Documents/소스코드/F-ONE/src/main/java/com/company/portal/system/service/SafeExternalHttpClient.java) | local 프로파일에서 loopback/RFC1918 대상 HTTP 허용. 운영은 HTTPS이며 내부망 주소는 명시적으로 승인된 host:port만 허용 |

즉, **"전체 연결 테스트"는 등록 시 필요한 외부 로그인 API 확인까지 포함하지만 실제 로그인 handoff와는 별도 흐름**입니다. 테스트 통과를 브라우저 세션 연결까지 성공한 것으로 오인하면 안 됩니다. Handoff는 F-ONE Backend가 외부 Backend를 호출하고, 외부 시스템 브라우저 세션은 iframe consume 단계에서 별도로 생성됩니다.

### 타 PC LAN IP로 SSO까지 포함한 전체 연동을 테스트하려면

1. 외부 시스템과 F-ONE 백엔드 중 최소 한쪽(권장: 양쪽 모두)에 로컬 개발용 자체 서명 인증서 등으로 HTTPS를 구성합니다.
2. 연동 신청 화면에 `https://` scheme으로 기본/임베딩 URL을 등록합니다(local profile에서도 HTTPS는 항상 허용됨).
3. 자체 서명 인증서를 쓰는 경우 Java(F-ONE 백엔드)와 브라우저 양쪽에 인증서를 신뢰 등록해야 `SafeExternalHttpClient`의 TLS 핸드셰이크 및 브라우저의 iframe/팝업 로드가 모두 성공합니다.
4. 운영에서 사설 IP 대역을 명시적으로 허용해야 하는 경우에는 `portal.external-integration.approved-internal-targets`(env: `EXTERNAL_INTEGRATION_APPROVED_INTERNAL_TARGETS`, `host:port` 콤마 구분)에 등록합니다. 이 목록은 운영 프로파일에서도 HTTP를 허용하지 않으며, 등록된 대상에 한해 loopback/사설 IP 차단만 해제합니다.
5. [SystemIntegrationApplicationService.approve()](/Users/jrc/Documents/소스코드/F-ONE/src/main/java/com/company/portal/system/service/SystemIntegrationApplicationService.java)는 승인 시 동일한 `test()` 로직을 재검증하므로, 승인 시점에도 네트워크 경로가 유지되어야 합니다(타 PC가 꺼져 있거나 IP가 바뀌면 승인이 실패합니다).

### 타 PC에서 F-ONE 프론트엔드/백엔드 자체에 접속하는 경우(참고)

이번 질문과는 별개로, 만약 **외부 시스템이 아니라 F-ONE 자체**를 다른 PC의 브라우저에서 `http://<F-ONE-PC-IP>:3000`으로 접속하려는 상황이라면, Backend의 CORS 허용 Origin이 기본값 `http://localhost:3000` 한 곳으로 고정되어 있어([application.yml](/Users/jrc/Documents/소스코드/F-ONE/src/main/resources/application.yml:53), [SecurityConfig.java](/Users/jrc/Documents/소스코드/F-ONE/src/main/java/com/company/portal/common/config/SecurityConfig.java:37)) 별도로 `CORS_ALLOWED_ORIGINS` 환경변수에 해당 Origin을 추가해야 API 호출이 CORS에 막히지 않습니다. (이 가이드의 본문은 F-ONE이 호출하는 "외부 시스템"에 대한 내용이며, 이 항목은 그와 반대 방향입니다.)

## 1. 인증 경계

- F-ONE은 로그인 사용자, 시스템·메뉴 활성 상태, 사용자별 메뉴 권한을 검증합니다.
- 검증 후 F-ONE Backend만 `LOGIN_ID`(사번)를 외부 Backend에 전달합니다. 브라우저에는 사번을 반환하지 않습니다.
- 외부 시스템은 사번으로 자체 사용자를 조회하고 활성 계정에 한해 자체 역할(USER/ADMIN 등)을 적용합니다. **계정을 자동 생성하지 않습니다.**
- 단회 handoff code는 외부 시스템 자체 세션을 iframe 브라우저에 연결하기 위한 값입니다. F-ONE 메뉴 접근 권한과 외부 시스템 내부 역할은 별개입니다.
- F-ONE의 메뉴 접근 권한과 외부 시스템 내부 역할은 별개의 체계입니다.

## 2. 외부 시스템이 반드시 개발해야 하는 항목

연동을 위해 외부 시스템 쪽에서 **필수로 구현해야 하는 항목**은 다음과 같습니다.

### 2.1 메뉴 API (필수)

```http
GET {baseUrl}{menuApiPath}
Accept: application/json
```

(`baseUrl`과 `menuApiPath`는 F-ONE 연동 신청 화면에 입력한 값으로 조합됩니다. 예: `http://localhost:8090` + `/api/portal/menus`)

응답 스키마 ([MenuMetadataSnapshot](/Users/jrc/Documents/소스코드/F-ONE/src/main/java/com/company/portal/menu/dto/MenuMetadataSnapshot.java), [MenuMetadataItem](/Users/jrc/Documents/소스코드/F-ONE/src/main/java/com/company/portal/menu/dto/MenuMetadataItem.java)):

```json
{
  "version": 1,
  "menus": [
    {
      "menuCode": "WORK_LIST",
      "parentCode": "WORK",
      "menuName": "업무 목록",
      "menuUrl": "/embed/work/list",
      "sortOrder": 1,
      "useYn": "Y"
    }
  ]
}
```

[MenuSnapshotValidator.java](/Users/jrc/Documents/소스코드/F-ONE/src/main/java/com/company/portal/menu/service/MenuSnapshotValidator.java)가 다음을 엄격히 검사하며, 위반 시 연동 테스트가 `MENU_RESPONSE: FAILED`로 실패합니다.

- `systemId` 필드는 있어도 무시합니다. 시스템 ID는 F-ONE이 신청 제출 시 `SYS_` + 8자리 영문·숫자로 자동 생성하며 외부 시스템은 알 필요가 없습니다.
- `version >= 1`
- 메뉴 수 최대 10,000개
- `menuCode`/`parentCode`는 `^[A-Za-z0-9._-]{1,100}$` 패턴
- `menuName`은 공백 불가, 최대 200자
- `menuUrl`은 최대 2048자, **상대 경로만 허용**(절대 URL·authority·fragment 금지, `/`로 시작, `//` 금지, `..` 세그먼트 금지)
- `sortOrder >= 0`
- `useYn`은 정확히 `"Y"` 또는 `"N"`
- `menuCode`는 응답 내에서 유일해야 함
- `parentCode`가 있으면 동일 응답 안에 그 코드가 존재해야 하며, 부모-자식 관계에 순환이 없어야 함

메뉴 API에는 HMAC, API Key, 공유 Secret 같은 애플리케이션 레벨 인증을 요구하지 않습니다(F-ONE이 보내지 않습니다). 대신 **네트워크 레벨 접근 제어**로 보호해야 합니다(2.2 참고).

### 2.2 메뉴 API 출발지 IP 제어 (필수)

외부 시스템은 F-ONE 백엔드가 실제로 호출하는 출발지 IP만 허용해야 합니다. Dummy 시스템 예시(`MENU_API_ALLOWED_IPS` 환경변수, exact-match 비교, 비어 있으면 전체 거부)를 참고해 동일한 수준의 명시적 allowlist를 구현해야 합니다.

- F-ONE이 다른 PC(LAN IP)에서 실행된다면, 그 PC의 실제 사설 IP를 허용 목록에 추가해야 합니다. `localhost`/`127.0.0.1`만 등록되어 있으면 타 PC의 F-ONE 백엔드 호출은 거부됩니다.
- Reverse Proxy가 있다면 `X-Forwarded-For`를 무조건 신뢰하지 말고, 신뢰할 proxy에서만 전달되도록 네트워크 경계를 구성해야 합니다.
- 운영/개발 allowlist는 분리 관리합니다. 연동 신청 payload로 allowlist를 바꿀 수 없게 합니다.

### 2.3 F-ONE server-to-server login API (필수)

F-ONE Backend는 사용자와 메뉴 권한을 검증한 다음 외부 Backend에 직접 요청합니다. 공유 비밀값은 양쪽 서버의 환경 설정에만 저장하며 프론트엔드로 전달하지 않습니다.

```http
POST {baseUrl}/api/auth/f-one/login
Content-Type: application/json
X-FONE-Integration-Key: <shared server-side secret>

{
  "employeeNo": "1180540",
  "menuCode": "WORK_LIST"
}
```

- 외부 Backend는 공유 비밀값, 메뉴 코드, 사용자 존재 여부 및 활성 상태를 검증해야 합니다. 계정이 없거나 비활성이면 거부하고 자동 생성하지 않습니다.
- 성공 시 API envelope의 `data.handoffCode`와 `data.consumePath`(`/sso/consume`)를 반환합니다. 연결 코드는 짧은 TTL(현재 Dummy 기준 60초)의 불투명한 단회용 값이어야 합니다.
- 로컬 HTTP는 개발 환경(Dummy는 `ALLOW_INSECURE_F_ONE_LOGIN_FOR_DEV=true`)에서 호출 출발지가 loopback 또는 사설 IP(RFC1918/링크로컬)인 경우에만 허용하고, 원격/운영 연결은 HTTPS를 사용합니다(0절 참고).

### 2.4 iframe 세션 연결 및 자체 세션 생성 (필수)

F-ONE은 외부 시스템의 `/sso/consume#code=...` 경로를 iframe으로 엽니다. 외부 Frontend는 fragment에서 코드를 읽은 즉시 주소에서 제거한 다음 외부 Backend로 전달합니다.

```http
POST /api/auth/f-one/consume
Content-Type: application/json

{ "handoffCode": "<opaque one-time code>" }
```

- 사번은 브라우저 URL, localStorage, sessionStorage에 저장하지 않습니다.
- 외부 Backend는 연결 코드를 단회 소비하고 사용자 세션을 생성해야 합니다. 만료/오류/재사용이면 세션을 만들지 않습니다.

### 2.5 자체 세션 쿠키 정책 (필수)

- 연결 코드 소비와 로컬 사용자 확인이 성공한 뒤에만 자체 세션(쿠키)을 발급합니다.
- HTTPS 운영 환경에서는 `Secure`, `HttpOnly`, 적절한 `SameSite` 쿠키 속성을 사용합니다.
- 로컬 HTTP 개발 환경에서는 `Secure=true` 쿠키가 HTTP로는 브라우저에 저장되지 않으므로, 개발 전용으로 `Secure=false`를 쓰되 운영 설정과 혼동하지 않도록 환경변수로 분리합니다(Dummy 예시: `SESSION_SECURE`).

### 2.6 iframe/팝업 임베딩 허용 (필수)

- 외부 시스템 화면이 F-ONE 프론트엔드 Origin에서 iframe 또는 새 창(팝업)으로 열릴 수 있어야 합니다.
- CSP `frame-ancestors` 또는 `X-Frame-Options`로 F-ONE 프론트엔드의 실제 접속 Origin(개발: `http://localhost:3000`, 타 PC 접속 시 그 PC의 실제 Origin, 운영: 실제 도메인)을 명시적으로 허용해야 합니다. 허용하지 않으면 브라우저가 로드 자체를 차단합니다(Dummy 예시: `FRAME_ANCESTORS` 환경변수).
- `load` 이벤트는 "탐색이 완료되었다"는 것만 알려줄 뿐 교차 출처 iframe 내부의 로그인 성공/실패를 알려주지 않습니다. 화면이 실제로 정상 표시되는지는 사람이 직접 확인해야 합니다.

### 2.7 URL 형식 제약 준수 (필수, 신규 입력 시 검증됨)

F-ONE이 등록을 받아들이는 기본 URL/임베딩 URL은 다음을 만족해야 합니다.

- scheme은 `http` 또는 `https`만 허용(그 외 `ftp`, `file`, `javascript` 등은 모두 거부)
- `user:pass@host` 형태의 userinfo 금지
- Query string, Fragment 금지
- HTTP는 로컬 개발 프로파일에서만 허용, 운영에서는 HTTPS만 허용
- 기본 URL은 Origin만 허용(경로가 있으면 거부), 임베딩 URL은 경로를 허용

## 3. 연동 전체 흐름 요약

1. 신청자가 연동 신청 화면에서 `전체 연결 테스트`를 누릅니다. 자동 로그인 사용 시 URL_FORMAT → MENU_API → MENU_RESPONSE → EXTERNAL_LOGIN을 순서대로 통과해야 서버에서 10분 TTL의 테스트 증명을 발급합니다. 자동 로그인 미사용이면 메뉴 및 외부 로그인 검증을 생략합니다.
2. 신청자가 "화면 확인" 버튼으로 임베딩 URL을 팝업으로 열어 실제 화면이 표시되는지 **사람이 직접** 확인합니다(자동 판정 아님).
3. 자동 로그인 사용 시 전체 연결 테스트의 EXTERNAL_LOGIN 단계에서 활성 메뉴 중 정렬 순서가 가장 빠른 메뉴를 골라 F-ONE Backend가 외부 로그인 API를 직접 호출합니다. 성공은 외부 API가 현재 F-ONE 로그인 사용자의 로그인을 승인하고 유효한 handoff 응답을 반환했음을 뜻하며, 연결 코드는 브라우저에 전달하지 않고 iframe 세션/업무 화면 진입도 검증하지 않습니다.
4. 신청자가 연동 신청을 제출하면 테스트 증명이 소비되고 관리자 승인 대기열에 들어갑니다.
5. 관리자가 승인하면 네트워크 및 메뉴 API 검증이 다시 수행된 뒤 시스템이 등록되고 메뉴 동기화가 실행됩니다. 승인 처리에서는 브라우저용 연결 코드가 발급되는 외부 로그인 단계를 반복하지 않습니다.
6. 이후 일반 사용자는 메뉴 클릭 시 `/api/v1/sso/handoff` → F-ONE Backend가 사번을 외부 Backend로 POST → 외부 Backend가 단회 handoff code 반환 → iframe에서 `/api/auth/f-one/consume` → 외부 시스템 자체 세션 생성 → 업무 화면 표시 흐름을 따릅니다.

## 4. 운영 점검표

- [ ] 외부 메뉴 API가 HTTPS이며, F-ONE 백엔드의 실제 출발 IP만 네트워크 레벨에서 허용됨
- [ ] 개발/테스트/운영 source-IP allowlist가 분리되어 있음
- [ ] `GET {baseUrl}{menuApiPath}`가 `MenuSnapshotValidator` 규칙을 만족하는 응답을 반환함
- [ ] F-ONE 관리자가 시스템을 등록하고 메뉴 동기화가 성공함
- [ ] 사용자별 F-ONE 메뉴 접근 신청이 별도로 승인됨
- [ ] F-ONE 세션과 메뉴 권한이 확인된 경우에만 외부 Backend 호출이 이뤄짐
- [ ] 외부 handoff code의 만료/재사용/잘못된 값이 거부되고 세션이 생성되지 않음(실제 테스트 권장)
- [ ] 외부 시스템의 등록/활성 사용자만 로그인되고, 자체 역할이 적용됨(F-ONE 표시값으로 임의 계정 생성 금지)
- [ ] handoff code, 공유 비밀값, 세션 식별자가 로그에서 노출되지 않음
- [ ] 외부 시스템의 CSP `frame-ancestors`/`X-Frame-Options`가 F-ONE 프론트엔드 Origin을 허용함
- [ ] 운영에서 HTTP가 어떤 경로로도 허용되지 않음(연동 URL 등록, SSO handoff, 메뉴 API 호출 모두)
- [ ] 내부망/사설 IP 대상을 운영에서 사용해야 한다면 `EXTERNAL_INTEGRATION_APPROVED_INTERNAL_TARGETS`에 명시적으로 등록되어 있고, 전면 허용이 아님을 확인
- [ ] Reverse Proxy가 있다면 forwarding 헤더를 신뢰 가능한 구간에서만 덮어쓰고 upstream 직접 접근을 차단함

## 5. 참고: 현재 F-ONE HTTP/HTTPS 정책 요약

| 구분 | local/dev | production |
|---|---|---|
| HTTP | 허용 | 거부 |
| HTTPS | 허용 | 허용 |
| localhost/127.0.0.1/::1 | 허용 | 기본 거부(승인된 내부망 대상만 예외) |
| 사설 IP(RFC1918) | 외부 연동 호출에서 허용 | `approved-internal-targets` 등록 대상만 허용 |
| SSO handoff HTTP | local 프로파일 + loopback/사설 IP 외부 Backend 허용 | 불허 |

정책의 단일 판단 주체는 [ExternalIntegrationNetworkPolicy.java](/Users/jrc/Documents/소스코드/F-ONE/src/main/java/com/company/portal/system/service/ExternalIntegrationNetworkPolicy.java)이며, Spring Profile(`local & !prod`) 판별은 이 클래스에서만 수행합니다.

## 시스템 중복 등록 방지

동일 시스템 여부는 Backend API URL(`baseUrl`)의 scheme/host/port를 소문자·기본 포트로 정규화해 비교합니다. 이미 등록된 시스템 또는 승인 대기 중인 신청과 같으면 신청 제출과 승인 시 `SYSTEM_URL_ALREADY_EXISTS`(409)로 거부합니다.
