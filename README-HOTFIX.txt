DEVTracker v2.3.2 — production email hotfix
Extract into D:\DEVTracker, replacing EmailService.java only.
Keep existing Gmail SMTP variables (the current application still requires them).
Render: SPRING_PROFILES_ACTIVE=prod, BREVO_API_KEY, BREVO_SENDER_EMAIL,
BREVO_SENDER_NAME=DEVTracker, MANAGEMENT_HEALTH_MAIL_ENABLED=false.
Set all before deploying. Missing Brevo configuration fails startup in prod.
Local profile continues SMTP; no Brevo credentials needed locally.
Compile in IntelliJ backend terminal: .\mvnw.cmd clean compile
Test local registration before pushing. Test production with a new email.
Brevo HTTP 401/403: check key, sender approval, API access and IP restrictions.
HTTP 429: check quota. API acceptance does not guarantee inbox delivery.
No automatic retries to avoid duplicate OTP emails. No secrets in logs or ZIP.
Full Maven compile and live delivery not tested here.
