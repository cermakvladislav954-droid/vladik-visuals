<#
.SYNOPSIS
    Build script for Vladik Visuals Launcher
.DESCRIPTION
    Automates the build process: frontend -> tauri -> installer
.EXAMPLE
    .\build.ps1
    .\build.ps1 -Version "1.0.1" -Sign
#>

param(
    [string]$Version = "1.0.0",
    [switch]$Sign,
    [switch]$SkipFrontend,
    [switch]$SkipInstaller
)

$ErrorActionPreference = "Stop"

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  Vladik Visuals Launcher Build Script" -ForegroundColor Cyan
Write-Host "  Version: $Version" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

# Check prerequisites
Write-Host "`n🔍 Checking prerequisites..." -ForegroundColor Yellow

$checks = @(
    @{Cmd = "node --version"; Name = "Node.js"},
    @{Cmd = "npm --version"; Name = "npm"},
    @{Cmd = "cargo --version"; Name = "Rust/Cargo"},
    @{Cmd = "tauri --version"; Name = "Tauri CLI"}
)

foreach ($check in $checks) {
    try {
        $output = & $check.Cmd 2>$null
        Write-Host "  ✅ $($check.Name): $output" -ForegroundColor Green
    } catch {
        Write-Host "  ❌ $($check.Name) not found!" -ForegroundColor Red
        exit 1
    }
}

# Update version in package.json and tauri.conf.json
Write-Host "`n📝 Updating version to $Version..." -ForegroundColor Yellow

$packageJson = Get-Content package.json -Raw | ConvertFrom-Json
$packageJson.version = $Version
$packageJson | ConvertTo-Json -Depth 10 | Set-Content package.json -Encoding utf8

$tauriConf = Get-Content src-tauri/tauri.conf.json -Raw | ConvertFrom-Json
$tauriConf.version = $Version
$tauriConf | ConvertTo-Json -Depth 10 | Set-Content src-tauri/tauri.conf.json -Encoding utf8

# Update Cargo.toml
$cargoToml = Get-Content src-tauri/Cargo.toml -Raw
$cargoToml = $cargoToml -replace 'version = "[\d.]+"', "version = `"$Version`""
Set-Content src-tauri/Cargo.toml -Value $cargoToml -Encoding utf8

Write-Host "  ✅ Version updated" -ForegroundColor Green

# Build frontend
if (-not $SkipFrontend) {
    Write-Host "`n🎨 Building frontend..." -ForegroundColor Yellow
    npm run build
    Write-Host "  ✅ Frontend built" -ForegroundColor Green
}

# Build Tauri app
Write-Host "`n🦀 Building Tauri app..." -ForegroundColor Yellow
$tauriArgs = @("build")
if ($Sign) { $tauriArgs += "--sign" }
tauri $tauriArgs
Write-Host "  ✅ Tauri app built" -ForegroundColor Green

# Build installer (Inno Setup)
if (-not $SkipInstaller) {
    Write-Host "`n📦 Building installer..." -ForegroundColor Yellow

    if (Get-Command "iscc" -ErrorAction SilentlyContinue) {
        Push-Location installer
        iscc setup.iss
        Pop-Location
        Write-Host "  ✅ Installer built" -ForegroundColor Green
    } else {
        Write-Host "  ⚠️ Inno Setup Compiler (iscc) not found, skipping installer" -ForegroundColor Yellow
    }
}

# Build bootstrap
Write-Host "`n⚡ Building bootstrap installer..." -ForegroundColor Yellow
if (Get-Command "go" -ErrorAction SilentlyContinue) {
    Push-Location bootstrap
    go build -ldflags="-s -w -H=windowsgui" -o ../output/setup_bootstrap.exe main.go
    Pop-Location
    Write-Host "  ✅ Bootstrap built" -ForegroundColor Green
} else {
    Write-Host "  ⚠️ Go not found, skipping bootstrap" -ForegroundColor Yellow
}

Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "  ✅ Build complete!" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "`n📁 Output files:" -ForegroundColor Yellow

$outputFiles = @(
    "src-tauri/target/release/bundle/msi/*.msi",
    "src-tauri/target/release/bundle/nsis/*.exe",
    "output/*.exe"
)

foreach ($pattern in $outputFiles) {
    $files = Get-ChildItem $pattern -ErrorAction SilentlyContinue
    foreach ($file in $files) {
        Write-Host "  - $($file.FullName) ($([math]::Round($file.Length/1MB, 2)) MB)"
    }
}

Write-Host "`n🚀 Ready to release!" -ForegroundColor Cyan