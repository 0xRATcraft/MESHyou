# AGENTS.md — MESHyou

Руководство для агентов и разработчиков, работающих с этим репозиторием.

## Что это

MESHyou («МЭШyou») — Kotlin Multiplatform + Compose Multiplatform приложение
«Дневник МЭШ Expressive» (`ru.ratcraft.meshyou`). Один общий UI и бизнес-логика
собираются под четыре платформы:

| Платформа | Source set | Формат артефакта |
|-----------|-----------|------------------|
| Android   | `composeApp/src/androidMain` | APK (debug/release) |
| iOS       | `composeApp/src/iosMain` + `iosApp/` (XcodeGen) | unsigned IPA |
| Windows   | `composeApp/src/desktopMain` | MSI / EXE |
| Linux     | `composeApp/src/desktopMain` | DEB / AppImage |
| macOS     | `composeApp/src/desktopMain` | DMG |

## Стек

- Kotlin `2.1.0`, Compose Multiplatform `1.7.3`, AGP `8.7.3`, Gradle wrapper.
- Ktor `3.0.3` (OkHttp на Android/desktop, Darwin на iOS), kotlinx.serialization,
  kotlinx.datetime, multiplatform-settings, Coil 3.
- Версии зависимостей — только в `gradle/libs.versions.toml`. Не хардкодь версии
  в `build.gradle.kts`.

## Структура

```
composeApp/
  src/commonMain/kotlin/ru/mesh/expressive/   # общий UI + логика (основное место правок)
    App.kt                                     # корневой Composable, навигация, вкладки
    data/{ai,local,model,remote,repository}/   # сеть, модели, репозитории
    feature/cdz/                               # ЦДЗ (решатель заданий)
    ui/{components,screens,theme,widgets}/     # Compose UI
    ui/viewmodel/MeshMainViewModel.kt          # главный стейт-холдер
    util/                                      # чистые утилиты (переносимы в commonMain)
  src/androidMain/                             # Android-only: MainActivity, Glance-виджеты,
                                               #   уведомления, FileProvider, AppIcon
  src/desktopMain/                             # JVM entry point (Main.kt) + desktop actuals
  src/iosMain/                                 # MainViewController + iOS actuals
iosApp/                                        # Swift-обёртка, project.yml для XcodeGen
```

## Архитектура и правила

- **UI-слой**: Compose-экраны в `ui/screens`, переиспользуемые компоненты в
  `ui/components`. Экраны не ходят в сеть напрямую — только через `MeshMainViewModel`
  и репозитории.
- **Data-слой**: `data/repository/*` — Single Source of Truth. `data/remote/*` —
  обёртки над API (Ktor). Модели — `data/model/*`, только `@Serializable` data-классы.
- **Платформенная граница**: всё, что требует `Context`, `Intent`, `Activity`,
  `AppWidgetManager`, `UIViewController` — через `expect`/`actual`:
  - `expect` объявляется в `commonMain` (`Platform*.kt`),
  - реализация в `androidMain` / `desktopMain` / `iosMain` (`Platform*.android.kt` и т.д.).
  - У каждой `expect`-функции ОБЯЗАТЕЛЬНЫ actual во всех трёх таргетах, иначе
    не соберётся desktop/ios.
- Только Android: home-screen виджеты (Glance), уведомления об оценках, смена
  иконки приложения, скачивание файлов через FileProvider. Точки входа в общий UI —
  `SettingsWidgetsTab` / настройки уведомлений с пустой заглушкой на других платформах.
- Общие ресурсы (шрифты) — `composeApp/src/commonMain/composeResources/`,
  доступ через `Res.font.*`. Android-only ресурсы — `composeApp/src/androidMain/res/`.

## Сборка локально

```bash
# Android (debug)
./gradlew :composeApp:assembleDebug

# Desktop (текущая ОС)
./gradlew :composeApp:run

# Desktop-пакет (Windows)
./gradlew :composeApp:packageMsi      # или packageExe
# Desktop-пакет (macOS)
./gradlew :composeApp:packageDmg

# Desktop-пакет (Linux)
./gradlew :composeApp:packageDeb :composeApp:packageAppImage

# iOS framework (на macOS)
./gradlew :composeApp:linkDebugFrameworkIosArm64

# Только компиляция (быстрая проверка без упаковки)
./gradlew :composeApp:compileDebugKotlinAndroid :composeApp:compileKotlinDesktop
```

Требования: JDK 17 (для jpackage — JDK 17+ с jpackage), Android SDK (compileSdk 34),
macOS 14+ с Xcode 15+ для iOS/macOS-сборок. На Windows для MSI нужен WiX Toolset.

## CI / GitHub Actions

`.github/workflows/build-all.yml` — единый автобилд:

- **Триггеры**: push тега `v*` (сборка + публикация в GitHub Release),
  `workflow_dispatch` (ручной запуск; `publish=true` — тоже в релиз),
  pull_request (только сборка, без публикации).
- **4 job'а**: `android` (ubuntu), `ios` (macos-15-intel, unsigned IPA),
  `desktop-windows` (windows-latest, MSI+EXE), `desktop-macos` (macos-15, DMG).
- Каждый job загружает артефакт через `actions/upload-artifact`.
- Job `release` (needs всех четырёх) собирает скачанные артефакты и через
  `GH_TOKEN=${{ secrets.GITHUB_TOKEN }}` создаёт/дополняет Release для тега.
- **Секретов не требуется**: iOS-архив не подписывается (ad-hoc/unsigned IPA
  не устанавливается на устройство без переподписи), Windows/MSI не подписываются.
  Подпись для App Store / неисключённый Windows — отдельная задача с секретами.

### Как выпустить релиз

```bash
git tag v2.9.7 && git push origin v2.9.7
```

Тег → все 4 сборки → GH Release с APK, IPA, MSI, EXE, DMG и SHA256.

## Правила для агентов

1. Правки в `commonMain`, если только код не требует платформенного API.
2. Версию приложения (`versionName`, `versionCode`, `packageVersion`) поднимай в
   `composeApp/build.gradle.kts` — из неё берётся имя файлов в CI.
3. Не ломай desktop/ios при правке Android-кода: всегда проверяй
   `:composeApp:compileKotlinDesktop` и `:composeApp:compileKotlinIosArm64` (на macOS)
   после изменений в `expect`/`actual`.
4. Не добавляй секреты и `.env` в репозиторий.
5. Кодировка всех `.kt` — UTF-8. Не вставляй mojibake (кракозябры) в русские строки.
6. Формат имён файлов: `PascalCase.kt` для классов/экранов, `camelCase` для
   функций внутри файлов.
