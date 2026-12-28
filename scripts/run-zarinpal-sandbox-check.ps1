param(
    [string]$MerchantId = $env:ZARINPAL_SANDBOX_MERCHANT_ID,
    [string]$CallbackUrl = $env:ZARINPAL_SANDBOX_CALLBACK_URL,
    [long]$AmountIrr = 10000
)
$ErrorActionPreference = "Stop"

if ([string]::IsNullOrWhiteSpace($MerchantId)) {
    throw "BLOCKED: Set ZARINPAL_SANDBOX_MERCHANT_ID (UUID) to run a live ZarinPal sandbox check. Keeping live-payments-enabled=false."
}
if ([string]::IsNullOrWhiteSpace($CallbackUrl) -or -not $CallbackUrl.StartsWith("https://")) {
    throw "BLOCKED: Set an HTTPS ZARINPAL_SANDBOX_CALLBACK_URL matching ZarinPalService.requireHttpsCallbackUrl()."
}

$body = @{
    merchant_id  = $MerchantId
    amount       = $AmountIrr
    callback_url = $CallbackUrl
    description  = "Rasteh Phase 12 sandbox E2E check"
} | ConvertTo-Json

$resp = Invoke-RestMethod -Method Post -Uri "https://sandbox.zarinpal.com/pg/v4/payment/request.json" -ContentType "application/json" -Body $body
$authority = $resp.data.authority
if ([string]::IsNullOrWhiteSpace($authority)) {
    throw "Sandbox request failed: $($resp | ConvertTo-Json -Compress)"
}

Write-Host "SANDBOX_AUTHORITY=$authority"
Write-Host "START_PAY_URL=https://sandbox.zarinpal.com/pg/StartPay/$authority"
Write-Host "NEXT_STEP: Complete test payment in browser, verify callback hits staging with exact amount=$AmountIrr IRR, and confirm replay returns idempotent result."
