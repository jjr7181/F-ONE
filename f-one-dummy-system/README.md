# F-ONE Dummy External System

F-ONE의 메뉴 메타데이터 계약과 서버 간 SSO handoff 연동을 검증하기 위한 독립 개발용 외부 시스템입니다.

## 구성

- Backend: Express + TypeScript, `8090`
- Frontend: React + Vite, `3100`
- Session: `express-session`
- Storage: 개발용 메모리 데이터와 업로드 디렉터리

## 실행

```bash
cd backend
cp .env.example .env
npm install
npm run dev
```

별도 터미널:

```bash
cd frontend
cp .env.example .env
npm install
npm run dev
```

브라우저: `http://localhost:3100`

테스트 계정:

- 관리자: `dummyadmin` / `Dummy@1234!` (ADMIN, 활성)
- 사용자: `testuser` / `Test@1234!` (USER, 활성)
- 비활성 검증 계정: `inactiveuser` (USER, 비활성; 로컬 로그인 비밀번호는 `Test@1234!`이나 로그인이 거부됩니다)
- 연동 확인 사용자: `1180540`, `1180295`, `1180485`, `1180519` / 모두 `Test@1234!`

실제 운영 계정과 키를 사용하지 마세요.

## F-ONE 등록

관리자 권한으로 F-ONE에 다음 시스템을 등록합니다.

```json
{
  "systemId": "DUMMY_EXTERNAL",
  "systemName": "F-ONE Dummy External System",
  "description": "연동 테스트용",
  "baseUrl": "http://localhost:8090",
  "embeddedBaseUrl": "http://localhost:3100/embed",
  "authApiUrl": "http://localhost:8090/api/portal/auth",
  "enabled": true
}
```

HMAC credential 등록은 필요하지 않습니다. 외부 메뉴 API는 `MENU_API_ALLOWED_IPS`에 지정한 F-ONE Backend 출발 IP만 허용하며, 비어 있으면 모두 거부합니다. 개발/테스트/운영 allowlist를 분리하고 운영에서는 F-ONE 고정 egress IP만 등록하세요.

그 후 F-ONE 관리자에서 메뉴 동기화를 실행하면 `GET /api/portal/menus`가 호출됩니다.
F-ONE 메뉴에 연동 테스트 화면을 노출하려면 `API_TEST` 메뉴의 `menuUrl`을 `/embed/api-test`로 설정합니다. 이 화면은 포탈에서 발급한 SSO 세션을 이용해 실제 외부 API를 호출합니다.

## 연동 테스트 API

- `GET /api/demo/status`: 인증 없이 더미 시스템 상태를 반환합니다.
- `GET /api/demo/profile`: 로그인 세션의 사용자 ID와 역할을 반환합니다.
- `POST /api/demo/echo`: `{ "message": "test" }`를 전송하고 처리한 메시지와 세션 사용자 ID를 반환합니다.

세션 기반 API는 직접 로그인하거나 F-ONE handoff 후 사용할 수 있습니다. `/embed/api-test` 화면에서 버튼으로 각 API를 호출하고 HTTP 상태/JSON 응답을 확인할 수 있습니다.

## 사용자 및 역할 관리

관리자 계정은 `/users`에서 사용자 역할과 활성 상태를 변경할 수 있습니다. 동등한 서버 API는 `PATCH /api/admin/users/{loginId}`이며 `{ "role": "USER" | "ADMIN", "active": true | false }`를 받습니다. 이 API는 ADMIN 역할이 필요합니다. 로그인 세션은 각 인증 API 요청 때 계정의 현재 역할/활성 상태와 다시 동기화되며, 비활성화된 계정의 기존 세션은 401로 종료됩니다. USER는 관리자 화면과 계정 관리 API를 사용할 수 없습니다.

## SSO 계약

F-ONE Backend는 권한 검증 후 Dummy의 `POST /api/auth/f-one/login`을 서버 간 호출합니다. 요청 본문은 `{ "employeeNo": "...", "systemId": "DUMMY_EXTERNAL", "menuCode": "API_TEST" }`이며 `X-FONE-Integration-Key` 헤더에는 양쪽 백엔드에만 설정한 동일한 `FONE_SSO_SHARED_SECRET`을 사용합니다. Dummy는 활성 사용자와 메뉴를 확인하고 60초 유효·단회용 handoff code를 반환합니다. F-ONE은 code를 iframe URL fragment(`#code=...`)로 전달하며, Dummy frontend는 fragment를 즉시 제거한 뒤 `POST /api/auth/f-one/consume`으로 code를 교환해 자체 세션을 만듭니다. 사번은 브라우저 URL이나 응답에 포함하지 않습니다. `/api/sso/consume`은 별도의 온보딩 테스트용입니다.

로컬 HTTP 연동 시 F-ONE은 `SPRING_PROFILES_ACTIVE=local`로 실행하고 Dummy backend의 `.env`에 `NODE_ENV=development`, `F_ONE_BACKEND_URL=http://localhost:8080`, `ALLOW_INSECURE_F_ONE_BACKEND_FOR_DEV=true` 및 양쪽에서 일치하는 `FONE_SSO_SHARED_SECRET`을 설정합니다. HTTP는 개발 설정을 켜고 호출 출발지가 loopback 또는 사설 IP(같은 LAN)인 경우에만 허용하며, 운영 및 원격 연결에는 HTTPS를 사용합니다. 설정 변경 후 두 백엔드를 최신 코드로 재시작해야 합니다.

브라우저가 F-ONE API를 다른 origin에서 직접 호출한다면 F-ONE backend의 `CORS_ALLOWED_ORIGINS`에 실제 브라우저 origin을 추가해야 합니다. 예를 들어 로컬 F-ONE과 Dummy 화면을 모두 허용하려면 `CORS_ALLOWED_ORIGINS=http://localhost:3000,http://localhost:3100`을 설정하고 재시작합니다. LAN에서는 실제 접속 호스트와 포트를 사용하세요. 서버 간 SSO 교환 자체에는 브라우저 CORS 설정이 적용되지 않습니다.

F-ONE의 `LOGIN_ID`를 사번으로 사용합니다. Dummy는 전달받은 사번과 동일한 ID의 활성 자체 사용자를 조회한 뒤 로컬 역할로 세션을 생성하며, 외부 시스템 비밀번호나 사용자 인증 정보를 교환하지 않습니다.

F-ONE 관리자 화면에서 아래 로그인 ID를 조회하고, 없는 계정만 USER 역할로 등록합니다. `dummyadmin`도 F-ONE에서는 USER로 두어도 됩니다. 관리자 역할은 F-ONE이 아니라 Dummy 사용자 계정에 저장된 역할(`dummyadmin=ADMIN`)로 결정됩니다. 테스트 계정은 티켓을 발급할 수 있도록 F-ONE에서 ACTIVE 상태여야 합니다.

| 로그인 ID      | F-ONE 상태/역할 | Dummy 상태/역할 | 예상                              |
| -------------- | --------------- | --------------- | --------------------------------- |
| `testuser`     | ACTIVE / USER   | 활성 / USER     | SSO 성공, USER 화면/API 권한      |
| `dummyadmin`   | ACTIVE / USER   | 활성 / ADMIN    | SSO 성공, ADMIN 화면/API 권한     |
| `inactiveuser` | ACTIVE / USER   | 비활성 / USER   | F-ONE 티켓 교환 후 Dummy에서 거부 |
| `fail`         | ACTIVE / USER   | 계정 없음       | F-ONE 티켓 교환 후 Dummy에서 거부 |

각 F-ONE 테스트 사용자가 `DUMMY_EXTERNAL`의 `API_TEST` 메뉴 권한을 신청하고, 관리자가 신청 승인 화면에서 승인해야 합니다. 다른 Dummy 메뉴를 검증할 경우 해당 메뉴 권한도 각각 승인합니다. 계정이 이미 있으면 역할/활성 상태를 무단 변경하지 말고 관리자와 확인한 뒤 테스트에 사용하세요.

F-ONE 브라우저 E2E는 네 계정에 동일하게 설정한 테스트 전용 비밀번호를 `FONE_SSO_TEST_PASSWORD` 환경 변수로 제공하면 실행됩니다. 계정이나 승인 권한이 준비되지 않았거나 변수가 없으면 통합 E2E는 skip 처리합니다. 비밀번호를 소스나 테스트 결과에 기록하지 마세요.

## LAN 테스트

개발 PC의 Wi-Fi IP를 `10.230.243.231`이라고 할 때:

```bash
# backend/.env
HOST=0.0.0.0
NODE_ENV=development
F_ONE_BACKEND_URL=http://localhost:8080
ALLOW_INSECURE_F_ONE_BACKEND_FOR_DEV=true
FRAME_ANCESTORS=http://10.230.243.231:3000

# frontend/.env
VITE_API_BASE_URL=http://10.230.243.231:8090
```

위 backend URL은 F-ONE backend와 Dummy backend가 같은 PC에서 실행되는 경우입니다. 다른 PC의 F-ONE backend에 연결하려면 HTTPS URL을 사용하세요. Vite는 기본적으로 `--host 0.0.0.0`으로 실행되며, Spring Boot는 기존 F-ONE 실행 설정에서 외부 바인딩과 실제 브라우저 origin에 대한 CORS를 별도로 설정해야 합니다. PostgreSQL `5432`는 외부에 열지 않습니다.

## 테스트 제어판

관리자 로그인 후 `/api-test`에서 다음을 제어할 수 있습니다.

- 다음 API 응답 403/500
- 응답 지연
- iframe 허용/차단
- API 호출 결과와 처리 시간

백엔드 API에는 `/api/test-config`, `/api/integration-logs`, `/api/auth/expire`가 있습니다.
