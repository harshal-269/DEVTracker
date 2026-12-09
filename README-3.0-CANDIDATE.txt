DEVTracker combined release candidate — based on reconstructed v2.6 sources.
Extract into D:\DEVTracker. Back up database and tag current commit first.
V10 adds private profile photo storage; V1–V9 unchanged. No new service or env required.
Photo upload: JPEG/PNG <=2 MB, server decodes bounded dimensions, center crops and re-encodes 256x256 JPEG. Authenticated retrieval; existing external URL remains fallback. Account deletion cascades photo row. No interactive crop or WebP.
Includes sidebar avatar, profile page title, session restoration copy, report active-day summary.
Not implemented: verified email change, provider unlinking, merged PR counts, offline synchronization, immediate JWT revocation, full automated tests. Not a stable final release. No full compile or live test performed.
Backend: .\mvnw.cmd clean compile, then run locally. Frontend: npm run lint and npm run build.
Test two disposable accounts: upload, refresh, logout/login, replace, remove, reject oversized/invalid images, verify account isolation, export and deletion after backup. Verify existing auth and analytics. Do not deploy until checks pass.
Rollback code with git revert; V10 remains in database. Check Flyway compatibility before restarting older backend; do not delete migration history or tables blindly.
