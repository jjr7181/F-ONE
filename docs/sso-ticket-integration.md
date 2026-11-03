# SSO 티켓 연동 규격

## 흐름

1. 로그인된 포탈 사용자가 `POST /api/v1/sso/tickets`로 `systemId`, `menuCode`를 전달합니다. 포탈은 계정 활성 상태, 시스템/메뉴 노출 여부, 활성 메뉴 권한, 하위 시스템 계정 매핑을 확인합니다.
2. 발급된 60초 유효 단회용 티켓을 브라우저가 대상 시스템으로 전달합니다. 티켓을 URL query, 로그, 분석 도구에 넣지 마십시오. 가능하면 URL fragment로 전달한 뒤 대상 화면에서 fragment를 즉시 제거하고, 대상 시스템의 자체 백엔드로 전달합니다.
3. 대상 시스템 백엔드는 포탈의 `POST /api/v1/sso/tickets/exchange`를 호출하고, 시스템별 API key와 공유 비밀키로 HMAC 요청을 서명합니다.
4. 포탈은 서명, 시각, nonce, 티켓 만료/사용 여부, 현재의 사용자·시스템·메뉴 권한을 다시 확인한 후 티켓을 원자적으로 소비합니다. 성공 응답에는 등록된 하위 시스템 로그인 ID와 해당 시스템용 비밀값이 포함됩니다. 대상 시스템은 이를 즉시 자체 세션 생성에 사용하고 기록하거나 로그에 남기지 마십시오.

티켓 원문은 발급 응답에만 포함되며 DB에는 SHA-256 해시만 저장됩니다. 티켓은 다른 시스템에서 교환할 수 없으며, 성공적으로 교환된 티켓은 다시 사용할 수 없습니다. 교환은 HTTPS 서버 간 호출이어야 합니다.

## 티켓 발급

로그인 세션과 CSRF 토큰을 사용하는 브라우저 요청입니다.

```http
POST /api/v1/sso/tickets
Content-Type: application/json
X-XSRF-TOKEN: <csrf-token>
Cookie: JSESSIONID=<session-id>
```

```json
{
  "systemId": "DISASTER",
  "menuCode": "TRAINING_LIST"
}
```

응답의 `ticket`은 base64url 인코딩 32바이트 난수입니다. 포탈은 발급 시점과 교환 시점 모두 권한과 활성 상태를 검증합니다. 권한이 회수되거나 계정/시스템/메뉴가 비활성화되면 티켓 교환이 거부됩니다.

## 티켓 교환

대상 시스템 백엔드가 아래 본문으로 포탈을 호출합니다.

```http
POST /api/v1/sso/tickets/exchange
Content-Type: application/json
X-Portal-API-Key: <system-specific-key-id>
X-Portal-Timestamp: <unix-epoch-seconds>
X-Portal-Nonce: <new-base64url-random-value>
X-Portal-Signature: <lowercase-hex-hmac>
```

```json
{
  "systemId": "DISASTER",
  "ticket": "<43-character-ticket>"
}
```

API key ID와 공유 비밀키는 시스템별로 포탈 관리자 화면/API에서 설정합니다. 비밀키는 최소 32 UTF-8 바이트여야 합니다. `X-Portal-Timestamp`는 포탈 현재 시각과 60초 이내여야 합니다. 요청마다 새로운 base64url nonce를 사용하고, nonce는 시스템별로 한 번만 사용할 수 있습니다.

### 서명 계산

메뉴 메타데이터 호출과 동일하게 HMAC-SHA-256을 사용합니다. 서명 대상 문자열은 UTF-8로 인코딩하며 항목 사이에 `\n`을 넣고 마지막에 추가 개행은 두지 않습니다.

```text
POST
/api/v1/sso/tickets/exchange
<API_KEY_ID>
<UNIX_TIMESTAMP_SECONDS>
<NONCE>
<LOWERCASE_HEX_SHA256_OF_CANONICAL_BODY>
```

교환 본문 해시에는 전송 JSON의 공백/속성 배치가 아니라 다음 정규화 문자열의 SHA-256을 사용합니다.

```text
<systemId>
<ticket>
```

여기서 두 값 사이에는 UTF-8 줄바꿈(`\n`) 하나만 있으며 마지막 개행은 없습니다. 예를 들어 Java에서 본문 해시 입력 바이트는 `systemId + "\n" + ticket`의 UTF-8 바이트입니다. 서명은 공유 비밀키의 UTF-8 바이트로 계산한 HMAC-SHA-256의 소문자 hex입니다. 포탈은 정규화 요청의 nonce 해시를 성공한 교환 이력과 함께 저장해 재사용을 거부합니다.

성공 응답의 `data.externalSecret`은 해당 사용자와 대상 시스템에 설정된 비밀값입니다. TLS를 사용하고 응답 본문을 기록하지 마십시오. 이 값은 대상 시스템 내 사용자 로그인 세션을 생성하는 용도로만 사용해야 합니다.

## 운영 메모

- DB 마이그레이션 `V5`는 티켓과 감사 이력 테이블을, `V6`는 서명 요청 nonce 재사용 방지 테이블을 추가합니다.
- 티켓 원문은 서버 로그, 프록시 로그, URL query, referrer, 분석 도구에 남기지 마십시오.
- 로그인 ID/비밀값 응답과 티켓 교환 본문을 애플리케이션 로그에서 마스킹하거나 제외하십시오.
- HMAC 검증을 통과한 nonce 해시는 티켓 교환 결과와 무관하게 별도 트랜잭션으로 보존되어, 같은 시스템에서 재사용할 수 없습니다. nonce 기록과 티켓 감사 이력은 운영 보존 정책에 따라 함께 관리하십시오.
