DEVTracker 2.3.8 authentication hotfix
Extract into D:\DEVTracker and replace files. No migration or environment changes.
Compile backend and lint/build frontend before deployment.
Test existing Google/GitHub accounts, existing email account linking, invalid OTP, repeat OAuth within 60 seconds, logout and login.
Existing OTP limits retained. An active same-identity challenge within cooldown is reused; no extra email is sent.
Full builds and live tests not run in patch environment.
