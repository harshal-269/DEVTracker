DEVTracker 2.4 — External contribution analytics (initial release)
Extract into D:\DEVTracker. Based on DEVTracker-Latest plus 2.3.8 and 2.3.8.1 patches.
No migration or new credentials. Existing GITHUB_TOKEN is required for the new endpoint.
GET /api/analytics/github/contributions?days=90 (authenticated; 30,90,365 supported).
Public external repository contributions grouped by GitHub, license metadata, date filters, breakdown chart, 15-minute in-memory cache and up to 24-hour stale fallback. Cache is lost on restart. Invalid token and rate-limit diagnostics apply to this new endpoint; existing analytics endpoints are unchanged. Merged PR counts and verified open-source-only counts are not implemented. No automatic PAT renewal.
Test backend with .\mvnw.cmd clean compile; frontend npm run lint and npm run build. Test public GitHub username, empty data, missing/invalid token, all date filters and existing authentication. GitHub GraphQL live compatibility and full build not verified in generation environment.
