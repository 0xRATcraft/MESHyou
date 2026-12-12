# Пример плагина: «До экзамена»

Готовый пример плагина для MESHyou и заготовка pull request в каталог
`ratcraft/meshyou-plugins`.

Плагин добавляет на дашборд виджет с ближайшим экзаменом: предмет, дата,
время, кабинет и обратный отсчёт. Поддерживает русский и английский языки,
две настройки отображения.

## Что внутри

```
examples/exam-countdown/
├── plugin/                                  # исходники и собранный пакет
│   ├── manifest.json
│   ├── main.js
│   ├── locales/
│   │   ├── ru.json
│   │   └── en.json
│   ├── assets/
│   │   └── icon.png
│   ├── README.md
│   └── exam-countdown-1.0.0.myp
├── catalog/                                 # то, что кладётся в репозиторий каталога
│   ├── plugins.json
│   ├── icons/
│   │   └── ru.ratcraft.exam-countdown.png
│   ├── screenshots/
│   │   └── ru.ratcraft.exam-countdown/
│   │       ├── light.png
│   │       └── dark.png
│   └── packages/
│       └── ru.ratcraft.exam-countdown/
│           └── exam-countdown-1.0.0.myp
├── tools/
│   └── render-mockups.ps1                   # генератор иконки и макетов
└── PR_DESCRIPTION.md                        # готовое описание PR
```

## Параметры пакета

| Параметр | Значение |
|---|---|
| ID | `ru.ratcraft.exam-countdown` |
| Версия | `1.0.0` |
| Размер | `10660` байт |
| SHA-256 | `8ec252ccbb19472a20c92266f02e5f35f03edd4399b0608f05a0c2efde779cac` |
| Права | `data.exams.read`, `ui.dashboard`, `ui.strings`, `ui.locale` |

## Установка

1. Откройте приложение.
2. **Настройки → Плагины → Установить из файла**.
3. Выберите `plugin/exam-countdown-1.0.0.myp`.
4. Подтвердите права и включите плагин.
5. Добавьте виджет «До экзамена» в редакторе дашборда.

## Пересборка

```powershell
cd plugin
Compress-Archive -Path manifest.json, main.js, locales, assets, README.md `
  -DestinationPath exam-countdown.zip -Force
Rename-Item exam-countdown.zip exam-countdown-1.0.0.myp
Get-FileHash exam-countdown-1.0.0.myp -Algorithm SHA256
```

После пересборки обновите `sha256` и `size_bytes` в
`catalog/plugins.json`.

## Публикация в каталоге

1. Форкните `ratcraft/meshyou-plugins`.
2. Скопируйте содержимое `catalog/` в корень форка:
   - `plugins.json`;
   - `icons/ru.ratcraft.exam-countdown.png`;
   - `screenshots/ru.ratcraft.exam-countdown/*`;
   - `packages/ru.ratcraft.exam-countdown/exam-countdown-1.0.0.myp`.
3. Проверьте, что raw-ссылки в `plugins.json` открывают файлы, а не
   HTML-страницы.
4. Откройте PR с заголовком `plugin: ru.ratcraft.exam-countdown 1.0.0`
   и телом из `PR_DESCRIPTION.md`.

Верхнеуровневые `plugins_count` и `updated_at` в реальном PR не меняйте —
их обновляет владелец каталога.

## Скриншоты

`light.png` и `dark.png` — макеты 1080×1920, сделанные до реализации системы
плагинов. Их можно перегенерировать:

```powershell
powershell -ExecutionPolicy Bypass -File tools/render-mockups.ps1
```

После появления установщика замените макеты реальными снимками экрана.

## Описание для каталога

> Виджет на дашборде показывает ближайший экзамен: предмет, дату, время,
> кабинет и сколько дней осталось. Поддерживает русский и английский,
> настройку отображения кабинета и даты.

## Лицензия

MIT.
