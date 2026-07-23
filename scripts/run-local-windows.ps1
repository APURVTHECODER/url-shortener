# Run-local-windows.ps1
# Automates final local setup and launches frontend + backend on Windows
# Run as a normal user. If you need elevated rights for writing to Program Files, skip that part.

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$repoRoot = (Resolve-Path (Join-Path $scriptDir "..")).Path
$serviceDir = Join-Path $repoRoot "url-shortener-service"
$frontendDir = $repoRoot

Write-Host "Loading .env (if present) and applying settings..." -ForegroundColor Cyan
# read .env file in repo root if exists
$envFile = Join-Path $repoRoot ".env"
if (Test-Path $envFile) {
    Get-Content $envFile | ForEach-Object {
        if ($_ -and -not $_.StartsWith('#')) {
            $parts = $_ -split '=',2
            if ($parts.Count -eq 2) {
                $k = $parts[0].Trim()
                $v = $parts[1].Trim()
                # set environment variable dynamically
                Set-Item -Path "Env:$k" -Value $v
            }
        }
    }
    Write-Host "Applied values from $envFile" -ForegroundColor Green
} else {
    Write-Host "No .env file found at $envFile - proceeding with defaults or existing environment variables" -ForegroundColor Yellow
}

# default values if not set
if (-not $env:DB_USER) { $env:DB_USER = 'root' }
if (-not $env:DB_PASS) { $env:DB_PASS = 'mysql' }
if (-not $env:REDIS_HOST) { $env:REDIS_HOST = 'localhost' }
if (-not $env:REDIS_PORT) { $env:REDIS_PORT = '6379' }

Write-Host "Effective DB user: $($env:DB_USER)" -ForegroundColor Cyan

# Persist for user environment so Spring Boot picks them up in new shells
setx DB_USER $env:DB_USER | Out-Null
setx DB_PASS $env:DB_PASS | Out-Null
setx REDIS_HOST $env:REDIS_HOST | Out-Null
setx REDIS_PORT $env:REDIS_PORT | Out-Null

Write-Host "Environment variables written for current user (reopen shells to pick them up)." -ForegroundColor Green

# Ensure the database exists before starting the backend
$mysqlPath = Get-Command mysql -ErrorAction SilentlyContinue
if (-not $mysqlPath) {
    $mysqlPath = Get-ChildItem 'C:\Program Files\MySQL\**\mysql.exe' -ErrorAction SilentlyContinue | Select-Object -First 1
}
if ($mysqlPath) {
    $mysqlExe = if ($mysqlPath -is [System.Management.Automation.CommandInfo]) { $mysqlPath.Source } else { $mysqlPath.FullName }
    Write-Host "Creating MySQL database 'urlshortener' if needed using $mysqlExe ..." -ForegroundColor Cyan
    & $mysqlExe -u root -pmysql -e "CREATE DATABASE IF NOT EXISTS urlshortener; CREATE USER IF NOT EXISTS 'appuser'@'localhost' IDENTIFIED BY 'apppass'; GRANT ALL PRIVILEGES ON urlshortener.* TO 'appuser'@'localhost'; FLUSH PRIVILEGES;" | Out-Null
    Write-Host "Database check/creation complete." -ForegroundColor Green
} else {
    Write-Host "mysql client not found. Unable to auto-create database. Please ensure MySQL client is installed and in PATH." -ForegroundColor Yellow
}

Write-Host "Starting backend (Spring Boot) in a new PowerShell window..." -ForegroundColor Cyan
if (Test-Path $serviceDir) {
    $backendCmd = "cd '$serviceDir'; mvn spring-boot:run"
    Start-Process -FilePath "powershell.exe" -ArgumentList @('-NoExit','-Command',$backendCmd) -WindowStyle Normal
} else {
    Write-Host "Backend folder not found: $serviceDir" -ForegroundColor Red
}

Write-Host "Starting frontend (Vite) in a new PowerShell window..." -ForegroundColor Cyan
if (Test-Path $frontendDir) {
    $frontendCmd = "cd '$frontendDir'; npm.cmd install; npm.cmd run dev"
    Start-Process -FilePath "powershell.exe" -ArgumentList @('-NoExit','-Command',$frontendCmd) -WindowStyle Normal
} else {
    Write-Host "Frontend folder not found: $frontendDir" -ForegroundColor Red
}

Write-Host "Done. Two new PowerShell windows were opened to run backend and frontend." -ForegroundColor Green
Write-Host "If you changed environment variables or installed services, restart your shell sessions if needed." -ForegroundColor Yellow
