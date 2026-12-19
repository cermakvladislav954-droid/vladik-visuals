param([string]$Nickname)

# Vladik Visuals Launcher - PowerShell Script
# Завантажує та запускає Minecraft з модом Vladik Visuals через PortableMC

$ErrorActionPreference = 'Stop'

# ========== КОНФІГУРАЦІЯ ==========
$REPO_OWNER = 'cermakvladislav954-droid'
$REPO_NAME = 'vladik-visuals'
$GRADLE_PROPS_URL = 'https://raw.githubusercontent.com/$REPO_OWNER/$REPO_NAME/main/gradle.properties'
$MOD_TAG_PREFIX = 'mod-v'
$PORTABLEMC_REPO = 'theorzr/portablemc'
$APPDATA_DIR = Join-Path $env:APPDATA 'VladikVisuals'
$MAIN_DIR = Join-Path $APPDATA_DIR 'main'
$MC_DIR = Join-Path $APPDATA_DIR 'game'
$MODS_DIR = Join-Path $MC_DIR 'mods'
$PORTABLEMC_DIR = Join-Path $APPDATA_DIR 'PortableMC'
$NICKNAME_FILE = Join-Path $APPDATA_DIR 'nickname.txt'
$MOD_VERSION_FILE = Join-Path $APPDATA_DIR 'mod_version.txt'
$FABRIC_API_VERSION_FILE = Join-Path $APPDATA_DIR 'fabric_api_version.txt'
$GRADLE_PROPS_CACHE = Join-Path $APPDATA_DIR 'gradle.properties'

# ========== КОЛЬОРИ ДЛЯ ВИВОДУ ==========
function Write-Info { param([string]$msg) Write-Host "ℹ  $msg" -ForegroundColor Cyan }
function Write-Success { param([string]$msg) Write-Host "✔  $msg" -ForegroundColor Green }
function Write-Warning { param([string]$msg) Write-Host "⚠  $msg" -ForegroundColor Yellow }
function Write-ErrorMsg { param([string]$msg) Write-Host "✖  $msg" -ForegroundColor Red }
function Write-Step { param([string]$msg) Write-Host "\n=== $msg ===" -ForegroundColor Magenta }

# ========== ДОПОМІЖНІ ФУНКЦІЇ ==========
function Invoke-WebRequestSafe {
    param([string]$Uri, [string]$OutFile, [int]$TimeoutSec = 30)
    try {
        Invoke-WebRequest -Uri $Uri -OutFile $OutFile -UseBasicParsing -TimeoutSec $TimeoutSec -ErrorAction Stop
        return $true
    } catch {
        Write-Warning "Не вдалося завантажити: $Uri"
        Write-Warning "Помилка: $($_.Exception.Message)"
        return $false
    }
}

function Get-GitHubLatestRelease {
    param([string]$Repo, [string]$TagPrefix = '')
    $apiUrl = "https://api.github.com/repos/$Repo/releases"
    try {
        $releases = Invoke-RestMethod -Uri $apiUrl -Method Get -Headers @{Accept = 'application/vnd.github+json'} -ErrorAction Stop
        if ($TagPrefix) {
            $releases = $releases | Where-Object { $_.tag_name -like "$TagPrefix*" }
        }
        return $releases | Select-Object -First 1
    } catch {
        Write-ErrorMsg "Помилка отримання релізів з GitHub: $($_.Exception.Message)"
        return $null
    }
}

function Get-ModrinthVersion {
    param([string]$ProjectId, [string]$GameVersion, [string]$Loader = 'fabric')
    $gameVersionsParam = [uri]::EscapeDataString('["' + $GameVersion + '"]')
    $loadersParam = [uri]::EscapeDataString('["' + $Loader + '"]')
    $url = "https://api.modrinth.com/v2/project/$ProjectId/version?game_versions=$gameVersionsParam&loaders=$loadersParam"
    Write-Info "Modrinth API URL: $url"
    try {
        $versions = Invoke-RestMethod -Uri $url -Method Get -Headers @{Accept = 'application/json'} -ErrorAction Stop
        $filtered = $versions | Where-Object { $_.game_versions -contains $GameVersion }
        return $filtered | Select-Object -First 1
    } catch {
        Write-ErrorMsg "Помилка отримання версії з Modrinth: $($_.Exception.Message)"
        return $null
    }
}

function Read-GradleProperties {
    param([string]$Path)
    $props = @{}
    if (Test-Path $Path) {
        Get-Content $Path | ForEach-Object {
            if ($_ -match '^([^#=]+)=(.*)$') {
                $props[$matches[1].Trim()] = $matches[2].Trim()
            }
        }
    }
    return $props
}

function Ensure-Directory {
    param([string]$Path)
    if (-not (Test-Path $Path)) {
        New-Item -ItemType Directory -Path $Path -Force | Out-Null
    }
}

function Get-Nickname {
    if (Test-Path $NICKNAME_FILE) {
        $saved = Get-Content $NICKNAME_FILE -Raw
        if ($saved -and $saved.Trim()) {
            return $saved.Trim()
        }
    }
    return $null
}

function Save-Nickname {
    param([string]$Nickname)
    Set-Content -Path $NICKNAME_FILE -Value $Nickname -Encoding UTF8
}

# ========== ГОЛОВНА ЛОГІКА ==========
try {
    Write-Step 'Vladik Visuals Launcher'
    Write-Info "Репозиторій: $REPO_OWNER/$REPO_NAME"

    Ensure-Directory $APPDATA_DIR

    # 1. Читаємо gradle.properties
    Write-Step 'Читання конфігурації мода'
    $gradleProps = $null
    $scriptDir = $PSScriptRoot
    $repoRoot = Split-Path $scriptDir -Parent
    $localGradleProps = Join-Path $repoRoot 'gradle.properties'
    if (Test-Path $localGradleProps) {
        $gradleProps = Read-GradleProperties -Path $localGradleProps
        Copy-Item $localGradleProps $GRADLE_PROPS_CACHE -Force
        Write-Success 'gradle.properties прочитано локально'
    } elseif (Invoke-WebRequestSafe -Uri $GRADLE_PROPS_URL -OutFile $GRADLE_PROPS_CACHE) {
        $gradleProps = Read-GradleProperties -Path $GRADLE_PROPS_CACHE
        Write-Success 'gradle.properties завантажено з GitHub'
    } elseif (Test-Path $GRADLE_PROPS_CACHE) {
        $gradleProps = Read-GradleProperties -Path $GRADLE_PROPS_CACHE
        Write-Warning 'Використовується кешований gradle.properties (офлайн)'
    } else {
        throw 'Не вдалося отримати gradle.properties'
    }

    $MC_VERSION = $gradleProps['minecraft_version']
    $LOADER_VERSION = $gradleProps['loader_version']
    $FABRIC_API_VERSION = $gradleProps['fabric_api_version']
    $MOD_VERSION = $gradleProps['version']

    if (-not $MC_VERSION -or -not $LOADER_VERSION -or -not $FABRIC_API_VERSION) {
        throw 'В gradle.properties відсутні необхідні властивості'
    }

    Write-Info "Minecraft: $MC_VERSION"
    Write-Info "Fabric Loader: $LOADER_VERSION"
    Write-Info "Fabric API: $FABRIC_API_VERSION"
    Write-Info "Версія мода: $MOD_VERSION"

    # 2. Створюємо папки
    Write-Step 'Підготовка директорій'
    Ensure-Directory $MAIN_DIR
    Ensure-Directory $MC_DIR
    Ensure-Directory $MODS_DIR
    Ensure-Directory $PORTABLEMC_DIR
    Write-Success "Директорії готові: $APPDATA_DIR"

    # 3. PortableMC
    Write-Step 'PortableMC'
    $portablemcExe = Join-Path $PORTABLEMC_DIR 'portablemc.exe'

    if (-not (Test-Path $portablemcExe)) {
        Write-Info 'Завантаження PortableMC...'
        $pmcRelease = Get-GitHubLatestRelease -Repo $PORTABLEMC_REPO
        if (-not $pmcRelease) { throw 'Не вдалося отримати реліз PortableMC' }

        $asset = $pmcRelease.assets | Where-Object { $_.name -match 'windows-x86_64.*\.zip$' -and $_.name -notmatch '\.sig$' } | Select-Object -First 1
        if (-not $asset) { throw 'Не знайдено Windows x64 asset для PortableMC' }

        Write-Info "Знайдено: $($asset.name) ($([math]::Round($asset.size/1MB, 1)) MB)"
        $downloadUrl = $asset.browser_download_url
        $destFile = Join-Path $PORTABLEMC_DIR $asset.name

        if (Invoke-WebRequestSafe -Uri $downloadUrl -OutFile $destFile -TimeoutSec 120) {
            Write-Success "PortableMC архів завантажено: $destFile"
            Write-Info 'Розпаковка...'
            Expand-Archive -Path $destFile -DestinationPath $PORTABLEMC_DIR -Force
            Remove-Item $destFile

            if (-not (Test-Path $portablemcExe)) {
                $foundExe = Get-ChildItem $PORTABLEMC_DIR -Recurse -Filter 'portablemc.exe' | Select-Object -First 1
                if ($foundExe) {
                    Move-Item $foundExe.FullName $portablemcExe -Force
                }
            }
        } else {
            throw 'Не вдалося завантажити PortableMC'
        }
    }

    if (Test-Path $portablemcExe) {
        $PMC_CMD = "& '$portablemcExe'"
        Write-Info 'Використовуємо portablemc.exe'
    } else {
        throw 'PortableMC executable не знайдено'
    }

    Write-Info 'Перевірка PortableMC...'
    try {
        $testOutput = Invoke-Expression "$PMC_CMD --version 2>&1"
        Write-Success "PortableMC працює: $($testOutput.Trim())"
    } catch {
        Write-Warning 'Не вдалося перевірити версію, але спробуємо запустити'
    }

    # 4. Реліз мода
    Write-Step 'Пошук останньої версії мода'
    $modRelease = Get-GitHubLatestRelease -Repo "$REPO_OWNER/$REPO_NAME" -TagPrefix $MOD_TAG_PREFIX
    if (-not $modRelease) {
        Write-Warning "Не знайдено реліз мода з тегом $MOD_TAG_PREFIX* - пропускаємо завантаження мода"
    } else {
        Write-Info "Знайдено реліз: $($modRelease.tag_name)"
        $modAsset = $modRelease.assets | Where-Object {
            $_.name -match '\.jar$' -and $_.name -notmatch '-sources\.jar$|-dev\.jar$'
        } | Select-Object -First 1
        if (-not $modAsset) { throw 'Не знайдено основний .jar у релізі мода' }

        $modJarName = $modAsset.name
        $modJarUrl = $modAsset.browser_download_url
        $modJarPath = Join-Path $MODS_DIR $modJarName

        $needModUpdate = $true
        if (Test-Path $MOD_VERSION_FILE) {
            $savedTag = Get-Content $MOD_VERSION_FILE -Raw
            if ($savedTag.Trim() -eq $modRelease.tag_name) {
                $needModUpdate = $false
                Write-Info "Мод актуальний: $($modRelease.tag_name)"
            }
        }

        if ($needModUpdate) {
            Write-Info "Завантаження мода: $modJarName"
            Get-ChildItem $MODS_DIR -Filter 'vladik-visuals-*.jar' | Remove-Item -Force -ErrorAction SilentlyContinue
            if (Invoke-WebRequestSafe -Uri $modJarUrl -OutFile $modJarPath -TimeoutSec 60) {
                Set-Content -Path $MOD_VERSION_FILE -Value $modRelease.tag_name -Encoding UTF8
                Write-Success "Мод оновлено до $($modRelease.tag_name)"
            } else {
                throw 'Не вдалося завантажити мод'
            }
        }
    }

    # 5. Fabric API
    Write-Step 'Fabric API'
    $fabricApiProjectId = 'P7dR8mSH'
    $fabricApiVersionInfo = Get-ModrinthVersion -ProjectId $fabricApiProjectId -GameVersion $MC_VERSION -Loader 'fabric'
    if (-not $fabricApiVersionInfo) {
        throw "Не вдалося знайти Fabric API для Minecraft $MC_VERSION"
    }

    $fabricApiFile = $fabricApiVersionInfo.files | Where-Object { $_.filename -match '\.jar$' -and $_.filename -notmatch '-sources\.jar$|-dev\.jar$' } | Select-Object -First 1
    if (-not $fabricApiFile) { throw 'Не знайдено файл Fabric API' }

    $fabricApiJarName = $fabricApiFile.filename
    $fabricApiJarUrl = $fabricApiFile.url
    $fabricApiJarPath = Join-Path $MODS_DIR $fabricApiJarName

    $needFabricUpdate = $true
    if (Test-Path $FABRIC_API_VERSION_FILE) {
        $savedVersion = Get-Content $FABRIC_API_VERSION_FILE -Raw
        if ($savedVersion.Trim() -eq $fabricApiVersionInfo.version_number) {
            $needFabricUpdate = $false
            Write-Info "Fabric API актуальний: $($fabricApiVersionInfo.version_number)"
        }
    }

    if ($needFabricUpdate) {
        Write-Info "Завантаження Fabric API: $fabricApiJarName"
        Get-ChildItem $MODS_DIR -Filter 'fabric-api-*.jar' | Remove-Item -Force -ErrorAction SilentlyContinue
        if (Invoke-WebRequestSafe -Uri $fabricApiJarUrl -OutFile $fabricApiJarPath -TimeoutSec 60) {
            Set-Content -Path $FABRIC_API_VERSION_FILE -Value $fabricApiVersionInfo.version_number -Encoding UTF8
            Write-Success "Fabric API оновлено до $($fabricApiVersionInfo.version_number)"
        } else {
            throw 'Не вдалося завантажити Fabric API'
        }
    }

    # 6. Нікнейм (підтримка параметра -Nickname або $env:VLADIK_NICKNAME для CI)
    Write-Step 'Налаштування профілю'
    if (-not $Nickname) {
        $Nickname = $env:VLADIK_NICKNAME
    }
    if (-not $Nickname) {
        $Nickname = Get-Nickname
    }
    
    if (-not $Nickname) {
        Write-Host "\nВведіть ваш нікнейм для гри (буде збережено для наступних запусків):" -ForegroundColor Yellow -NoNewline
        $Nickname = Read-Host
        while (-not $Nickname.Trim()) {
            Write-Warning 'Нікнейм не може бути порожнім!'
            Write-Host "Введіть нікнейм:" -ForegroundColor Yellow -NoNewline
            $Nickname = Read-Host
        }
        Save-Nickname $Nickname
        Write-Success "Нікнейм збережено: $Nickname"
    } else {
        Write-Info "Використовується нікнейм: $Nickname"
        if (-not (Test-Path $NICKNAME_FILE)) {
            Save-Nickname $Nickname
        }
    }

    # 7. Запуск гри
    Write-Step 'Запуск Minecraft'
    Write-Info "Версія: $MC_VERSION | Fabric Loader: $LOADER_VERSION"
    Write-Info "Main dir: $MAIN_DIR"
    Write-Info "Game dir: $MC_DIR"
    Write-Info "Mods dir: $MODS_DIR"
    Write-Info "Нікнейм: $Nickname"

    $fabricVersionArg = 'fabric:' + $MC_VERSION + ':' + $LOADER_VERSION
    $pmcArgs = @(
        'start', $fabricVersionArg
        '--username', $Nickname
        '--main-dir', $MAIN_DIR
        '--mc-dir', $MC_DIR
    )

    $cmdLine = $PMC_CMD + ' ' + ($pmcArgs -join ' ')
    Write-Info "Команда: $cmdLine"
    Write-Host "\nЗапуск гри... (це може зайняти деякий час при першому запуску)" -ForegroundColor Green

    $exitCode = 0
    try {
        Invoke-Expression $cmdLine
    } catch {
        $exitCode = 1
        Write-ErrorMsg "Помилка запуску гри: $($_.Exception.Message)"
    }

    if ($exitCode -ne 0) {
        Write-ErrorMsg "Гра завершилася з кодом $exitCode"
    } else {
        Write-Success 'Гра завершена успішно'
    }

} catch {
    Write-ErrorMsg "Критична помилка: $($_.Exception.Message)"
    $exitCode = 1
}

Write-Host "\nНатисніть Enter для виходу..." -ForegroundColor Gray
pause
exit $exitCode
