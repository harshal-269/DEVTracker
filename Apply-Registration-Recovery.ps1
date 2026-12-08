$ErrorActionPreference = 'Stop'
$files = @(Get-ChildItem (Join-Path $PSScriptRoot 'backend/src/main/java') -Recurse -Filter RegistrationService.java)
if ($files.Count -ne 1) { throw 'Expected exactly one RegistrationService.java; no changes made.' }
$p = $files[0].FullName
$s = [IO.File]::ReadAllText($p)
if ($s.Contains('// DEVTracker 2.3.4 secure resume')) { Write-Host 'Already applied'; exit 0 }
$pattern = 'throw\s+new\s+ConflictException\(\s*"A registration is already pending\. "\s*\+\s*"Complete verification or wait "\s*\+\s*"until the registration expires\."\s*\);'
if ([regex]::Matches($s,$pattern).Count -ne 1) { throw 'Registration source differs from inspected baseline. No changes made.' }
$replacement = @'
// DEVTracker 2.3.4 secure resume
                if (!passwordEncoder.matches(request.password(), pending.getPasswordHash())) {
                    throw new ConflictException("A registration is pending. Use the original password or try again after expiration.");
                }
                if (!otpService.hasAttemptsRemaining(pending.getFailedAttempts())) {
                    throw new BadRequestException("Verification attempt limit reached. Try again after registration expires.");
                }
                return buildChallengeResponse(pending);
'@
$s = [regex]::Replace($s,$pattern,$replacement)
[IO.File]::WriteAllText($p,$s,(New-Object System.Text.UTF8Encoding($false)))
Write-Host 'Registration recovery applied. Existing resend and verification limits preserved.'
