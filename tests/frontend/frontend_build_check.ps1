# Frontend Production Build & Secret Hygiene Check
$ErrorActionPreference = "Stop"

$frontendDir = Join-Path (Split-Path -Parent (Split-Path -Parent $PSScriptRoot)) "frontend"
Push-Location $frontendDir
try {
    npm.cmd run build
    if ($LASTEXITCODE -ne 0) { throw "Vite production build failed" }

    if (-not (Test-Path ".\dist\index.html")) {
        throw "dist/index.html was not produced"
    }

    $matches = Get-ChildItem -Path ".\src" -Recurse -File | Select-String -Pattern "GEMINI_API_KEY|AIzaSy|JWT_SECRET|MAIL_PASSWORD|student123|admin123"
    if ($matches) {
        $matches | Format-Table Path, LineNumber, Line
        throw "Sensitive literal found in frontend/src!"
    }

    Write-Output "[PASS] Frontend Vite build succeeded cleanly and zero secret literals detected."
} finally {
    Pop-Location
}
