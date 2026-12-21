# Aether Browser (Android & Android TV)

**Aether** — адаптивный приватный веб-браузер на Kotlin и Jetpack Compose для смартфонов, планшетов/складных устройств и **Android TV / Google TV** (единый APK).

## Возможности (RU)

- **Spaces (Рабочие пространства)** — `Личное`, `Работа`, `Медиа`, `Приватный` (в стиле Arc).
- **Адаптивный интерфейс** — нижняя панель и режим одной руки на телефоне, вертикальная боковая панель и **Split View** (две вкладки рядом) на планшетах.
- **TV-режим (Android TV / Google TV)** — Leanback-ярлык, фокусная навигация под пульт ДУ, крупные карточки быстрого доступа, режим киоска и Picture-in-Picture.
- **Aether Shield** — блокировка рекламных и трекерных доменов, HTTPS-Only, защита от fingerprinting (DNT/GPC) и выбор профиля DNS-over-HTTPS.
- **Расширения (JS/CSS Userscripts)** — встроенные `Clean Stream`, `Cosmetic Shield`, `Nocturne Dark`, `Focus Typography` и пользовательские скрипты.
- **E2EE Сейф паролей** — аппаратное шифрование **AES-256-GCM** (Android Keystore), генератор паролей и проверка стойкости.
- **Aether AI** — потоковый ассистент на базе Firebase AI Logic (сводка страниц, перевод, проверка безопасности, чат).
- **Handoff и синхронизация** — вкладки, настройки, закладки, скрипты и зашифрованный сейф через Google Sign-In и Firestore.
- **Производительность** — Memory Saver, энергоэффективный режим, режим чтения и скриншоты.

### Как скачать готовый APK через GitHub Actions

1. Нажмите **GitHub** в AI Studio и создайте репозиторий.
2. Откройте репозиторий на GitHub → дождитесь завершения workflow **Build Aether APK** во вкладке **Actions** (2–4 минуты).
3. Перейдите в **Releases → Aether Nightly Build** (или **Actions → Artifacts**) и скачайте **`Aether-debug.apk`**.
4. Установите APK на телефон, планшет или Android TV.

### Локальная сборка

```bash
chmod +x gradlew
./gradlew :app:assembleDebug
```

Готовый файл: `app/build/outputs/apk/debug/app-debug.apk`.

---

## Features (EN)

**Aether** is a privacy-first adaptive browser built with Kotlin & Jetpack Compose for Android phones, tablets/foldables, and **Android TV / Google TV** (single APK with built-in Leanback mode).

- **Spaces** (`Personal`, `Work`, `Media`, `Private`), vertical sidebar, and **Split View** on wide screens.
- **Android TV / Google TV Mode** with D-pad focus navigation, large tiles, Clean Stream, Kiosk mode, and Picture-in-Picture.
- **Privacy Shield**: ad/tracker request blocking, HTTPS-Only, anti-fingerprinting JS protection, and DoH selector.
- **Extensions**: safe WebView JS/CSS userscripts plus custom scripts.
- **E2EE Password Vault**: hardware-backed **AES-256-GCM** encryption and password generator.
- **Aether AI**: streaming assistant powered by Firebase AI Logic.
- **Cloud Sync & Handoff**: Google Sign-In + Firestore sync.

### Roadmap

- **P0 (Included)**: Adaptive Android + TV APK, Spaces, Split View, Command Palette, Shield, Userscripts, E2EE Vault, AI Assistant, Handoff Sync.
- **P1**: Standalone TV Leanback home-screen recommendation channels.
- **P2**: Cross-platform desktop client (Windows/macOS/Linux) with CMake/GN & Rust networking.
