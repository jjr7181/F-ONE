# 백엔드 추가 개발 필요사항 (초기 분석 기록)

이 문서는 초기 프론트엔드 분석 시점의 기록이며 현재 구현 상태를 나타내지 않습니다. 특히 외부 시스템 진입 URL 부족 문제는 `POST /api/v1/sso/handoff` 및 iframe URL 응답으로 해결되었습니다. 현재 상태는 [API 연동 현황](./api-integration-status.md)과 실제 테스트 결과를 확인하세요.

## 1. (가장 중요) 일반 사용자가 외부 시스템 접속 URL을 조회할 수 있는 API

**초기 문제(해결됨)**: 초기에는 사이드바에서 업무 시스템 메뉴를 클릭했을 때 사용할 시스템 URL을 반환하는 API가 없었습니다.

- `GET /api/v1/systems`, `GET /api/v1/systems/{id}` (`SystemView`에 baseUrl/embeddedBaseUrl 포함) → `hasRole('ADMIN')`으로 제한되어 있어 일반 사용자는 403을 받습니다.
- `GET /api/v1/me/menus` (`MenuView`) → `menuUrl`이 상대경로만 제공되고 시스템의 origin 정보가 없습니다.
- 현재는 `POST /api/v1/sso/handoff`가 권한을 검증한 뒤 iframe handoff URL을 반환합니다.

**초기 제안(대체됨)**:

- `GET /api/v1/me/systems` 같은 사용자 범위 엔드포인트를 신설해 `systemId`, `systemName`, `baseUrl`, `embeddedBaseUrl`, 접속 방식(iframe 가능 여부)을 반환하거나,
- `MenuView`에 이미 `menuUrl`이 있으므로 여기에 완전한 URL 또는 시스템의 `embeddedBaseUrl`을 추가로 포함.

이 API가 추가되면 프론트엔드의 `src/pages/systems/SystemViewPage.tsx`를 iframe/새 탭 전환 로직으로 교체할 수 있도록 이미 라우팅 구조(`/systems/:systemId/:menuCode`)를 준비해 두었습니다.

## 2. 메뉴 등록/수정/삭제 및 포탈 표시 오버라이드 편집 API

**문제**: 기획서는 관리자가 메뉴를 직접 등록/수정/삭제하고 순서·상위메뉴를 드래그앤드롭으로 바꿀 수 있어야 한다고 명시하지만, 백엔드에는 메뉴 동기화(외부 시스템에서 가져오기)와 조회 API만 있고 CRUD API가 전혀 없습니다. `PortalMenuEntity`(포탈 표시명/URL/순서/노출 여부 오버라이드)도 동기화 로직 내부에서만 쓰이고 관리자가 직접 수정하는 컨트롤러가 없습니다.

**제안**: `PortalMenuController` 신설 — `PATCH /api/v1/systems/{systemId}/menus/{menuCode}/display` 등으로 `displayName`, `displayUrl`, `sortOrder`, `isVisible`을 관리자가 직접 수정할 수 있도록 지원.

## 3. 접속/운영 이력, 관리자 변경 이력 조회 API

**문제**: 로그인 성공/실패 이력, 시스템별 접속 이력, 관리자 변경 이력을 조회하는 화면에 대응하는 이력 조회 API가 없습니다.

**제안**: `GET /api/v1/admin/audit-logs` 류의 엔드포인트 신설, 또는 최소한 기존 `TB_SSO_TICKET_AUDIT`를 조회하는 관리자 전용 API 추가.

## 4. 포탈 홈 통계 API

**문제**: "자주 사용하는 시스템", "최근 이용 시스템" 등은 이용 이력을 집계해야 하는데 해당 집계 API가 없습니다. (이용 가능 시스템 수·전체 신청 건수는 기존 API로 계산 가능하여 구현했습니다.)

**제안**: 메뉴/시스템 접속 이벤트를 기록하는 테이블과, 사용자별 최근/빈도 집계 API 신설.

## 5. 본인 프로필 수정 및 비밀번호 변경 API

**문제**: 관리자만 사용자 정보를 수정(`PATCH /api/v1/users/{id}`)할 수 있고, 로그인한 본인이 자신의 표시명/이메일/비밀번호를 변경하는 API가 없습니다.

**제안**: `PATCH /api/v1/me` (표시명/이메일), `POST /api/v1/me/password` (현재 비밀번호 확인 후 변경) 신설.

## 6. 사용자 검색 API

**문제**: `GET /api/v1/users`는 `page`/`size`만 지원하고 로그인ID/표시명 검색 파라미터가 없어, 사용자가 많아지면 관리자 화면에서 특정 사용자를 찾기 어렵습니다.

**제안**: `GET /api/v1/users?q=` 형태의 검색 파라미터 추가.

---

아래 항목은 이 문서가 작성된 초기 분석 시점의 메모입니다. 완료 여부나 실제 end-to-end 검증 여부를 나타내지 않으며, 최신 구현 및 검증 상태와 별도로 확인해야 합니다.
