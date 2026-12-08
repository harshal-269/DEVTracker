DEVTracker 2.3.6 — extract into D:\DEVTracker.
Set GITHUB_CLIENT_ID and GITHUB_CLIENT_SECRET in Render. For local OAuth use a separate app with localhost callback and IntelliJ environment variables. Without local credentials GitHub login will fail locally, but other login methods can start.
Existing auth_provider is VARCHAR(20); no migration required. Existing email accounts are not automatically linked. GitHub access token is not used for analytics.
Compile backend and build/lint frontend before pushing. Test new GitHub account, repeat login, duplicate email rejection, cancellation, Google, email login, onboarding, logout.
