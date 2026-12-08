# SSO handoff implementation test report

## Automated checks

| Area | Result | Evidence |
|---|---|---|
| F-ONE backend | Passed | `./gradlew test` |
| F-ONE frontend build/typecheck | Passed | `cd frontend && npm run build` |
| F-ONE frontend unit tests | Failed | 100 passed, 7 failed in `SystemIntegrationApplicationPage.test.tsx`; failures expect a missing `기본 URL` label and are unrelated to SSO handoff |
| Dummy backend build | Passed | `cd f-one-dummy-system/backend && npm run build` |
| Dummy backend tests | Passed | 52/52 tests in `npm test` |
| Dummy frontend build | Passed | `cd f-one-dummy-system/frontend && npm run build` |
| Dummy frontend unit tests | No tests found | `npm test` exits successfully with `--passWithNoTests` |
| Dummy handoff browser test | Passed | Playwright handoff consume/navigation test; consume API is mocked |

## Live integration

The full F-ONE browser → F-ONE Backend → Dummy Backend → iframe session flow was **not verified**. The F-ONE frontend was not running at `localhost:3000`, and no authorized F-ONE test credentials or shared integration secret were provided. The running Dummy endpoints returned their expected validation errors for empty unauthenticated requests; that is not evidence of a successful login or session creation.

The following remain unverified against live services:

- F-ONE authorization and employee-number forwarding with a real logged-in user
- shared-secret server-to-server authentication
- Dummy handoff issuance and one-time consumption through the browser
- iframe cookie persistence, refresh, and menu navigation
- live failure cases for revoked access, inactive accounts, expired codes, and service outages
