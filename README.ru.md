# ZenithAnime

<p align="center">
  <a href="README.md"><b>English</b></a> | <a href="README.ru.md"><b>Русский</b></a>
</p>

<p align="center">
  <b>Кроссплатформенный медиаплеер для просмотра аниме на Android, Android TV и Desktop</b><br>
  <i>Kotlin Multiplatform | Compose Multiplatform | libmpv</i>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android%20%7C%20Desktop-3DDC84?style=flat-square&logo=android" alt="Platform" />
  <img src="https://img.shields.io/badge/Engine-libmpv%20%2B%20mpv--android-darkblue?style=flat-square" alt="Engine" />
  <img src="https://img.shields.io/badge/UI-Compose%20Multiplatform%20%2B%20M3-blueviolet?style=flat-square" alt="UI" />
  <img src="https://img.shields.io/badge/Plugins-.zpk%20(QuickJS)-informational?style=flat-square" alt="Plugins" />
</p>

---

## Установка

- **Портал загрузки**: [zenith-anime.pages.dev](https://zenith-anime.pages.dev) — автоматически определяет вашу ОС и архитектуру Android (ABI: `arm64-v8a`, `armeabi-v7a`, `x86_64`, `x86`) и предлагает подходящую сборку.
- **GitHub Releases**: Готовые сборки для Android (`.apk` / `.aab`), Linux (`.deb` / `.rpm`), Windows (`.msi`) и macOS (`.dmg`) доступны на странице [релизов](https://github.com/ineedmypills/ZenithAnime/releases).
- **Arch Linux (AUR)**: Установите готовый пакет [`zenith-anime-bin`](https://aur.archlinux.org/packages/zenith-anime-bin) через любой AUR-хелпер (исходники пакета находятся в [`packaging/aur/zenith-anime-bin/`](packaging/aur/zenith-anime-bin/)):

```bash
yay -S zenith-anime-bin
# или
paru -S zenith-anime-bin
```

---

## Возможности и статус

### Плеер и рендеринг видео
- [x] **Движок MPV**: Аппаратное воспроизведение видео на базе `libmpv` (Desktop) и `mpv-android` (Android)
- [x] **GPU-шейдеры в реальном времени**: ArtCNN (C4F32/C4F16), Anime4K (CNN/GAN), AMD FidelityFX CAS, RAVU Lite и KrigBilateral (4:2:0 в 4:4:4)
- [x] **Постобработка**: Deband (устранение бандинга), 3D CGI Anti-Aliasing и нормализация громкости
- [x] **Пропуск таймкодов**: Автоматический и ручной пропуск опенингов и эндингов через плагины таймкодов
- [x] **Прекэширование потока**: Фоновая буферизация следующей серии во время просмотра текущей
- [x] **Интерполяция кадров (MEMC)**: Режимы MPV Temporal, MVTools Optical Flow и AI RIFE через VapourSynth на Desktop
- [ ] **Предварительный офлайн-апскейл**: Фоновый апскейл скачанных серий заранее, чтобы снизить нагрузку на GPU и расход батареи во время просмотра

### Модульная экосистема источников (`.zpk`)
- [x] **Независимое ядро**: Приложение работает с универсальными медиа-ссылками и не содержит встроенных парсеров сайтов
- [x] **Встроенный каталог плагинов**: Установка, пакетное обновление и подключение пользовательских репозиториев
- [x] **Выбор каталога**: Поддержка переключаемых каталогов метаданных через установленные плагины
- [x] **Онлайн-просмотр из разных источников**: Параллельный поиск озвучек и видеопотоков через установленные модули сообщества
- [x] **Торрент-стриминг**: Последовательная загрузка фрагментов и воспроизведение через встроенный `jlibtorrent`
- [x] **Внешние субтитры**: Интеграция с источниками субтитров через плагины
- [x] **Цепочки Fallback**: Настраиваемый Drag-and-Drop приоритет источников постеров и таймкодов
- [x] **Песочница QuickJS**: Неподписанные пакеты `.zpk` (TypeScript -> JS) выполняются в изолированном пуле `QuickJS` с лимитом памяти 64 МиБ на рантайм, прерыванием зависших скриптов по таймауту и фильтрацией сетевых хостов на уровне Ktor-брокера

### Загрузки и офлайн-режим
- [x] **Менеджер загрузок**: Фоновая очередь скачивания серий и HLS/MP4 потоков
- [x] **Персистентность торрентов**: Сохранение прогресса и состояния fastresume между перезапусками
- [x] **Управление памятью**: Настройка кэша изображений и метаданных, очистка скачанных файлов по тайтлам и сезонам
- [ ] **Экспорт офлайн-апскейла**: Сохранение предварительно обработанных серий в память устройства

### Закладки, история и облако
- [x] **Локальные закладки и история**: База данных AndroidX Room KMP с полнотекстовым поиском SQLite FTS4, Paging 3 и учётом прогресса по сериям
- [x] **Двусторонняя облачная синхронизация**: Резервное копирование и синхронизация через изолированный Google Drive `appDataFolder` (`zenith_backup.bundle.gz`)
- [x] **Мастер импорта закладок**: Пошаговый перенос бэкапов из сторонних приложений с сопоставлением названий
- [x] **Синхронизация с трекерами**: Обмен статусами просмотра с внешними сервисами

### Дизайн и платформы
- [x] **Material 3 Expressive**: Пружинная физика переходов, палитры на основе постеров (`MaterialKolor`), системные цвета Android 12+ (Monet) и размытие Haze 2.0
- [x] **Единая кодовая база**: Общий UI на Compose Multiplatform, навигация (Decompose), MVI-состояние (MVIKotlin) и DI (`kotlin-inject`) для Android и Desktop (Linux, Windows, macOS)
- [x] **Управление на Desktop**: Палитра команд (`Ctrl+K` / `Ctrl+P`), список горячих клавиш (`Ctrl+/` / `F1`), полноэкранный режим (`F11`) и системная интеграция MPRIS/SMTC/Now Playing
- [x] **Чистый старт**: Мастер первоначальной настройки без предустановленных плагинов
- [x] **Android TV и Leanback**: Фокус-рамки для D-Pad, каналы рекомендаций Android TV Home, MediaSession и Picture-in-Picture

---

## Архитектура

- `:app`: Точка входа для Android, `MediaSession`, PiP и интеграция с Android TV
- `:desktopApp`: Точка входа для Desktop JVM (Linux Wayland/X11, Windows, macOS), рендерер `libmpv` для Skiko и семантические UI-тесты
- `:core:domain`: Чистые модели домена, интерфейсы репозиториев и типизированные ошибки `Either<DomainError, T>`
- `:core:data`: База данных AndroidX Room KMP, настройки DataStore, Ktor-клиенты, пул `QuickJS`, `jlibtorrent` и синхронизация с Google Drive
- `:core:di`: Compile-time DI (`kotlin-inject` + KSP)
- `:core:ui`: Общие компоненты Compose Multiplatform, токены Material 3, GLSL-шейдеры и строковые ресурсы
- `:navigation`: Общая навигация Decompose и маршрутизация deep-link
- `:feature:*`: `home`, `search`, `bookmarks`, `details`, `player`, `settings`, `onboarding`

Подробные спецификации находятся в каталоге [`docs/`](docs/):
- [`docs/architecture.md`](docs/architecture.md)
- [`docs/testing.md`](docs/testing.md)
- [`docs/control-protocol.md`](docs/control-protocol.md)

---

## Сборка и запуск

### Требования
- JDK 21
- Android SDK (для сборки `:app`)
- Установленный `libmpv` в системе (для воспроизведения на Desktop)

### Основные команды

```bash
# Сборка отладочного APK для Android
./gradlew :app:assembleDebug

# Запуск десктопной версии
./gradlew :desktopApp:run

# Запуск unit-тестов
./gradlew test

# Проверка архитектурных правил и статики
./gradlew check
```

## Лицензия

Проект распространяется под лицензией [MIT](LICENSE).
