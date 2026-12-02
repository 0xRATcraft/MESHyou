# План зависимостей и сборки Mesh Expressive KMP

## 1. Общий стек (`commonMain`)

| Слой | Было (Android) | Стало (KMP / Compose Multiplatform) |
|---|---|---|
| UI | Jetpack Compose + Material 3 | Compose Multiplatform 1.7.3 + Material 3 |
| Сеть | Retrofit 2 + OkHttp 4 + Gson | Ktor Client 3.0.3 + `kotlinx.serialization` 1.7.3 |
| Даты | `java.time` / `SimpleDateFormat` / `Calendar` | `kotlinx-datetime` 0.6.1 |
| Картинки / GIF | Coil 2 (`io.coil-kt`) | Coil 3 (`coil-compose` + `coil-network-ktor3`) |
| Настройки | `SharedPreferences` | `multiplatform-settings` 1.2.0 + `expect/actual` |
| Навигация / VM | `navigation-compose` + `lifecycle-viewmodel` | `org.jetbrains.androidx.navigation:navigation-compose` + `lifecycle-viewmodel` |

## 2. Платформенные зависимости (`expect/actual`)

### iOS (iPhone, `.ipa` для AltStore / SideStore)
- **HTTP-клиент**: `ktor-client-darwin` (`NSURLSession`).
- **Хранилище токенов**: iOS Keychain (`Security.framework` через Kotlin/Native cinterop).
- **WebView (OAuth, рефреш токена, тесты МЭШ)**: `WKWebView` внутри Compose `UIKitView` + `WKHTTPCookieStore`.
- **Уведомления и фон**: `UNUserNotificationCenter` + `BGTaskScheduler` (вместо `MarksSyncJobService`).
- **Сборка `.ipa`**: выполняется на macOS (или GitHub Actions `macos-latest`) через `xcodebuild -sdk iphoneos` без платной Apple Developer подписи, затем упаковка `Payload/MeshExpressive.app` в `MeshExpressive.ipa` для установки через AltStore / SideStore.

### Windows (`.exe` / `.msi`)
- **HTTP-клиент**: `ktor-client-cio` (или `ktor-client-okhttp`).
- **Хранилище токенов**: Windows DPAPI / Credential Manager или локальный AES-файл в `%APPDATA%\MeshExpressive`.
- **WebView**: `KCEF` (Chromium Embedded Framework) либо системный браузер + локальный HTTP-сервер перехвата OAuth callback (для обхода тяжелого CEF).
- **Сборка**: на Windows (или GitHub Actions `windows-latest`) через `./gradlew :composeApp:packageExe` / `packageMsi` (требуется WiX Toolset 3).

### macOS (`.dmg` / `.app`)
- **HTTP-клиент**: `ktor-client-cio` (Desktop JVM).
- **Хранилище токенов**: macOS Keychain или файл в `~/Library/Application Support/MeshExpressive`.
- **WebView**: `KCEF` или системный браузер + OAuth callback.
- **Сборка**: на macOS (или GitHub Actions `macos-latest`) через `./gradlew :composeApp:packageDmg`.

### Linux (`.deb` / `.AppImage`)
- **HTTP-клиент**: `ktor-client-cio`.
- **Хранилище токенов**: Secret Service (`libsecret` / KWallet) или файл в `~/.config/mesh-expressive/`.
- **WebView**: `KCEF` или системный браузер + локальный HTTP callback.
- **Сборка**: локально на Linux через `./gradlew :composeApp:packageDeb` или `packageAppImage`.

### Android (`.apk`)
- **HTTP-клиент**: `ktor-client-okhttp`.
- **Хранилище, WebView, фон**: перенос из `mesh_expressive` (`EncryptedSharedPreferences`, `android.webkit.WebView`, `JobService`).

## 3. Порядок переноса оставшихся модулей

1. **Модели и утилиты**: переписать `MeshModels.kt` на `@Serializable`, перенести `DateUtils.kt` на `kotlinx-datetime`, затем перенести `MarkCalculatorEngine.kt` и `ExpressiveMarkPlaque.kt`.
2. **Сеть и авторизация**: переписать `MeshApiService`, `MeshExtendedApi`, `GosuslugiApiService`, `MeshRepository` на `Ktor`.
3. **Платформенный WebView**: сделать `expect @Composable fun PlatformWebView(...)` (`WKWebView` на iOS, `WebView` на Android, `KCEF`/браузер на Desktop).
4. **Экраны**: перенести `DashboardScreen`, `ScheduleScreen`, `MarksScreen`, `AttendanceScreen`, `HomeworkScreen`, `SettingsScreen` и остальные 9 экранов.
5. **CI/CD**: добавить `.github/workflows/build.yml` с матрицей `ubuntu-latest` (Linux + Android), `macos-latest` (iOS `.ipa` + macOS `.dmg`) и `windows-latest` (`.exe`/`.msi`).
