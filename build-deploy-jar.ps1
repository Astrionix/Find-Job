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
    $nodeDir = Get-ChildItem -Path $toolsRoot -Directory -Filter "node-*" -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($nodeDir) {
        $env:PATH = "$($nodeDir.FullName);$env:PATH"
    }
}

$running = Get-CimInstance Win32_Process -Filter "name='java.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match "email-sending-system|EmailSystemApplication|Email-Sending-System" }
if ($running) {
    Write-Host "Stopping running backend/JAR process to release file lock on target JAR..." -ForegroundColor Yellow
    $running | ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
    Start-Sleep -Seconds 2
}

Set-Location "$PSScriptRoot\backend"
Write-Host "Building Angular frontend + Spring Boot executable JAR..." -ForegroundColor Cyan
mvn clean package
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}

$jar = Get-Item "$PSScriptRoot\backend\target\email-sending-system-1.0.0.jar"
Write-Host ""
Write-Host "Deployable JAR ready:" -ForegroundColor Green
Write-Host "  $($jar.FullName) ($([Math]::Round($jar.Length / 1MB, 2)) MB)" -ForegroundColor White
Write-Host ""
Write-Host "Run on server with:" -ForegroundColor Cyan
Write-Host "  java -jar `"$($jar.FullName)`"" -ForegroundColor White
