---
name: run-tests
description: Runs unit and integration tests, Angular tests, and optionally also E2E tests.
---

# Run Tests

## When to use this skill
Use this skill when the user needs to run tests.

## How to run tests
1. Use `./scripts/run-ng-tests.py` to run just the Angular frontend tests.
2. Use `mvn test` to run unit and integration tests of the Quarkus backend, as well as the Angular frontend tests.
3. Use `PLAYWRIGHT_HTML_OPEN=never npx playwright test` in the `e2e-tests` directory to run the e2e tests. Never build/package the app or start the server for this — the user ensures a server is already running on port 8900; leave `BASE_URL` unset so Playwright skips `webServer` startup. If nothing is listening, ask the user to start it.

