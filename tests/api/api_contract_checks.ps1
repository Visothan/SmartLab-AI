# Standalone API Gateway Security & Contract Smoke Checks
param(
    [string]$GatewayUrl = "http://localhost:8090",
    [string]$AuthHealthUrl = "http://localhost:8081/actuator/health",
    [string]$BusinessHealthUrl = "http://localhost:8082/actuator/health"
)

$ErrorActionPreference = "Stop"
$ProgressPreference = "SilentlyContinue"

Write-Output "=== SmartLab AI API Contract & Health Checks ==="

# 1. Health endpoints
foreach ($url in @("$GatewayUrl/actuator/health", $AuthHealthUrl, $BusinessHealthUrl)) {
    $res = Invoke-RestMethod -Uri $url -Method Get -TimeoutSec 5
    if ($res.status -ne "UP") { throw "Service not UP at $url" }
    Write-Output "[PASS] Health UP: $url"
}

# 2. Public telemetry & CORS header
$tel = Invoke-WebRequest -UseBasicParsing -Uri "$GatewayUrl/api/business/dashboard/public/telemetry" -Headers @{ Origin = "http://localhost:5173" }
if ($tel.StatusCode -ne 200) { throw "Public telemetry failed" }
if ($tel.Headers['Access-Control-Allow-Origin'] -ne "http://localhost:5173") { throw "Missing expected CORS origin header" }
Write-Output "[PASS] Public Telemetry HTTP 200 + CORS"

# 3. Protected endpoint without JWT -> 401
$got401 = $false
try { Invoke-RestMethod -Uri "$GatewayUrl/api/business/bookings/my-bookings" -Method Get | Out-Null } catch { if ([int]$_.Exception.Response.StatusCode -eq 401) { $got401 = $true } }
if (-not $got401) { throw "Expected 401 on missing JWT" }
Write-Output "[PASS] Protected route rejects missing JWT (401)"

# 4. Tampered JWT -> 401
$gotTampered401 = $false
try { Invoke-RestMethod -Uri "$GatewayUrl/api/business/bookings/my-bookings" -Headers @{ Authorization = "Bearer tampered.jwt.token" } | Out-Null } catch { if ([int]$_.Exception.Response.StatusCode -eq 401) { $gotTampered401 = $true } }
if (-not $gotTampered401) { throw "Expected 401 on tampered JWT" }
Write-Output "[PASS] Gateway rejects tampered JWT (401)"

# 5. Student accessing cross-department EEE equipment or Admin API -> 403
$stu = Invoke-RestMethod -Uri "$GatewayUrl/api/auth/login" -Method Post -ContentType "application/json" -Body '{"email":"student@smartlab.com","password":"student123"}'
$stuH = @{ Authorization = "Bearer $($stu.data.token)" }
$got403Admin = $false
try { Invoke-RestMethod -Uri "$GatewayUrl/api/business/students/all" -Headers $stuH | Out-Null } catch { if ([int]$_.Exception.Response.StatusCode -eq 403) { $got403Admin = $true } }
if (-not $got403Admin) { throw "Expected 403 for Student accessing Admin endpoint" }
Write-Output "[PASS] Role isolation Student -> Admin rejected (403)"

Write-Output "=== ALL API CONTRACT CHECKS PASSED ==="
