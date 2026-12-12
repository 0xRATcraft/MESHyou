# До экзамена

Виджет для дашборда MESHyou. Показывает ближайший экзамен и обратный отсчёт:
предмет, дату, время, кабинет и количество оставшихся дней.

## Возможности

- Ближайший экзамен из данных приложения.
- Русская и английская локализация.
- Настройки: показывать дату и время, показывать кабинет.
- Кнопка перехода на экран «Экзамены».
- Корректное пустое состояние: «Экзаменов пока нет».

## Права

- `data.exams.read` — чтение списка экзаменов.
- `ui.dashboard` — виджет на дашборде.
- `ui.strings` — строки плагина.
- `ui.locale` — дополнительный язык (English).

Плагин не использует сеть, не читает файлы и не имеет доступа к авторизации.

## Установка

1. Соберите архив (см. ниже) или возьмите готовый
   `exam-countdown-1.0.0.myp`.
2. В приложении: **Настройки → Плагины → Установить из файла**.
3. Подтвердите права и включите плагин.
4. Добавьте виджет «До экзамена» в редакторе дашборда.

## Сборка

Windows:

```powershell
Compress-Archive -Path manifest.json, main.js, locales, assets, README.md `
  -DestinationPath exam-countdown.zip -Force
Rename-Item exam-countdown.zip exam-countdown-1.0.0.myp
```

Linux / macOS:

```bash
zip -r exam-countdown-1.0.0.myp manifest.json main.js locales assets README.md
```

## Структура

```
exam-countdown.myp
├── manifest.json
├── main.js
├── locales/
│   ├── ru.json
│   └── en.json
├── assets/
│   └── icon.png
└── README.md
```

## Скриншоты

Мокапы виджета в светлой и тёмной теме лежат в каталоге плагинов:

```
catalog/screenshots/ru.ratcraft.exam-countdown/light.png
catalog/screenshots/ru.ratcraft.exam-countdown/dark.png
```

Это макеты, подготовленные до реализации системы плагинов в приложении.

## Лицензия

MIT.
