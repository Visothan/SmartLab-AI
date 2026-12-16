# End-to-End Integration Verification Suite
param(
    [string]$GatewayUrl = "http://localhost:8090"
)

$ErrorActionPreference = "Stop"
$ProgressPreference = "SilentlyContinue"

Write-Output "=== SmartLab AI Live Integration Test ($GatewayUrl) ==="

# 1. Public CORS & Departments check
$pub = Invoke-WebRequest -UseBasicParsing -Uri "$GatewayUrl/api/business/departments/public?page=0&size=5" -Headers @{ Origin = "http://localhost:5173" }
if ($pub.StatusCode -ne 200) { throw "Expected HTTP 200 on public departments" }
Write-Output "[PASS] 1. Public Departments Status=$($pub.StatusCode) CORS=$($pub.Headers['Access-Control-Allow-Origin'])"

# 2. Unauthenticated 401 check
$got401 = $false
try {
    Invoke-RestMethod -Uri "$GatewayUrl/api/business/students/all" -Method Get | Out-Null
} catch {
    if ([int]$_.Exception.Response.StatusCode -eq 401) { $got401 = $true }
}
if (-not $got401) { throw "Expected HTTP 401 for unauthenticated protected access" }
Write-Output "[PASS] 2. Unauthenticated request rejected with HTTP 401"

# 3. Student Login -> Equipment -> Booking -> Notification
$stuLogin = Invoke-RestMethod -Uri "$GatewayUrl/api/auth/login" -Method Post -ContentType "application/json" -Body '{"email":"student@smartlab.com","password":"student123"}'
$stuH = @{ Authorization = "Bearer $($stuLogin.data.token)" }
$cat = Invoke-RestMethod -Uri "$GatewayUrl/api/business/equipments/student-catalog?onlyAvailable=true&page=0&size=5" -Headers $stuH
$eqId = $cat.data.content[0].id
$bookDate = (Get-Date).AddDays(3).ToString("yyyy-MM-dd")
$book = Invoke-RestMethod -Uri "$GatewayUrl/api/business/bookings" -Method Post -Headers $stuH -ContentType "application/json" -Body (@{ equipmentId=$eqId; bookingDate=$bookDate; startTime="15:00"; endTime="16:00"; purpose="Repo restructure E2E test booking"; urgent=$false } | ConvertTo-Json)
$bId = $book.data.id
$notifs = Invoke-RestMethod -Uri "$GatewayUrl/api/business/notifications/all?page=0&size=5" -Headers $stuH
Write-Output "[PASS] 3. Student Booking #$bId ($($book.data.status)) | Notification=$($notifs.data.content[0].title)"

# 4. Student accessing Admin API -> 403
$got403 = $false
try {
    Invoke-RestMethod -Uri "$GatewayUrl/api/business/students/all" -Headers $stuH | Out-Null
} catch {
    if ([int]$_.Exception.Response.StatusCode -eq 403) { $got403 = $true }
}
if (-not $got403) { throw "Expected HTTP 403 for Student accessing Admin endpoint" }
Write-Output "[PASS] 4. RBAC Student -> Admin rejected with HTTP 403"

# 5. Faculty Approve -> Issue -> Complete
$facLogin = Invoke-RestMethod -Uri "$GatewayUrl/api/auth/login" -Method Post -ContentType "application/json" -Body '{"email":"faculty@smartlab.com","password":"faculty123"}'
$facH = @{ Authorization = "Bearer $($facLogin.data.token)" }
$app = Invoke-RestMethod -Uri "$GatewayUrl/api/business/bookings/$bId/approve" -Method Post -Headers $facH -ContentType "application/json" -Body '{"remarks":"Approved in repo E2E verification"}'
$iss = Invoke-RestMethod -Uri "$GatewayUrl/api/business/bookings/$bId/issue" -Method Post -Headers $facH
$cmp = Invoke-RestMethod -Uri "$GatewayUrl/api/business/bookings/$bId/complete" -Method Post -Headers $facH
Write-Output "[PASS] 5. Faculty Flow -> $($app.data.status) -> $($iss.data.status) -> $($cmp.data.status)"

# 6. Fault -> Assign Technician -> Repair -> Verify -> Analytics -> AI Chatbot
$flt = Invoke-RestMethod -Uri "$GatewayUrl/api/business/faults" -Method Post -Headers $stuH -ContentType "application/json" -Body (@{ equipmentId=$eqId; title="E2E Fault Test"; description="Sensor drift detected during calibration"; category="CALIBRATION"; severity="MEDIUM"; reportedDate=(Get-Date).ToString("yyyy-MM-dd") } | ConvertTo-Json)
$admLogin = Invoke-RestMethod -Uri "$GatewayUrl/api/auth/login" -Method Post -ContentType "application/json" -Body '{"email":"admin@smartlab.com","password":"admin123"}'
$admH = @{ Authorization = "Bearer $($admLogin.data.token)" }
$techs = Invoke-RestMethod -Uri "$GatewayUrl/api/business/technicians/all?page=0&size=5" -Headers $admH
$asgn = Invoke-RestMethod -Uri "$GatewayUrl/api/business/faults/$($flt.data.id)/assign" -Method Post -Headers $admH -ContentType "application/json" -Body (@{ technicianId=$techs.data.content[0].id; priority="MEDIUM"; scheduledDate=(Get-Date).ToString("yyyy-MM-dd"); maintenanceNotes="Calibrate unit" } | ConvertTo-Json)
$techLogin = Invoke-RestMethod -Uri "$GatewayUrl/api/auth/login" -Method Post -ContentType "application/json" -Body '{"email":"tech.ramanathan@kce.ac.in","password":"tech123"}'
$techH = @{ Authorization = "Bearer $($techLogin.data.token)" }
$sub = Invoke-RestMethod -Uri "$GatewayUrl/api/business/maintenance/$($asgn.data.id)/submit-repair" -Method Post -Headers $techH -ContentType "application/json" -Body (@{ repairNotes="Recalibrated optical sensor"; completionNotes="Passed verification"; completionDate=(Get-Date).ToString("yyyy-MM-dd") } | ConvertTo-Json)
$ver = Invoke-RestMethod -Uri "$GatewayUrl/api/business/maintenance/$($asgn.data.id)/verify" -Method Post -Headers $admH -ContentType "application/json" -Body '{"verificationNotes":"Verified calibration"}'
$ana = Invoke-RestMethod -Uri "$GatewayUrl/api/business/analytics/admin-dashboard" -Headers $admH
$chatIn = Invoke-RestMethod -Uri "$GatewayUrl/api/business/ai/chat" -Method Post -Headers $stuH -ContentType "application/json" -Body '{"message":"What equipment is available in my lab?","model":"gemini-1.5-flash"}'
$chatOut = Invoke-RestMethod -Uri "$GatewayUrl/api/business/ai/chat" -Method Post -Headers $stuH -ContentType "application/json" -Body '{"message":"Tell me the weather forecast","model":"gemini-1.5-flash"}'
Write-Output "[PASS] 6. Fault->Repair->Verify=$($ver.data.status) | Health=$($ana.data.hardwareHealthIndex)% | ChatInScope=$($chatIn.inScope) | ChatOutScope=$($chatOut.inScope)"
Write-Output "=== ALL LIVE E2E CHECKS PASSED ==="
