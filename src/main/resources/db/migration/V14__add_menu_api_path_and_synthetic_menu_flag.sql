-- Supports per-system SSO opt-in: SSO 미사용으로 등록된 시스템은 메뉴 API 경로를
-- 신청 시점에 수집하지 않고, SSO 활성화 시점에 관리자가 입력한다.
ALTER TABLE "TB_SYSTEM"
    ADD COLUMN "MENU_API_PATH" VARCHAR(512);

-- 기존에 등록된 시스템은 모두 SSO 사용 시스템이며, 지금까지 메뉴 동기화에 사용해 온
-- 고정 경로를 그대로 사용하도록 명시적으로 채워 둔다.
UPDATE "TB_SYSTEM"
    SET "MENU_API_PATH" = '/api/portal/menus'
    WHERE "MENU_API_PATH" IS NULL;

-- SSO 미사용으로 신청하는 경우 메뉴 API 경로를 입력/테스트하지 않으므로 NOT NULL 제약을 제거한다.
ALTER TABLE "TB_SYSTEM_INTEGRATION_APPLICATION"
    ALTER COLUMN "MENU_API_PATH" DROP NOT NULL;

-- F-ONE이 SSO 미사용 시스템을 위해 자체 생성하는 합성 메뉴를 외부 메뉴 API에서 동기화한
-- 실제 메뉴와 구분하기 위한 플래그.
ALTER TABLE "TB_SYSTEM_MENU"
    ADD COLUMN "IS_SYNTHETIC" BOOLEAN NOT NULL DEFAULT FALSE;
