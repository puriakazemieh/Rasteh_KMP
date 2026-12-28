param(
    [string]$AlertmanagerUrl = $env:ALERTMANAGER_URL,
    [string]$Environment = "staging"
)
$ErrorActionPreference = "Stop"

if ([string]::IsNullOrWhiteSpace($AlertmanagerUrl)) {
    throw "BLOCKED: Provide -AlertmanagerUrl or set ALERTMANAGER_URL (never fake on-call alert delivery)."
}

$now = (Get-Date).ToUniversalTime().ToString("yyyy-MM-ddTHH:mm:ssZ")
$ends = (Get-Date).ToUniversalTime().AddMinutes(5).ToString("yyyy-MM-ddTHH:mm:ssZ")
$payload = @(
    @{
        labels = @{
            alertname = "RastehOnCallSmokeTest"
            severity  = "warning"
            env       = $Environment
            phase     = "14"
        }
        annotations = @{
            summary = "Synthetic Phase 14 on-call delivery verification alert"
        }
        startsAt = $now
        endsAt   = $ends
    }
) | ConvertTo-Json -Depth 5

$endpoint = "$($AlertmanagerUrl.TrimEnd('/'))/api/v2/alerts"
Write-Host "Sending smoke alert to $endpoint ..."
Invoke-RestMethod -Method Post -Uri $endpoint -ContentType "application/json" -Body $payload
Write-Host "SUBMITTED: Confirm human receipt in Slack/Telegram/SMS/PagerDuty on-call channel and record timestamp in RELEASE_READINESS.md."
