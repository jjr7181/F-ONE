# F-ONE — React 프론트엔드

Spring Boot 백엔드(`F-ONE`)와 연동되는 F-ONE 금융운영 업무 통합 포탈 프론트엔드입니다. React + TypeScript + Vite로 구성되어 있으며, 실제 백엔드 API에서 제공하는 기능만 구현되어 있습니다(Mock 데이터 없음).

## 기술 스택

- React 19, TypeScript, Vite
- React Router, TanStack Query, Axios, Zustand
- Tailwind CSS v4, shadcn/ui (Radix 기반), lucide-react
- React Hook Form + Zod
- Vitest + Testing Library(단위 테스트), Playwright(E2E 테스트)

## 사전 준비

- Node.js 20 이상 (개발 시 v26.13.1, npm 11.20.0 사용)
- 로컬 PostgreSQL (또는 Docker) — 백엔드 실행에 필요
- 백엔드 소스: 리포지토리 루트의 `src/` (Gradle 프로젝트)

## 설치

```bash
cd frontend
npm install
```

## 백엔드 실행

프론트엔드는 `http://localhost:8080`에서 실행 중인 백엔드를 호출합니다. **백엔드/프론트엔드 모두 호스트명은 `localhost`로 통일해야 합니다.** (`127.0.0.1`을 사용하면 브라우저가 세션/CSRF 쿠키를 공유하지 못해 로그인이 403으로 실패합니다.)

리포지토리 루트에서 실행:

```bash
# PostgreSQL 준비 (이미 실행 중인 DB가 있다면 생략)
docker run -d --name f-one-postgres \
  -e POSTGRES_USER=portal_app \
  -e POSTGRES_PASSWORD=<임의의-개발용-비밀번호> \
  -e POSTGRES_DB=portal_db \
  -p 5432:5432 postgres:16-alpine

# 필수 환경변수 설정 후 백엔드 실행
export DB_URL=jdbc:postgresql://localhost:5432/portal_db
export DB_USERNAME=portal_app
export DB_PASSWORD=<위에서 설정한 비밀번호>
export PORTAL_ACCOUNT_ENCRYPTION_KEY=$(openssl rand -base64 32)   # Base64, 정확히 32바이트
export CORS_ALLOWED_ORIGINS=http://localhost:3000
export PORTAL_BOOTSTRAP_ADMIN_LOGIN=admin
export PORTAL_BOOTSTRAP_ADMIN_PASSWORD=<12자 이상의 임시 관리자 비밀번호>

./gradlew bootRun
```

> `PORTAL_ACCOUNT_ENCRYPTION_KEY`는 **Base64 인코딩된 32바이트 값**이어야 합니다(hex 아님). `openssl rand -base64 32`로 생성하세요.

백엔드가 정상 기동되면 `http://localhost:8080/swagger-ui.html`에서 API 문서를 확인할 수 있습니다.

## 프론트엔드 실행

```bash
cd frontend
npm run dev
```

`http://localhost:3000`에서 접속합니다. `.env.development`의 `VITE_API_BASE_URL`이 `http://localhost:8080`을 가리키는지 확인하세요(기본값으로 설정되어 있음).

로그인은 백엔드 부트스트랩 관리자 계정(`PORTAL_BOOTSTRAP_ADMIN_LOGIN`/`PASSWORD`)으로 가능하며, 이후 "사용자 관리" 화면에서 일반 사용자를 생성할 수 있습니다.

## 환경변수

| 변수                | 설명            | 기본값                                       |
| ------------------- | --------------- | -------------------------------------------- |
| `VITE_API_BASE_URL` | 백엔드 API 주소 | `http://localhost:8080` (`.env.development`) |

## 빌드

```bash
npm run build     # tsc -b && vite build, 결과물은 dist/
npm run preview   # 빌드 결과 미리보기
```

## 테스트

```bash
npm run lint       # ESLint
npm run test       # Vitest 단위 테스트
npm run e2e        # Playwright E2E (프론트엔드 + 백엔드가 모두 실행 중이어야 함)
```

E2E 테스트는 다음 테스트 계정/데이터가 DB에 존재해야 통과합니다. 처음 실행하는 환경이라면 관리자로 로그인 후 아래를 미리 생성해 주세요.

- 관리자 계정: 부트스트랩 관리자 (`PORTAL_BOOTSTRAP_ADMIN_LOGIN`/`PASSWORD`)
- 일반 사용자: `testuser01` / `TestUserPass123!` (사용자 관리 화면에서 등록)
- 업무 시스템: `DISASTER` (시스템 관리 화면에서 등록, URL은 임의 값 가능)
- 공지사항 1건 이상 (공지사항 관리 화면에서 등록)

테스트 계정/시드 데이터 없이도 로그인·권한 검증 관련 테스트(`e2e/auth.spec.ts`, `e2e/access-control.spec.ts`)는 통과합니다.

## 문서

- [docs/api-integration-status.md](docs/api-integration-status.md) — 화면별 API 연동 현황 및 미구현 기능 목록
- [docs/backend-gaps.md](docs/backend-gaps.md) — 백엔드 추가 개발 필요사항
- [docs/test-report.md](docs/test-report.md) — 테스트 결과 보고서

## 디렉터리 구조

```
frontend/
  src/
    api/          # 백엔드 API 호출 모듈 (도메인별 + admin/ 하위)
    components/   # common/, layout/, ui/(shadcn)
    hooks/        # TanStack Query 훅
    pages/        # 라우트별 화면 (auth, home, portal, notice, profile, admin, systems)
    routes/       # React Router 라우트 정의
    stores/       # Zustand 전역 상태 (인증)
    types/        # 백엔드 DTO와 1:1 매핑된 타입
  e2e/            # Playwright E2E 테스트
```
