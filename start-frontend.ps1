$ErrorActionPreference = "Stop"

$toolsRoot = Join-Path $env:USERPROFILE ".dev-tools"
if (Test-Path $toolsRoot) {
    $nodeDir = Get-ChildItem -Path $toolsRoot -Directory -Filter "node-*" -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($nodeDir) {
        $env:PATH = "$($nodeDir.FullName);$env:PATH"
    }
}

if (-not (Get-Command node -ErrorAction SilentlyContinue) -or -not (Get-Command npm -ErrorAction SilentlyContinue)) {
    Write-Host "Node.js / npm is not installed or not on PATH." -ForegroundColor Red
    Write-Host "Install with: winget install --id OpenJS.NodeJS.LTS --source winget" -ForegroundColor Yellow
    exit 1
}

Set-Location "$PSScriptRoot\frontend"

if (-not (Test-Path "node_modules")) {
    Write-Host "Installing Angular dependencies..." -ForegroundColor Cyan
    npm install
}

Write-Host "Using Node: $(node -v)" -ForegroundColor DarkGray
Write-Host "Starting Angular frontend on http://localhost:4200 ..." -ForegroundColor Cyan
npm start
