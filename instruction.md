# Разработка и публикация плагинов MESHyou

Полное руководство для авторов плагинов: как устроен плагин, какие данные и
функции доступны, как собрать `.myp`, проверить его и добавить в каталог
MESHyou на GitFlic.

Если вы разработчик приложения — вам нужен другой документ. Здесь только то,
что необходимо автору плагина.

---

## Содержание

1. [Что такое плагин](#1-что-такое-плагин)
2. [Быстрый старт](#2-быстрый-старт)
3. [Как приложение исполняет плагин](#3-как-приложение-исполняет-плагин)
4. [Пакет `.myp`](#4-пакет-myp)
5. [Манифест](#5-манифест)
6. [Права](#6-права)
7. [Доступные данные](#7-доступные-данные)
8. [Host API](#8-host-api)
9. [Виджеты](#9-виджеты)
10. [Формулы оценок](#10-формулы-оценок)
11. [Поведенческие хуки](#11-поведенческие-хуки)
12. [Надписи и языки](#12-надписи-и-языки)
13. [Команды, поиск, уведомления, темы](#13-команды-поиск-уведомления-темы)
14. [Ошибки, лимиты, отладка](#14-ошибки-лимиты-отладка)
15. [Проверка перед публикацией](#15-проверка-перед-публикацией)
16. [Публикация в каталоге](#16-публикация-в-каталоге)
17. [Обновление плагина](#17-обновление-плагина)
18. [Правила модерации](#18-правила-модерации)
19. [Пример целиком](#19-пример-целиком)
20. [FAQ](#20-faq)

---

## 1. Что такое плагин

Плагин — это ZIP-архив с расширением **`.myp`**, внутри которого лежат:

- `manifest.json` — описание плагина, права и точки расширения;
- `main.js` — код на JavaScript;
- ресурсы: иконки, локали, вспомогательные JS-файлы.

Приложение само распаковывает архив, проверяет его и подключает. Пользователь
не копирует файлы вручную и не распаковывает ZIP.

Плагин может:

- добавить виджет на дашборд;
- изменить локальную формулу среднего балла и прогноз;
- изменить сортировку, фильтрацию и приоритеты расписания и ДЗ;
- переопределить надписи интерфейса и добавить язык;
- добавить команду, поисковый провайдер, уведомление, палитру.

Плагин **не может**:

- получить токен, cookies, сессию, пароль или заголовки авторизации;
- войти/выйти из аккаунта, сменить профиль;
- изменить данные на сервере: оценки, ДЗ, звёзды, подарки;
- читать файловую систему, `Context`, WebView, буфер обмена, контакты;
- использовать сеть (в v1 запрещена полностью);
- исполнять нативный код (`.so`, `.dll`, `.dex`, `.jar`, `.exe`).

---

## 2. Быстрый старт

Создайте три файла.

`manifest.json`:

```json
{
  "id": "ru.example.hello",
  "name": "Привет",
  "version": "1.0.0",
  "author": "your-name",
  "description": "Простой виджет с приветствием.",
  "apiVersion": 1,
  "minAppVersion": "2.10.0",
  "entry": "main.js",
  "permissions": ["data.profile.basic", "ui.dashboard"],
  "contributes": {
    "widgets": [
      { "id": "hello", "title": "Привет", "size": "small", "refreshMs": 300000 }
    ]
  }
}
```

`main.js`:

```js
exports.render = (widgetId, ctx) => {
  const profile = ctx.data.profile.basic();
  return {
    type: "card",
    title: "Привет",
    children: [
      { type: "text", value: profile.firstName || "друг", style: "title" },
      { type: "text", value: profile.className, style: "caption" }
    ]
  };
};
```

`README.md` — краткое описание и лицензия.

Соберите архив (см. §4), установите через **Настройки → Плагины → Установить
из файла** и включите плагин. Виджет появится в редакторе дашборда.

---

## 3. Как приложение исполняет плагин

### 3.1 Рантайм

- JavaScript исполняется в **QuickJS** — встроенном интерпретаторе без JIT.
- Один контекст на плагин. При выключении контекст уничтожается.
- Нет браузерных объектов: `window`, `document`, `localStorage`, `fetch`,
  `XMLHttpRequest`, `WebSocket` отсутствуют.
- Нет таймеров `setTimeout`/`setInterval`. Асинхронность — только `Promise`,
  и хост сам ограничивает время ожидания.
- `console.log` пишет в журнал плагина.

### 3.2 Что происходит при вызове

1. Хост проверяет право на операцию.
2. Вызывает функцию плагина с таймаутом.
3. Проверяет результат по схеме (для виджетов) или по типу.
4. При ошибке показывает заглушку и пишет запись в журнал.

### 3.3 Жизненный цикл

Плагин может экспортировать:

```js
exports.onInstall = (ctx) => {};      // установка
exports.onEnable = (ctx) => {};       // включение
exports.onDisable = (ctx) => {};      // выключение
exports.dispose = (ctx) => {};        // удаление
exports.onEvent = (name, payload, ctx) => {};
```

События: `app.start`, `data.refreshed`, `marks.changed`,
`homework.changed`, `schedule.changed`, `theme.changed`.

Все функции необязательны. Исключение — если в манифесте объявлен виджет,
должен существовать `exports.render`.

### 3.4 Объект `ctx`

```js
{
  plugin: { id, name, version },
  locale: "ru",
  config: {},                    // config из объявления виджета
  settings: { get(key), set(key, value) },
  data: <то же, что mesh.data>,
  time: <то же, что mesh.time>
}
```

---

## 4. Пакет `.myp`

### 4.1 Структура

```
my-plugin.myp
├── manifest.json          # строго в корне
├── main.js
├── lib/                   # опционально: JS-модули плагина
├── locales/               # опционально: строки и языки
├── ui/                    # опционально: шаблоны
├── assets/                # иконки и картинки
├── README.md
└── signature.ed25519      # опционально
```

Ограничения:

- размер архива — до **5 МиБ**;
- `manifest.json` и `main.js` — в корне, не в подпапке;
- запрещены вложенные архивы и символические ссылки;
- запрещены `.so`, `.dylib`, `.dll`, `.dex`, `.class`, `.jar`, `.exe`.

### 4.2 Сборка

Windows (PowerShell):

```powershell
Compress-Archive -Path manifest.json, main.js, lib, locales, assets, README.md `
  -DestinationPath hello.zip -Force
Rename-Item hello.zip hello.myp
```

Linux / macOS:

```bash
zip -r hello.myp manifest.json main.js lib locales assets README.md
```

Проверка содержимого:

```powershell
tar -tf hello.myp
```

```bash
unzip -l hello.myp
```

### 4.3 Хеш и размер

Каталог требует `sha256` и рекомендует `size_bytes`.

Windows:

```powershell
Get-FileHash hello.myp -Algorithm SHA256
(Get-Item hello.myp).Length
```

Linux / macOS:

```bash
sha256sum hello.myp
wc -c < hello.myp
```

---

## 5. Манифест

### 5.1 Полная схема

```json
{
  "id": "ru.example.exam-countdown",
  "name": "До экзамена",
  "version": "1.2.0",
  "author": "ratcraft",
  "description": "Обратный отсчёт до ближайшего экзамена.",
  "license": "MIT",
  "homepage": "https://example.com",
  "apiVersion": 1,
  "minAppVersion": "2.10.0",
  "entry": "main.js",
  "icon": "assets/icon.png",
  "permissions": ["data.exams.read", "ui.dashboard"],
  "settings": [
    {
      "key": "showRoom",
      "type": "boolean",
      "title": "Показывать кабинет",
      "default": true
    }
  ],
  "contributes": {
    "widgets": [
      {
        "id": "exam-countdown",
        "title": "До экзамена",
        "size": "medium",
        "refreshMs": 60000,
        "config": { "compact": false }
      }
    ],
    "markFormulas": [],
    "behaviors": [],
    "strings": { "files": [] },
    "locales": [],
    "commands": [],
    "searchProviders": []
  }
}
```

### 5.2 Поля

| Поле | Обязательно | Описание |
|---|---|---|
| `id` | да | Уникальный reverse-domain, например `ru.вашник.название` |
| `name` | да | Название, до 60 символов |
| `version` | да | Semver: `1.0.0` |
| `author` | нет | Автор |
| `description` | да | Описание, до 400 символов |
| `license` | нет | Лицензия, рекомендуется MIT |
| `homepage` | нет | Ссылка на страницу плагина |
| `apiVersion` | да | Версия API; сейчас `1` |
| `minAppVersion` | нет | Минимальная версия приложения |
| `entry` | да | Точка входа, обычно `main.js` |
| `icon` | нет | Путь к иконке внутри архива |
| `permissions` | да | Список прав, см. §6 |
| `settings` | нет | Настройки плагина, до 20 штук |
| `contributes` | да | Точки расширения |

### 5.3 Настройки

```json
{
  "key": "mode",
  "type": "enum",
  "title": "Режим",
  "description": "Как показывать данные",
  "options": ["short", "full"],
  "default": "short"
}
```

Типы: `boolean`, `string`, `number`, `enum`. Для числа — `min`, `max`, `step`.

Чтение:

```js
const mode = ctx.settings.get("mode");
```

Приложение само рисует форму настроек.

### 5.4 Точки расширения

| Ключ | Что объявляет |
|---|---|
| `widgets` | Виджеты: `id`, `title`, `size` (`small`/`medium`/`large`), `refreshMs`, `config` |
| `markFormulas` | Формулы: `id`, `title`, `targets` (`subject`, `period`) |
| `behaviors` | Хуки: `id`, `hook` (см. §11) |
| `strings` | Файлы переопределений: `files` |
| `locales` | Языки: `code`, `name`, `file` |
| `commands` | Команды: `id`, `title`, `icon` |
| `searchProviders` | Провайдеры поиска: `id`, `title` |

`refreshMs` — от 60 000 до 3 600 000. Если не указан, виджет обновляется при
обновлении данных приложения.

---

## 6. Права

Права перечисляются в `permissions`. Без права функция вернёт ошибку
`PermissionDeniedError`.

### 6.1 Данные (только чтение)

| Право | Что даёт |
|---|---|
| `data.profile.basic` | Имя, фамилия, отчество, класс, школа |
| `data.schedule.read` | Уроки, расписание, замены |
| `data.homework.read` | Домашние задания и метаданные вложений |
| `data.marks.read` | Оценки, веса, периоды, средние |
| `data.attendance.read` | Посещаемость и пропуски |
| `data.exams.read` | Экзамены |
| `data.gamification.read` | Звёзды, уровень, достижения |
| `data.portfolio.read` | Портфолио и олимпиады |
| `data.meals.read` | Баланс питания (чувствительно, запрашивайте только при необходимости) |

### 6.2 Интерфейс и поведение

| Право | Что даёт |
|---|---|
| `ui.dashboard` | Виджеты на дашборде |
| `ui.strings` | Переопределение надписей |
| `ui.locale` | Добавление языка |
| `ui.theme` | Акцентные палитры |
| `behavior.schedule` | Хуки расписания |
| `behavior.homework` | Хуки домашних заданий |
| `behavior.marks` | Хуки оценок |
| `behavior.attendance` | Хуки посещаемости |
| `notifications` | Локальные уведомления |
| `commands` | Команды |
| `search` | Поисковый провайдер |
| `storage` | Своё хранилище до 256 КБ |

### 6.3 Чего нет и не будет

Нет прав на:

- токены, cookies, сессии, авторизацию, пароли;
- вход, выход, смену профиля;
- изменение данных на сервере;
- файловую систему, `Context`, WebView, буфер обмена, контакты, камеру;
- сеть в v1.

Если функция недоступна — её нет в API. Не пытайтесь обойти это через
`eval`, `Function`, `require` или строки.

---

## 7. Доступные данные

Все данные — **снимки**. Изменение объекта в плагине не меняет приложение.
Поля отфильтрованы по правам.

### 7.1 Профиль

```json
{
  "firstName": "Иван",
  "lastName": "Иванов",
  "middleName": "Иванович",
  "className": "9А",
  "schoolName": "Школа №123"
}
```

Идентификаторов аккаунта, телефона, email, СНИЛС и ИНН здесь нет.

### 7.2 Урок

```json
{
  "id": "2026-12-12-3-algebra",
  "date": "2026-12-12",
  "lessonNumber": 3,
  "startTime": "10:45",
  "endTime": "11:30",
  "subject": "Алгебра",
  "teacher": "Петрова А. С.",
  "room": "312",
  "isCanceled": false,
  "isReplaced": false,
  "isControlWork": false,
  "isRemote": false,
  "topic": "Квадратные уравнения",
  "homework": "№ 345–348"
}
```

### 7.3 Домашнее задание

```json
{
  "id": "hw-123",
  "subject": "Геометрия",
  "description": "Параграф 12, задачи 3–5",
  "assignedDate": "2026-12-12",
  "dueDate": "2026-12-15",
  "isDone": false,
  "hasAttachments": true,
  "attachments": [
    { "id": "att-1", "name": "task.pdf", "size": 12345, "type": "pdf" }
  ]
}
```

Ссылок на файлы нет. Открытие — через `mesh.files.open("att-1")`.

### 7.4 Оценки

```json
{
  "from": "2026-09-01",
  "to": "2026-12-31",
  "subjects": [
    {
      "subject": "Алгебра",
      "average": 4.6,
      "marks": [
        {
          "value": 5,
          "weight": 2.0,
          "date": "2026-12-10",
          "controlForm": "Контрольная",
          "comment": null,
          "isExam": false,
          "isPoint": false
        }
      ]
    }
  ]
}
```

### 7.5 Посещаемость

```json
{
  "from": "2026-09-01",
  "to": "2026-12-31",
  "totalLessons": 200,
  "attendedLessons": 190,
  "excusedAbsences": 5,
  "unexcusedAbsences": 5,
  "percentage": 95.0,
  "days": [
    {
      "date": "2026-12-12",
      "status": "present",
      "reason": null,
      "missedLessons": []
    }
  ]
}
```

`status`: `present`, `late`, `absent_excused`, `absent_illness`,
`absent_unexcused`.

### 7.6 Экзамен

```json
{
  "subject": "Алгебра",
  "date": "2026-12-20",
  "startTime": "10:00",
  "room": "312",
  "type": "ОГЭ"
}
```

### 7.7 Геймификация

```json
{
  "stars": 1250,
  "spentStars": 300,
  "level": 4,
  "xp": 780,
  "nextLevelXp": 1000
}
```

### 7.8 Портфолио

```json
[
  {
    "title": "Олимпиада по математике",
    "date": "2026-11-01",
    "level": "Школьный",
    "result": "Призёр"
  }
]
```

### 7.9 Питание

```json
{
  "balanceRub": 350.5,
  "dailyLimitRub": 200.0,
  "hotMealSubscribed": true
}
```

---

## 8. Host API

Глобальный объект `mesh`. В `ctx` доступны псевдонимы `ctx.data`, `ctx.time`,
`ctx.settings`.

### 8.1 Хранилище

```js
mesh.storage.get(key);          // any | null
mesh.storage.set(key, value);   // boolean
mesh.storage.remove(key);
mesh.storage.list();            // string[]
mesh.storage.clear();
```

Ключи — строки. Значение — JSON-совместимое. Квота 256 КБ на плагин.

### 8.2 Данные

```js
mesh.data.profile.basic();

mesh.data.schedule.snapshot(from, to);
// from/to: "YYYY-MM-DD"; to опционален

mesh.data.homework.snapshot();

mesh.data.marks.snapshot({ from, to, subject });
// все поля опциональны

mesh.data.attendance.summary({ from, to });

mesh.data.exams.next();       // Exam | null
mesh.data.exams.snapshot();

mesh.data.gamification.summary();
mesh.data.portfolio.snapshot();
mesh.data.meals.balance();
```

Без соответствующего права — `PermissionDeniedError`.

### 8.3 Время

```js
mesh.time.now();               // epoch ms
mesh.time.today();             // "2026-12-12"
mesh.time.daysUntil(date);     // целое число, может быть отрицательным
mesh.time.formatDate(date, "dd.MM"); // "12.12"
```

Поддерживаемые шаблоны: `dd.MM`, `dd.MM.yyyy`, `MM.yyyy`, `HH:mm`.

### 8.4 Логи и файлы

```js
mesh.log.info("...");
mesh.log.warn("...");
mesh.log.error("...");

mesh.files.open(attachmentId); // открывает вложение в приложении
```

`mesh.files.open` работает только с вложениями, полученными из данных, и
только по нажатию пользователя.

### 8.5 Модули

```js
const { format } = mesh.require("lib/date.js");
```

`lib/date.js`:

```js
exports.format = (date) => date.split("-").reverse().join(".");
```

Модуль загружается один раз. `module.exports` и `exports` поддерживаются.
Только файлы внутри `.myp`; выход за пределы архива запрещён.

### 8.6 Уведомления

```js
mesh.notifications.schedule({
  id: "reminder-1",
  title: "Скоро экзамен",
  body: "Алгебра через 3 дня",
  at: "2026-12-17T18:00:00+03:00"
});

mesh.notifications.cancel("reminder-1");
mesh.notifications.list();
```

Ограничения: не более 20 активных, `at` — от +1 минуты до +30 дней.

---

## 9. Виджеты

### 9.1 Как работает

В манифесте объявляется виджет. При отрисовке приложение вызывает:

```js
exports.render(widgetId, ctx);
```

Функция возвращает JSON-дерево. Приложение проверяет его и рисует своими
компонентами. Произвольный Compose-код не исполняется.

### 9.2 Узлы

| Тип | Поля |
|---|---|
| `card` | `title?`, `subtitle?`, `children[]`, `action?` |
| `row` | `children[]`, `spacing?`, `alignment?` (`start`/`center`/`end`) |
| `column` | `children[]`, `spacing?` |
| `text` | `value`, `style?` (`title`/`body`/`caption`/`label`), `color?` (`default`/`primary`/`secondary`/`error`/`success`), `maxLines?` |
| `icon` | `name`, `size?` (16/20/24), `color?` |
| `progress` | `value` (0..1), `label?` |
| `sparkline` | `values[]` (2..30 чисел), `color?` |
| `barChart` | `series[]` (`{label,value}`), `max?` |
| `list` | `items[]` (`{title, subtitle?, icon?, value?, action?}`) |
| `button` | `label`, `action`, `style?` (`filled`/`tonal`/`text`) |
| `divider` | — |
| `space` | `height` (4..24) |

Иконки: `school`, `book`, `clock`, `star`, `calendar`, `homework`, `warning`,
`check`, `chart`, `meal`, `trophy`, `bell`.

### 9.3 Действия

```json
{ "type": "navigate", "tab": "MARKS" }
{ "type": "openUrl", "url": "https://example.com", "confirm": true }
{ "type": "refresh" }
{ "type": "command", "id": "export.ics" }
```

`tab`: `DASHBOARD`, `SCHEDULE`, `HOMEWORK`, `MARKS`, `EXAMS`, `ATTENDANCE`,
`SETTINGS`.

`openUrl` — только `https`, всегда с подтверждением пользователя.

### 9.4 Ограничения

- глубина дерева — до 10;
- узлов — до 200;
- текст — до 500 символов;
- итоговый JSON — до 64 КБ;
- неизвестный узел или поле → виджет считается некорректным.

### 9.5 Пример

```js
exports.render = (widgetId, ctx) => {
  const hw = ctx.data.homework.snapshot().filter(x => !x.isDone);
  const next = ctx.data.schedule.snapshot(ctx.time.today(), ctx.time.today());

  return {
    type: "column",
    spacing: 12,
    children: [
      {
        type: "card",
        title: "Сегодня",
        children: [
          { type: "text", value: next.length + " уроков", style: "title" },
          { type: "text", value: "Не сделано: " + hw.length, style: "caption" }
        ]
      },
      {
        type: "button",
        label: "Открыть ДЗ",
        style: "tonal",
        action: { type: "navigate", tab: "HOMEWORK" }
      }
    ]
  };
};
```

### 9.6 Ошибки и пустые данные

Всегда проверяйте пустые массивы и `null`. Если данных нет — верните
`text` с понятным сообщением, а не пустой `column`.

При ошибке приложение показывает заглушку. После 5 падений подряд плагин
отключается.

---

## 10. Формулы оценок

Объявление:

```json
"markFormulas": [
  {
    "id": "weighted",
    "title": "Среднее с весами",
    "targets": ["subject", "period"]
  }
]
```

Обработчик:

```js
exports.evaluate = (formulaId, input, ctx) => {
  const marks = input.marks || [];
  if (!marks.length) return { average: null };

  const sum = marks.reduce((s, m) => s + m.value * m.weight, 0);
  const weights = marks.reduce((s, m) => s + m.weight, 0);

  return {
    average: weights ? sum / weights : null,
    forecast: null
  };
};
```

`input`:

```json
{
  "subject": "Алгебра",
  "period": "2026-Q2",
  "target": 4.6,
  "marks": [ { "value": 5, "weight": 2.0, "date": "2026-12-10" } ]
}
```

`output`:

```json
{ "average": 4.57, "forecast": 4.6, "label": "мой расчёт" }
```

`average` может быть `null`, если посчитать нельзя. `forecast` и `label`
необязательны. Формула не меняет данные — только отображение.

---

## 11. Поведенческие хуки

Хуки меняют локальное поведение списков и отображения. Объявление:

```json
"behaviors": [
  { "id": "priority", "hook": "homework.priority" },
  { "id": "decor", "hook": "schedule.decorate" }
]
```

Обработчик:

```js
exports.behavior = (hookId, input, ctx) => {
  if (hookId === "homework.priority") {
    return input.items.map(item => ({
      ...item,
      score: ctx.time.daysUntil(item.dueDate) * -1
    }));
  }
  return input;
};
```

### 11.1 Список хуков

| Хук | Вход | Выход |
|---|---|---|
| `schedule.transform` | `{ lessons: Lesson[] }` | `Lesson[]`; можно добавить `badge`, `color`, `hidden` |
| `schedule.decorate` | `{ lesson }` | `{ badge?, color?, icon? }` |
| `homework.priority` | `{ items: Homework[] }` | массив с числовым `score`; сортировка по убыванию |
| `homework.group` | `{ item }` | строка — ключ группы |
| `marks.formula` | `{ marks, subject, period }` | `{ average, forecast?, label? }` |
| `marks.decorate` | `{ mark, subject }` | `{ label?, color? }` |
| `attendance.classify` | `{ day }` | `{ label, color }` |
| `dashboard.greeting` | `{ profile, now }` | строка |

Пример декорации:

```js
exports.behavior = (hookId, input) => {
  if (hookId !== "schedule.decorate") return input;
  if (input.lesson.isControlWork) {
    return { badge: "КР", color: "error" };
  }
  return {};
};
```

### 11.2 Границы

Хуки меняют только отображение и локальные вычисления. Нельзя менять:

- сетевые запросы и авторизацию;
- данные на сервере;
- экран входа и пароли;
- операции со звёздами и подарками;
- порядок и видимость вкладок (это настройка пользователя).

---

## 12. Надписи и языки

### 12.1 Переопределение надписей

Файл `locales/ru.json`:

```json
{
  "tab.dashboard": "Главная",
  "screen.marks.title": "Мои оценки",
  "homework.empty": "На сегодня ничего не задали"
}
```

Манифест:

```json
"contributes": {
  "strings": { "files": ["locales/ru.json"] }
}
```

Право: `ui.strings`.

Доступные ключи v1:

- `tab.dashboard`, `tab.schedule`, `tab.homework`, `tab.marks`, `tab.exams`,
  `tab.settings`;
- `screen.dashboard.title`, `screen.schedule.title`, `screen.homework.title`,
  `screen.marks.title`, `screen.attendance.title`, `screen.settings.title`;
- `dashboard.greeting`, `dashboard.today`, `dashboard.tomorrow`,
  `dashboard.empty`;
- `homework.empty`, `schedule.empty`, `marks.empty`;
- `settings.appearance.title`, `settings.plugins.title`, `settings.study.title`;
- `common.loading`, `common.retry`, `common.close`.

Правила:

- неизвестные ключи игнорируются;
- если в исходной строке есть `{...}`, сохраните подстановки;
- запрещены ключи с префиксами `auth.`, `security.`, `permission.`, `legal.`;
- запрещены подписи действий `action.delete`, `action.logout`,
  `action.send`, `action.pay`;
- установка с запрещёнными ключами отклоняется;
- при переопределении в настройках показывается пометка «Надписи изменены
  плагином …».

### 12.2 Язык целиком

Манифест:

```json
"locales": [
  { "code": "en", "name": "English", "file": "locales/en.json" }
]
```

Файл `locales/en.json`:

```json
{
  "tab.dashboard": "Home",
  "tab.schedule": "Schedule",
  "tab.homework": "Homework",
  "tab.marks": "Grades",
  "homework.empty": "No homework for today"
}
```

Право: `ui.locale`.

Язык появляется в настройках рядом со встроенными. Недостающие ключи берутся
из русского, затем из значения по умолчанию.

### 12.3 Свои строки

Для строк внутри виджета используйте `mesh.i18n.t`:

```js
const label = mesh.i18n.t("my.widget.title");
```

Ключи плагина живут в его `locales/*.json` и не конфликтуют с ключами
приложения: используйте префикс `<id>.`.

---

## 13. Команды, поиск, уведомления, темы

### 13.1 Команды

Манифест:

```json
"commands": [
  { "id": "export.ics", "title": "Экспорт в календарь", "icon": "calendar" }
]
```

Право: `commands`.

Обработчик:

```js
exports.onCommand = (commandId, args, ctx) => {
  if (commandId === "export.ics") {
    // подготовить данные и вернуть текст результата
    return { message: "Готово" };
  }
};
```

Команда появляется в палитре команд и в доке.

### 13.2 Поиск

Манифест:

```json
"searchProviders": [
  { "id": "formulas", "title": "Формулы" }
]
```

Право: `search`.

```js
exports.search = (providerId, query, ctx) => {
  const q = query.toLowerCase();
  return ctx.data.homework.snapshot()
    .filter(h => h.description.toLowerCase().includes(q))
    .slice(0, 10)
    .map(h => ({
      title: h.subject,
      subtitle: h.description,
      action: { type: "navigate", tab: "HOMEWORK" }
    }));
};
```

Максимум 10 результатов.

### 13.3 Уведомления

Право: `notifications`. Планирование — через `mesh.notifications.schedule`
(см. §8.6). Уведомления локальные, сервер не затрагивается.

### 13.4 Темы

Право: `ui.theme`.

```js
exports.palettes = () => [
  {
    id: "winter",
    name: "Зима",
    colors: {
      primary: "#3B82F6",
      secondary: "#93C5FD",
      tertiary: "#BFDBFE",
      background: "#F8FAFC",
      surface: "#FFFFFF"
    }
  }
];
```

До 10 палитр, цвета — `#RRGGBB`. Шрифты не поддерживаются.

---

## 14. Ошибки, лимиты, отладка

### 14.1 Лимиты

| Параметр | Значение |
|---|---|
| Память | 16–32 МБ |
| `render` | до 50 мс |
| Событие/команда | до 2 с |
| Инициализация | до 3 с |
| Размер `.myp` | 5 МиБ |
| Хранилище | 256 КБ |
| Активные уведомления | 20 |
| Крашей подряд | 5 → отключение |

### 14.2 Ошибки

Ошибки не роняют приложение. Они попадают в журнал плагина
(**Настройки → Плагины → ваш плагин → Журнал**).

Частые причины:

- нет права — `PermissionDeniedError`;
- неверный узел виджета — заглушка;
- превышено время — вызов прерывается;
- обращение к `eval`, `Function`, `fetch` — ошибка исполнения.

### 14.3 Отладка

1. Соберите новую версию `.myp`.
2. Удалите старую версию или установите поверх (приложение предложит
   обновление).
3. Включите плагин и откройте нужный экран.
4. Смотрите журнал плагина.

В dev-сборке приложения может быть доступен расширенный журнал и hot reload,
но для публикации это не требуется.

---

## 15. Проверка перед публикацией

- [ ] `manifest.json` в корне архива.
- [ ] `id` уникален и совпадает с записью в каталоге.
- [ ] `version` — semver.
- [ ] `permissions` соответствуют фактически используемым данным.
- [ ] Нет сети, `eval`, `Function`, `fetch`.
- [ ] Нет попыток получить токен, cookies, сессию.
- [ ] Нет нативных файлов и вложенных архивов.
- [ ] Код читаемый, без минификации и обфускации.
- [ ] Виджет корректен на пустых данных и в тёмной теме.
- [ ] Переопределения не трогают запрещённые ключи.
- [ ] `sha256` и `size_bytes` актуальны.
- [ ] Установка, включение, выключение и удаление проходят без ошибок.

---

## 16. Публикация в каталоге

Каталог — репозиторий
[`ratcraft/meshyou-plugins`](https://gitflic.ru/project/ratcraft/meshyou-plugins)
на GitFlic. Любой может прислать pull request; владелец проверяет и одобряет.

### 16.1 Структура репозитория

```
meshyou-plugins/
├── plugins.json
├── instruction.md
├── README.md
├── icons/
│   └── ru.example.hello.png
├── screenshots/
│   └── ru.example.hello/
│       └── 1.png
└── packages/
    └── ru.example.hello/
        └── hello-1.0.0.myp
```

Один PR — один плагин или одно обновление. Не меняйте чужие файлы.

### 16.2 Ссылки

`icon` и `download_url` — прямые ссылки на файлы, не на HTML-страницы.

Формат raw-ссылки GitFlic:

```
https://gitflic.ru/project/ratcraft/meshyou-plugins/blob/raw?file=plugins.json
```

Для архива:

```
https://gitflic.ru/project/ratcraft/meshyou-plugins/blob/raw?file=packages/ru.example.hello/hello-1.0.0.myp
```

Проверьте ссылку в режиме инкогнито: она должна отдавать файл.

### 16.3 `plugins.json`

Первыми идут дата обновления каталога и общее число плагинов:

```json
{
  "updated_at": "2026-12-12",
  "plugins_count": 1,
  "plugins": [
    {
      "id": "ru.example.hello",
      "name": "Привет",
      "version": "1.0.0",
      "author": "your-name",
      "description": "Простой виджет с приветствием.",
      "icon": "https://gitflic.ru/project/ratcraft/meshyou-plugins/blob/raw?file=icons/ru.example.hello.png",
      "download_url": "https://gitflic.ru/project/ratcraft/meshyou-plugins/blob/raw?file=packages/ru.example.hello/hello-1.0.0.myp",
      "size_bytes": 4096,
      "sha256": "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
      "api_version": 1,
      "min_app_version": "2.10.0",
      "category": "widgets",
      "tags": ["приветствие"],
      "permissions": ["data.profile.basic", "ui.dashboard"],
      "updated_at": "2026-12-12",
      "verified": false
    }
  ]
}
```

Поля записи:

| Поле | Обязательно | Описание |
|---|---|---|
| `id` | да | Совпадает с `manifest.id` |
| `name` | да | Название |
| `description` | да | Описание |
| `icon` | да | Картинка (PNG/WebP, 128×128) |
| `download_url` | да | Прямая ссылка на `.myp` |
| `version` | да | Semver |
| `updated_at` | да | Дата этой версии |
| `sha256` | да | Хеш архива |
| `api_version` | да | `1` |
| `permissions` | да | Совпадает с манифестом |
| `author` | нет | Автор |
| `size_bytes` | нет | Размер файла |
| `min_app_version` | нет | Минимальная версия приложения |
| `category` | нет | `widgets`, `formulas`, `tools`, `integrations`, `themes`, `locales` |
| `verified` | нет | Ставит владелец каталога |
| `screenshots` | нет | Список ссылок |

**Не меняйте** верхнеуровневые `plugins_count` и `updated_at` — владелец
обновит их при мерже. В своей записи `updated_at` — дата выпуска версии.

### 16.4 Pull request

1. Форкните репозиторий.
2. Ветка: `plugin/<id>` или `update/<id>-<version>`.
3. Добавьте архив, иконку, скриншоты и запись в `plugins.json`.
4. Откройте PR в `main`.

Заголовок:

```
plugin: ru.example.hello 1.0.0
```

Описание:

```markdown
## Плагин
- id: ru.example.hello
- версия: 1.0.0
- категория: widgets
- права: data.profile.basic, ui.dashboard

## Что делает
Виджет с приветствием и классом.

## Проверено
- [ ] установка из файла
- [ ] светлая/тёмная тема
- [ ] нет сети, токенов, файловой системы
- [ ] sha256 совпадает
- [ ] размер < 5 МиБ
- [ ] код без обфускации
```

---

## 17. Обновление плагина

1. Поднимите `version` в манифесте.
2. Соберите новый `.myp`, пересчитайте `sha256` и размер.
3. Положите архив в `packages/<id>/` с новым именем.
4. Обновите запись в `plugins.json`: `version`, `sha256`, `size_bytes`,
   `updated_at`, при необходимости `permissions`.
5. Если права расширились — опишите это в PR: пользователь увидит diff.
6. Старый архив можно удалить в этом же PR.

Приложение проверяет обновления только при входе в
**Настройки → Плагины**. Тихих обновлений нет: пользователь видит бейдж,
нажимает «Обновить» и подтверждает права.

---

## 18. Правила модерации

PR отклоняется, если:

- код обфусцирован или минифицирован;
- есть попытки доступа к авторизации, токенам, cookies, сессии;
- используется сеть или нативные файлы;
- плагин собирает или передаёт персональные данные;
- поведение не совпадает с описанием;
- виджет содержит фишинговые надписи или подменяет опасные действия;
- не совпадает `sha256` или размер;
- превышен лимит 5 МиБ;
- плагин дублирует существующий;
- нарушены закон или правила МЭШ.

Владелец каталога вправе удалить плагин при нарушении правил. Автор несёт
ответственность за код; плагин распространяется «как есть».

---

## 19. Пример целиком

Плагин «До экзамена»: виджет, настройка, русская и английская локали.

`manifest.json`:

```json
{
  "id": "ru.example.exam-countdown",
  "name": "До экзамена",
  "version": "1.0.0",
  "author": "your-name",
  "description": "Обратный отсчёт до ближайшего экзамена.",
  "license": "MIT",
  "apiVersion": 1,
  "minAppVersion": "2.10.0",
  "entry": "main.js",
  "icon": "assets/icon.png",
  "permissions": [
    "data.exams.read",
    "data.schedule.read",
    "ui.dashboard",
    "ui.strings",
    "ui.locale"
  ],
  "settings": [
    {
      "key": "showRoom",
      "type": "boolean",
      "title": "Показывать кабинет",
      "default": true
    }
  ],
  "contributes": {
    "widgets": [
      {
        "id": "exam-countdown",
        "title": "До экзамена",
        "size": "medium",
        "refreshMs": 60000
      }
    ],
    "strings": { "files": ["locales/ru.json"] },
    "locales": [
      { "code": "en", "name": "English", "file": "locales/en.json" }
    ]
  }
}
```

`main.js`:

```js
exports.render = (widgetId, ctx) => {
  const exam = ctx.data.exams.next();
  if (!exam) {
    return { type: "text", value: mesh.i18n.t("ru.example.exam-countdown.empty") };
  }

  const days = ctx.time.daysUntil(exam.date);
  const children = [
    { type: "text", value: exam.subject + ": " + days + " дн.", style: "title" },
    { type: "text", value: exam.date, style: "caption" }
  ];

  if (ctx.settings.get("showRoom") && exam.room) {
    children.push({ type: "text", value: "Каб. " + exam.room, style: "caption" });
  }

  return { type: "card", title: mesh.i18n.t("ru.example.exam-countdown.title"), children };
};
```

`locales/ru.json`:

```json
{
  "ru.example.exam-countdown.title": "До экзамена",
  "ru.example.exam-countdown.empty": "Экзаменов нет"
}
```

`locales/en.json`:

```json
{
  "ru.example.exam-countdown.title": "Next exam",
  "ru.example.exam-countdown.empty": "No exams"
}
```

Соберите, проверьте и добавьте запись в `plugins.json` по §16.

---

## 20. FAQ

**Можно ли использовать сторонние JS-библиотеки?**
Да, если вы положили их файлы в `lib/` и они не требуют Node, сети или
нативных модулей. Укажите библиотеку и лицензию в `README.md`.

**Можно ли обращаться к API МЭШ?**
Нет. Сеть в v1 запрещена. Все данные — через host API.

**Можно ли получить токен или cookie?**
Нет. Этих функций нет в API, а данные авторизации не передаются плагину.

**Можно ли менять данные на сервере?**
Нет. API только на чтение. Отправка ДЗ, оценок, звёзд и подарков недоступна.

**Можно ли менять экран входа, пароли, предупреждения?**
Нет. Ключи `auth.*`, `security.*`, `permission.*`, `legal.*` закрыты.

**Почему виджет не появился?**
Проверьте `contributes.widgets`, право `ui.dashboard`, валидность JSON-дерева
и журнал плагина.

**Почему обновление не пришло само?**
Обновления проверяются только при входе в «Настройки → Плагины». Это
сделано намеренно.

**Почему PR отклонён?**
Смотрите §18 и комментарий в PR. Исправьте и пришлите снова.

**Можно ли добавить язык?**
Да: `contributes.locales` + файл `locales/<code>.json`, право `ui.locale`.
Ключи безопасности переопределять нельзя.

**Где хранятся данные плагина?**
В директории приложения, в отдельной папке плагинов. Плагин не имеет
прямого доступа к файлам — только `mesh.storage` с квотой 256 КБ.