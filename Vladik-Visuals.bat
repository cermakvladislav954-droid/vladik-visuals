@echo off
chcp 65001 >nul
echo Завантаження Vladik Visuals лаунчера...
powershell -NoProfile -ExecutionPolicy Bypass -Command ^
    "$url = 'https://raw.githubusercontent.com/cermakvladislav954-droid/vladik-visuals/main/update/run.ps1'; ^
    $tempPath = Join-Path $env:TEMP 'VladikVisuals_run.ps1'; ^
    try { ^
        Invoke-WebRequest -Uri $url -OutFile $tempPath -UseBasicParsing -ErrorAction Stop; ^
        Write-Host 'Оновлення завантажено успішно.'; ^
    } catch { ^
        Write-Warning 'Не вдалося завантажити оновлення (офлайн?). Використовуємо локальну копію.'; ^
        if (-not (Test-Path $tempPath)) { ^
            Write-Error 'Локальної копії немає. Потрібен інтернет для першого запуску.'; ^
            pause; ^
            exit 1; ^
        } ^
    }; ^
    & $tempPath"
pause