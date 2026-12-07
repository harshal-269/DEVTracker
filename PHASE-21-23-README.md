# DEVTracker 2.0 — Phase 21–23
Cumulative patch based on Phase 16–20. Back up and extract at D:\DEVTracker. No migration changes or new npm/Maven dependencies. Existing Recharts required.

## Local verification
IntelliJ terminal: cd D:\DEVTracker\backend; .\mvnw.cmd clean compile; restart BackendApplication.
VS Code terminal: cd D:\DEVTracker\frontend; npm run build; npm run lint; npm run dev.
Sign in and visit /dashboard, /dashboard/github, /dashboard/leetcode, /dashboard/roadmap, /dashboard/projects, /dashboard/goals, /dashboard/history, /dashboard/settings. Test existing CRUD and settings, both themes and narrow screens.

## Optional GitHub token
GitHub GraphQL requires authentication. Create a dedicated free GitHub token with minimal public read access, no private repository access, and set GITHUB_TOKEN in backend IntelliJ environment variables (and later Render). Never put it in frontend env or Git. Do not use a broad repo-scope token. Without a token public events still work if GitHub permits requests, calendar is explicitly unavailable. Token support is optional and not yet live verified. GitHub rate limits and free service availability apply.

## New endpoint
GET http://localhost:8080/api/analytics/github/activity
Authorization: Bearer YOUR_ACCESS_TOKEN
No body. Expected 200 ApiResponse with data.status, calendarStatus, eventsStatus, optional days [{date,count}], optional events [{type,date,repository}], fetchedAt. Missing username returns not_connected. Source failures return partial data. Calendar default GitHub period, 7/30/90/365 filters slice returned days. Public events are limited to first 100, not complete commit/push history. Cache 15 minutes per username, bounded 500 entries, serialized misses; not production-scale. Existing profile stats cache unchanged.

## Remaining work
Phase 24 advanced LeetCode, phase 25 streak calculation and LeetCode calendar, phase 26 persistent contribution history/sync, phase 27 combined filters, 28–30 workspace and hardening. No fake values. Full repository not available in this archive; build and live API tests must run locally. Existing security/session issues still need regression tests.
