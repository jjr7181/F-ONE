# 메뉴 메타데이터 연동 규격

## Endpoint

포탈은 등록된 시스템의 기본 URL에 `/api/portal/menus`를 붙여 전체 메뉴 스냅샷을 조회합니다.

```http
GET /api/portal/menus
Accept: application/json
X-Portal-API-Key: portal-sync-prod
X-Portal-Timestamp: 1793600000
X-Portal-Nonce: <base64url-random-value>
X-Portal-Signature: <lowercase-hex-hmac>
```

`X-Portal-API-Key`는 비밀값이 아닌 키 식별자입니다. 실제 공유 비밀키는 하위 시스템과 포탈에 각각 안전하게 설정합니다. 포탈 관리자는 `PUT /api/v1/systems/{systemId}/integration-credentials`로 키 식별자와 비밀키를 등록하거나 교체할 수 있습니다. 비밀키는 암호화 저장되며 조회 응답에 포함되지 않습니다.
공유 비밀키는 최소 32 UTF-8 바이트여야 합니다.

## HMAC 서명

- 알고리즘: HMAC-SHA-256
- 타임스탬프: Unix epoch 초 단위. 하위 시스템은 현재 시각과의 차이가 60초를 넘는 요청을 거부합니다.
- nonce: 요청마다 새로 생성한 임의 값. 하위 시스템은 키 식별자별로 재사용을 거부하고 최소 120초 동안 사용 이력을 보관합니다.
- 본문: GET 요청은 빈 바이트 배열입니다.
- 요청 대상: raw path와 query string을 연결한 값입니다.
- 해시·서명 인코딩: 소문자 hexadecimal

서명 대상 문자열은 UTF-8 인코딩하며, 아래 각 항목을 줄바꿈(`\n`) 하나로 연결합니다. 마지막 항목 뒤에는 줄바꿈을 붙이지 않습니다.

```text
HTTP_METHOD
RAW_PATH_AND_QUERY
API_KEY_ID
UNIX_TIMESTAMP_SECONDS
NONCE
LOWERCASE_HEX_SHA256_OF_BODY
```

예를 들어 본문이 없는 요청은 마지막 값으로 빈 바이트의 SHA-256 해시(`e3b0c442...b855`)를 사용합니다. 서명은 공유 비밀키의 UTF-8 바이트로 위 문자열의 HMAC-SHA-256을 계산한 뒤 소문자 hexadecimal로 표현합니다. 모든 호출은 HTTPS를 사용해야 합니다.

## 응답 스키마

```json
{
  "systemId": "DISASTER",
  "version": 1,
  "menus": [
    {
      "menuCode": "TRAINING_LIST",
      "parentCode": null,
      "menuName": "훈련 현황",
      "menuUrl": "/embed/training/list",
      "sortOrder": 1,
      "useYn": "Y"
    }
  ]
}
```

- 응답은 해당 시스템의 **전체 메뉴 스냅샷**이어야 합니다.
- `menuCode`는 시스템 내에서 안정적이고 고유해야 합니다. 이름이나 URL이 바뀌어도 코드는 유지합니다.
- `parentCode`는 같은 스냅샷에 존재하는 메뉴 코드여야 하고, 부모 관계는 순환할 수 없습니다.
- `menuUrl`은 `/`로 시작하는 포탈 임베디드 화면 기준 상대 경로입니다. 외부 절대 URL, `..` 경로, fragment는 허용되지 않습니다.
- `useYn`은 `Y` 또는 `N`이며, `version`은 1 이상의 메타데이터 형식 버전입니다.

## 동기화 동작

관리자는 `POST /api/v1/systems/{systemId}/menu-syncs`로 즉시 동기화를 실행하고, 같은 리소스의 GET API로 실행 결과와 오류 요약을 확인할 수 있습니다. 이 API의 응답 envelope가 성공이어도 `data.status`가 `FAILED`일 수 있으므로 동기화 상태를 확인해야 합니다. 전체 메뉴는 `GET /api/v1/menus`, 특정 시스템 메뉴는 `GET /api/v1/systems/{systemId}/menus`로 조회합니다. 활성화된 시스템은 기본값으로 매시간 자동 동기화됩니다.

포탈은 원격 응답을 먼저 검증한 다음 하나의 DB 트랜잭션으로 원본 메뉴와 포탈 표시 레코드를 반영합니다. 새 메뉴는 추가하고 변경된 원본 메타데이터는 갱신하며, 성공한 전체 스냅샷에서 빠진 메뉴와 `useYn: "N"` 메뉴는 물리 삭제하지 않고 비활성화합니다. 포탈 표시 오버라이드 레코드는 동기화 시 덮어쓰지 않습니다. 호출·인증·스키마 검증 또는 DB 반영이 실패하면 해당 스냅샷 변경은 커밋되지 않습니다.

동기화 결과의 오류 메시지는 민감한 인증값이나 원격 응답 본문을 포함하지 않습니다.
