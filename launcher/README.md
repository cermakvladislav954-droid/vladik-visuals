# 🌈 Vladik Visuals Launcher

Неоновий лаунчер для мода **Vladik Visuals** з автооновленням, менеджером ніків та красивим UI.

## ✨ Особливості

- 🎨 **Неоновий дизайн** — анімації, glow-ефекти, плавні переходи
- 👤 **Менеджер ніків** — синхронізація з `alts.json` мода (не конфліктує!)
- 🔄 **Автооновлення** — перевірка GitHub Releases при запуску
- ☕ **Вибір Java** — автовизначення або ручне вказання java.exe
- 💾 **Налаштування пам'яті** — слайдер для виділення RAM
- 🚀 **Запуск одним кліком** — автоматичне формування classpath
- 📦 **Bootstrap інсталер** — маленький `.exe` що качає останню версію

---

## 📋 Вимоги

- **Windows 10/11** (x64)
- **Java 17+** (автовизначення або ручне вказання)
- **Minecraft 1.21.1** з **Fabric Loader**
- Мод **Vladik Visuals** у папці `mods/`

---

## 🛠 Розробка (Dev Setup)

### 1. Встановіть залежності

```bash
# Node.js 20+
# Rust (stable)
# Tauri CLI
cargo install tauri-cli
```

### 2. Клонуйте та встановіть

```bash
cd launcher
npm install
```

### 3. Запуск в dev режимі

```bash
npm run tauri:dev
```

### 4. Білд

```bash
npm run tauri:build
```

Готовий інсталер буде в `src-tauri/target/release/bundle/`

---

## 🚀 Створення релізу (GitHub Actions)

### 1. Налаштування репозиторію

Додайте в **Settings → Secrets and variables → Actions** такі секрети:

| Secret | Опис |
|--------|------|
| `TAURI_PRIVATE_KEY` | Приватний ключ для підпису оновлень (`tauri signer generate -w`) |
| `TAURI_KEY_PASSWORD` | Пароль від ключа (якщо є) |
| `SCOOP_TOKEN` | (Опційно) Токен для оновлення Scoop bucket |

### 2. Створіть тег для релізу

```bash
# Версія лаунчера (окремо від версії мода)
git tag launcher-v1.0.0
git push origin launcher-v1.0.0
```

### 3. Або запустіть вручну

GitHub Actions → **Build & Release Launcher** → **Run workflow** → вкажіть версію (напр. `1.0.1`)

### 4. Що відбувається автоматично:

1. Білдиться під **Windows / Linux / macOS**
2. Створюються інсталери (MSI, AppImage, DMG)
3. Генерується `latest.json` для Tauri Updater
4. Публікується **GitHub Release** з артефактами
5. (Опційно) Оновлюється Scoop manifest

---

## 🔑 Налаштування автооновлення (Tauri Updater)

### 1. Згенеруйте ключі

```bash
cargo install tauri-cli
tauri signer generate -w
```

Це створить:
- `~/.tauri/key.pem` — приватний (додайте в GitHub Secrets як `TAURI_PRIVATE_KEY`)
- `~/.tauri/key.pub` — публічний (вже в `tauri.conf.json`)

### 2. Налаштуйте `tauri.conf.json`

```json
{
  "plugins": {
    "updater": {
      "pubkey": "dW50cnVzdGVkIGNvbW1lbnQ6IG1pbmlzaWduIHB1YmxpYyBrZXk6I...",
      "endpoints": [
        "https://github.com/cermakvladislav954-droid/vladik-visuals/releases/latest/download/latest.json"
      ],
      "dialog": true,
      "active": true
    }
  }
}
```

### 3. Формат `latest.json` (генерується CI)

```json
{
  "version": "1.0.1",
  "notes": "See GitHub release page for changelog",
  "pub_date": "2026-12-13T12:00:00Z",
  "platforms": {
    "windows-x64": {
      "signature": "base64_signature",
      "url": "https://github.com/.../vladik-visuals-launcher-windows-x64.msi"
    }
  }
}
```

---

## 👤 Синхронізація ніків з модом

Лаунчер читає/пише в **той самий файл**, що й мод:

```
%APPDATA%\.minecraft\config\vladikvisuals\alts.json
```

### Як це працює:

| Дія | В моді | В лаунчері |
|-----|--------|------------|
| Додати нік | ✅ | ✅ (пише в alts.json) |
| Активувати нік | ✅ (при старті гри) | ✅ (ставить activeAlt) |
| Видалити нік | ✅ | ✅ |
| Змінити нік в грі | ✅ (AltManager.loginOffline) | ✅ (оновлює файл) |

**Важливо:** Лаунчер **не інжектується в гру** — він лише керує конфігом. Мод при старті сам читає `activeAlt` і логіниться офлайн.

---

## 📁 Структура проєкту

```
launcher/
├── src/                    # React + TypeScript frontend
│   ├── components/
│   │   ├── ui/             # Button, Input, Tabs, Toast
│   │   ├── AltManager.tsx  # Менеджер ніків
│   │   ├── LaunchButton.tsx# Запуск Minecraft
│   │   ├── Settings.tsx    # Налаштування
│   │   └── VersionInfo.tsx # Версія + перевірка оновлень
│   ├── App.tsx             # Головний компонент
│   ├── main.tsx            # Entry point
│   └── index.css           # Tailwind + неонова тема
├── src-tauri/              # Rust backend
│   ├── src/
│   │   ├── main.rs         # Tauri commands
│   │   ├── alt_manager.rs  # Робота з alts.json
│   │   ├── config.rs       # Налаштування лаунчера
│   │   ├── minecraft.rs    # Детекція середовища + запуск
│   │   └── system.rs       # Системні утиліти
│   ├── Cargo.toml
│   └── tauri.conf.json
├── installer/
│   └── setup.iss           # Inno Setup скрипт (MSI)
├── bootstrap/
│   └── main.go             # Малий інсталер-завантажувач
├── .github/workflows/
│   └── build.yml           # CI/CD
├── package.json
├── tailwind.config.js
├── vite.config.ts
└── README.md
```

---

## 🎨 Кастомізація теми

Кольори в `tailwind.config.js` → `theme.extend.colors.neon`:

```js
neon: {
  bg: '#0a0a0f',        // Фон
  card: '#11111a',      // Картки
  border: '#1e1e2e',    // Бордюри
  primary: '#00ffc8',   // Основний неон (циан)
  secondary: '#ff006e', // Небезпечні дії (рожевий)
  accent: '#ffbe0b',    // Попередження (жовтий)
  purple: '#bc8cff',    // Акцент (фіолетовий)
  text: '#e8e8f0',      // Текст
  muted: '#6b6b7b',     // Приглушений
}
```

Шрифти (Google Fonts):
- **Space Grotesk** — UI
- **JetBrains Mono** — моноширинний (ніки, версії, логи)

---

## 🐛 Вирішення проблем

### Java не знайдена
1. Settings → Java Runtime → "Обрати java.exe"
2. Або встановіть Java 17+ в систему (в PATH)

### Мод не визначається
1. Переконайтесь що `.jar` в `%APPDATA%\.minecraft\mods\`
2. Назва файлу має містити "vladik" або "visuals"
3. Натисніть "Перевірити знову" на вкладці Запуск

### Не оновлюється
1. Перевірте інтернет
2. Settings → Behavior → "Автоматично перевіряти оновлення"
3. Кнопка "Перевірити" в хедері

### Лаунчер не стартує
```bash
# Запустіть з консолі для логів
vladik-visuals-launcher.exe --console
```

---

## 📦 Розповсюдження

### Варіант 1: GitHub Releases (рекомендовано)
Користувачі качають `.msi` з релізів. Автооновлення працює з коробки.

### Варіант 2: Bootstrap Installer (main.go)
Маленький `setup.exe` (~500 KB) що качає останній MSI:
```bash
# Білд bootstrap
cd bootstrap
go build -ldflags="-s -w -H=windowsgui" -o ../output/setup.exe main.go
```

### Варіант 3: Scoop / Winget
Додайте manifest в свій bucket:
```json
{
  "version": "1.0.0",
  "url": "https://github.com/.../vladik-visuals-launcher-windows-x64.msi",
  "hash": "sha256:...",
  "installer": { "script": "msiexec /i $file /qn" }
}
```

---

## 📝 Ліцензія

MIT License — вільне використання, модифікація, розповсюдження.

---

## 🤝 Підтримка

- **GitHub Issues** — баги та пропозиції
- **Discord** — спільнота (посилання в репозиторії)
- **Email** — для бізнесу

---

> Зроблено з ❤️ для спільноти Vladik Visuals