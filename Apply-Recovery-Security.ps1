$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$base = Join-Path $root 'backend/src/main/java/com/devtrack/backend'
$security = Join-Path $base 'config/SecurityConfig.java'
$filter = Join-Path $base 'security/AuthRateLimitFilter.java'
$s = [IO.File]::ReadAllText($security)
$f = [IO.File]::ReadAllText($filter)
$anchor = '"/api/auth/logout"'
$anchor2 = 'case "/api/auth/login" -> 10;'
if (!$s.Contains('"/api/auth/forgot-password"')) {
 if ([regex]::Matches($s,[regex]::Escape($anchor)).Count -ne 1) { throw 'SecurityConfig differs from inspected baseline. Stop and review.' }
 $s = $s.Replace($anchor, ($anchor + ",`n                                " + '"/api/auth/forgot-password", "/api/auth/resend-reset-otp", "/api/auth/verify-reset-otp", "/api/auth/reset-password"'))
}
if (!$f.Contains('"/api/auth/forgot-password"')) {
 if ([regex]::Matches($f,[regex]::Escape($anchor2)).Count -ne 1) { throw 'AuthRateLimitFilter differs from inspected baseline. Stop and review.' }
 $f = $f.Replace($anchor2, ($anchor2 + "`n            " + 'case "/api/auth/forgot-password", "/api/auth/resend-reset-otp" -> 5;' + "`n            " + 'case "/api/auth/verify-reset-otp", "/api/auth/reset-password" -> 10;'))
}
$utf8 = New-Object System.Text.UTF8Encoding($false)
[IO.File]::WriteAllText($security,$s,$utf8)
[IO.File]::WriteAllText($filter,$f,$utf8)
Write-Host 'Password recovery security routes updated. CSRF remains enabled.'
