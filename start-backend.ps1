$ErrorActionPreference = "Stop"

$toolsRoot = Join-Path $env:USERPROFILE ".dev-tools"
if (Test-Path $toolsRoot) {
    $jdk = Get-ChildItem -Path $toolsRoot -Directory -Filter "jdk-17*" -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($jdk) {
        $env:JAVA_HOME = $jdk.FullName
        $env:PATH = "$($jdk.FullName)\bin;$env:PATH"
    }
    $mvnDir = Get-ChildItem -Path $toolsRoot -Directory -Filter "apache-maven-*" -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($mvnDir) {
        $env:PATH = "$($mvnDir.FullName)\bin;$env:PATH"
    }
}

if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    Write-Host "Java 17+ is not installed or not on PATH." -ForegroundColor Red
    Write-Host "Install with: winget install --id EclipseAdoptium.Temurin.17.JDK --source winget" -ForegroundColor Yellow
    exit 1
}

if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {
    Write-Host "Maven (mvn) is not installed or not on PATH." -ForegroundColor Red
    exit 1
}

$existing = Get-CimInstance Win32_Process -Filter "name='java.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match "EmailSystemApplication|Email-Sending-System\\backend" }
if ($existing) {
    Write-Host "Stopping existing backend instance to release H2 database lock..." -ForegroundColor Yellow
    $existing | ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
    Start-Sleep -Seconds 2
}

Set-Location "$PSScriptRoot\backend"
Write-Host "Using Java: $((Get-Command java).Source)" -ForegroundColor DarkGray
Write-Host "Starting Spring Boot backend on http://localhost:8080 ..." -ForegroundColor Cyan
mvn spring-boot:run
