<div align="center">

# MESHyou

**Неофициальный клиент «МЭШ» для Android, iOS, Windows, macOS и Linux**

Один интерфейс и одна логика на Kotlin Multiplatform — дневник, оценки, расписание,
домашние задания и ЦДЗ на всех платформах.

[![Kotlin Multiplatform](https://img.shields.io/badge/Kotlin_Multiplatform-ready-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/docs/multiplatform.html)
[![Compose Multiplatform](https://img.shields.io/badge/Compose_Multiplatform-1.7.3-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![semi-vibecoded](https://img.shields.io/badge/semi--vibecoded-yes-ff69b4?style=for-the-badge)](https://github.com/0xRATcraft/MESHyou)

[![Release](https://img.shields.io/github/v/release/0xRATcraft/MESHyou?include_prereleases&sort=semver&style=flat-square)](https://github.com/0xRATcraft/MESHyou/releases)
[![Stars](https://img.shields.io/github/stars/0xRATcraft/MESHyou?style=flat-square&logo=github)](https://github.com/0xRATcraft/MESHyou/stargazers)
[![Downloads](https://img.shields.io/github/downloads/0xRATcraft/MESHyou/total?style=flat-square&logo=github)](https://github.com/0xRATcraft/MESHyou/releases)
[![Build](https://img.shields.io/github/actions/workflow/status/0xRATcraft/MESHyou/build-all.yml?style=flat-square&label=build)](https://github.com/0xRATcraft/MESHyou/actions/workflows/build-all.yml)
[![License](https://img.shields.io/github/license/0xRATcraft/MESHyou?style=flat-square)](LICENSE)

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](#скачать)
[![iOS](https://img.shields.io/badge/iOS-15%2B-000000?style=flat-square&logo=apple&logoColor=white)](#скачать)
[![Windows](https://img.shields.io/badge/Windows-10%2B-0078D6?style=flat-square&logo=windows&logoColor=white)](#скачать)
[![macOS](https://img.shields.io/badge/macOS-11%2B-000000?style=flat-square&logo=apple&logoColor=white)](#скачать)
[![Linux](https://img.shields.io/badge/Linux-DEB%20%7C%20AppImage-FCC624?style=flat-square&logo=linux&logoColor=black)](#скачать)

</div>

---

## О проекте

**MESHyou** — форк [Mesh Expressive KMP](https://github.com/ametistik1337/mesh_expressive-KMP) с собственным
брендингом, пакетом `ru.ratcraft.meshyou`, исправлениями входа и рядом новых функций.
UI полностью на Compose Multiplatform: один `commonMain` собирается в APK, IPA, MSI/EXE, DMG и DEB/AppImage.

> Приложение неофициальное и не связано с ДИТ Москвы или «МЭШ». Используйте на свой риск.

---

## Возможности

### Учёба
- **Дневник и оценки** — по предметам и по датам, средний балл (обычный и взвешенный), прогноз итоговой.
- **Расписание на неделю** с переключением недель, компактным и подробным видом, кабинетами, заменами и учителями.
- **Редактирование расписания**: правится один день недели, а затем тот же набор уроков можно
  применить **на N недель вперёд** (1–52) — только для этого дня недели. Правки хранятся локально и переживают перезапуск.
- **Домашние задания** со сроками, вложениями и отметкой выполнения.
- **Посещаемость**, пропуски и уважительные причины, календарь учебных периодов и каникул.
- **Экзамены**, зачётная книжка, студенческий билет с QR.

### Оценки и аттестация
- Калькулятор оценок и «что нужно для пятёрки».
- **Правила аттестации**: настраивается, сколько оценок нужно за модуль при N уроках в неделю
  (по умолчанию 1 урок → 3, 3 урока → 5, 6+ → 8). Диапазоны уроков и число оценок редактируются.
  В карточке предмета видно подсказку «нужно N (K ур./нед)».

### ЦДЗ и ИИ
- **Решатель ЦДЗ** с разными типами заданий (выбор, соответствие, ввод, таблицы, сетка).
- **AI-ассистент** с настраиваемым эндпоинтом и стримингом ответов.

### Профиль и активности
- Портфолио, достижения, кружки и внеурочная деятельность.
- Питание и баланс, события МЭШ, рейтинг класса, подарки и звёзды (геймификация).
- «Москвёнок», олимпиады и диагностики.

### Внешний вид
- Material 3 и **Liquid Glass** — «жидкое стекло» в духе iOS: полупрозрачные карточки,
  блик и светлая кромка. Переключатель: **Настройки → Вид → Стиль интерфейса**.
- Темы (светлая/тёмная/системная, AMOLED), акцентные палитры, обои с блюром,
  прозрачность карточек, набор шрифтов и масштаб текста.

### Платформа
- **Android**: home-screen виджеты (расписание, оценки, ДЗ, карусель, обратный отсчёт),
  уведомления об оценках, смена иконки приложения, автообновление APK из релизов.
- **Вход**: mos.ru / ЕСИА / регионы РФ, QR-вход, встроенное окно входа и возврат из браузера по deep link.
- Регионы: Москва, Подмосковье, Калуга, Дагестан и другие — переключение в настройках.

---

## Скачать

Готовые сборки — в [**Releases**](https://github.com/0xRATcraft/MESHyou/releases/latest).
Каждый релиз собирается автоматически из тега.

| Платформа | Файл | Установка |
|---|---|---|
| **Android** | `MESHyou-<версия>-android.apk` | Разрешить установку из неизвестных источников и открыть APK |
| **Windows** | `MESHyou-<версия>-msi.msi` / `-exe.exe` / `-windows.zip` | MSI/EXE — установщик, ZIP — портативная версия |
| **macOS** | `MESHyou-<версия>-macos.dmg` | Открыть DMG, перетащить в Applications; сборка не подписана |
| **Linux** | `MESHyou-<версия>-linux.deb` / `-linux.AppImage` | `sudo dpkg -i *.deb` или `chmod +x *.AppImage && ./MESHyou-*.AppImage` |
| **iOS** | `MESHyou-<версия>-ios.ipa` | **Unsigned IPA** — нужна переподпись (AltStore/Sideloadly/свой сертификат) |

Рядом с каждым файлом лежит `.sha256` — контрольная сумма.

> Windows, macOS и Linux сборки не подписаны: при первом запуске система может показать предупреждение.
> iOS-IPA не устанавливается «как есть» — Apple требует подпись.

---

## Собрать самому

### Что нужно
- **JDK 17** (для `jpackage` — JDK 17+ с jpackage)
- **Android SDK** (compileSdk 34, build-tools 34) для APK
- **macOS 14+ с Xcode 15+** для iOS и DMG
- **Windows + WiX Toolset** для MSI
- **Linux**: `libfuse2` для запуска AppImage, `appimagetool` для упаковки

### Команды

```bash
git clone https://github.com/0xRATcraft/MESHyou.git
cd MESHyou

# Android
./gradlew :composeApp:assembleDebug          # debug APK
./gradlew :composeApp:assembleRelease        # unsigned release APK

# Desktop: запуск текущей ОС
./gradlew :composeApp:run

# Windows
./gradlew :composeApp:packageMsi             # или packageExe

# macOS
./gradlew :composeApp:packageDmg

# Linux
./gradlew :composeApp:packageDeb             # DEB
./gradlew :composeApp:createDistributable    # app-image для AppImage

# iOS (только на macOS)
./gradlew :composeApp:linkDebugFrameworkIosArm64

# Быстрая проверка без упаковки
./gradlew :composeApp:compileDebugKotlinAndroid :composeApp:compileKotlinDesktop
```

Тесты:

```bash
./gradlew :composeApp:desktopTest
```

### Как выходит релиз

Пуш тега `v*` запускает [Build All Platforms](.github/workflows/build-all.yml):
Android, iOS, Windows, macOS и Linux собираются параллельно, затем job `release`
прикрепляет артефакты к GitHub Release.

```bash
git tag v2.10.3
git push origin v2.10.3
```

### Подпись артефактов

Сборка подписывает то, для чего в репозитории заданы секреты. Без секретов
артефакты собираются как раньше (Android — debug APK, остальное — без подписи),
и сборка не падает.

| Платформа | Секреты | Что подписывается |
|-----------|---------|-------------------|
| Android | `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD` | release APK (v1/v2/v3) |
| Windows | `WINDOWS_CERT_PFX_BASE64`, `WINDOWS_CERT_PASSWORD` | MSI и EXE (Authenticode, SHA-256 + timestamp) |
| Linux | `LINUX_GPG_PRIVATE_KEY_BASE64`, `LINUX_GPG_PASSPHRASE` | `.deb` и `.AppImage` — открепленные `.asc`, плюс `SHA256SUMS.txt.asc` |
| macOS | `MACOS_CERT_P12_BASE64`, `MACOS_CERT_PASSWORD` (опционально) | `.app` внутри DMG (`codesign --deep --options runtime`) |

Windows- и macOS-сертификаты могут быть самоподписанными: подпись подтверждает
целостность и издателя, но SmartScreen и Gatekeeper всё равно покажут
предупреждение — для его устранения нужны платные доверенный сертификат
(Windows) и нотаризация Apple Developer Program (macOS).

Генерация ключей (Windows, PowerShell, JDK 17):

```powershell
# Android keystore
keytool -genkeypair -v -keystore meshyou-release.jks -alias meshyou `
  -keyalg RSA -keysize 2048 -validity 10000 -storetype JKS
[Convert]::ToBase64String([IO.File]::ReadAllBytes("meshyou-release.jks")) | Set-Clipboard

# Windows Authenticode (самоподписанный, 3 года)
$cert = New-SelfSignedCertificate -Type CodeSigningCert -Subject "CN=MESHyou" `
  -KeyUsage DigitalSignature -FriendlyName "MESHyou code signing" `
  -CertStoreLocation "Cert:\CurrentUser\My" -NotAfter (Get-Date).AddYears(3)
$pwd = ConvertTo-SecureString -String "ВАШ_ПАРОЛЬ" -Force -AsPlainText
Export-PfxCertificate -Cert $cert -FilePath meshyou-windows.pfx -Password $pwd
[Convert]::ToBase64String([IO.File]::ReadAllBytes("meshyou-windows.pfx")) | Set-Clipboard
```

GPG-ключ для Linux (Linux/WSL):

```bash
gpg --batch --quick-generate-key "MESHyou <release@example.com>" rsa3072 sign 0
gpg --armor --export-secret-keys "MESHyou" | base64 -w0   # -> LINUX_GPG_PRIVATE_KEY_BASE64
```

Проверка подписи пользователем:

```bash
gpg --verify MESHyou-2.10.7-linux.deb.asc MESHyou-2.10.7-linux.deb
gpg --verify SHA256SUMS.txt.asc SHA256SUMS.txt
```

---

## Стек

- **Kotlin 2.1** + **Compose Multiplatform 1.7.3**
- **Ktor 3** (OkHttp / Darwin), **kotlinx.serialization**, **kotlinx.datetime**
- **multiplatform-settings** для настроек, **Coil 3** для изображений
- Android: Glance-виджеты, WorkManager/AlarmManager для уведомлений
- iOS: UIKit/WebKit-биндинги, macOS: `jpackage` DMG

---

## Структура

```
composeApp/
  src/commonMain/kotlin/ru/ratcraft/meshyou/   # общий UI и логика
    data/{local,model,remote,repository}/      # настройки, модели, сеть, репозитории
    feature/cdz/                               # ЦДЗ
    ui/{components,screens,theme}/             # Compose UI, темы, Liquid Glass
    ui/viewmodel/MeshMainViewModel.kt          # стейт-холдер
  src/androidMain/  # MainActivity, Glance-виджеты, уведомления, FileProvider
  src/desktopMain/  # входная точка, desktop actuals
  src/iosMain/      # MainViewController, iOS actuals
iosApp/             # Swift-обёртка и project.yml (XcodeGen)
```

Подробные правила для разработчиков и агентов — в [AGENTS.md](AGENTS.md).

---

## Ограничения

- Неофициальный клиент; при изменениях API МЭШ что-то может сломаться.
- Правки расписания и правила аттестации — **локальные**, на сервер не отправляются.
- Сборки не подписаны (кроме случаев, когда подпись настроена отдельно).
- iOS-IPA требует переподписи для установки на устройство.

---

## Благодарности

- [ametistik1337/mesh_expressive-KMP](https://github.com/ametistik1337/mesh_expressive-KMP) — апстрим проекта.
- JetBrains — Kotlin, Compose Multiplatform.

<div align="center">

**Если проект полезен — поставьте ⭐**

</div>

---

## Лицензия

См. [LICENSE](LICENSE).
