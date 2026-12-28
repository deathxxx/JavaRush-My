# CLAUDE.md

Доработка декомпилированного плагина JavaRush (`plugin-main` 251.1.281) для PyCharm 2026.2.
Отвечай пользователю по-русски. Описание кнопок, установка и команды сборки — в `README.md`, история запросов — в `REQUESTS.md`.

## Структура

- `plugin-main-251.1.281.jar` в корне — оригинал. **Не изменять**, от него собирается каждая версия.
- `src/` — исходники после Vineflower с правками. Это не Gradle-проект, git нет.
- `patched/` — последняя собранная версия.
- `versions/vN-<имя>/` — снимки: jar и `src`. Готовые снимки не менять.
- Остальные `*.jar` в корне — зависимости плагина, нужны в classpath.

## Где код

Пути от `src/com/homework/plugin/`.

- `toolwindow/ConditionToolWindowFactory.java` — панель «Условие», подключение двух кнопок в заголовок.
- `toolwindow/CopyConditionAction.java`, `SaveConditionAction.java` — кнопки условия.
- `toolwindow/ConditionText.java`, `ConditionMarkdown.java` — текст, HTML и Markdown условия.
- `service/CorrectSolutionService.java` — diff по кнопке «Решение»: два пути, `showV1` и `showV2`, менять оба.
- `service/InsertSolutionAction.java` — кнопка вставки в diff (через `DiffUserDataKeys.CONTEXT_ACTIONS`).
- `service/SolutionAppend.java` — сопоставление файлов и формат вставки, без зависимостей от IDE, удобно тестировать.

## Сборка

- Весь плагин не пересобирать: компилировать только изменённые классы и заменять их в копии оригинального jar (команды в `README.md`).
- `javac --release 21`, classpath: оригинальный jar, `lib/*` и `lib/modules/*` из PyCharm, jar из корня.
- `-implicit:none` обязателен, иначе `javac` соберёт и другие декомпилированные классы из `src`.
- Новый класс добавить в список `javac` в `README.md`.
- Декомпилятор ошибается. Пример: `super.init()` вместо `ToolWindowFactory.super.init()`.
- После сборки сравнить jar с оригиналом: отличаться должны только изменённые классы и `localization/`.

## Правила

- Новый текст интерфейса — ключ во всех 10 файлах `src/localization/messages*.properties`. Не-ASCII писать как `\uXXXX`, переводы строк файла сохранять.
- Файлы пользователя менять через `WriteCommandAction` и `Document`, чтобы работал Ctrl+Z. Не перезаписывать их без вопроса.
- Двоичные файлы решения не дописывать.
- Разделитель вставки: `#_____________________________`, перед ним три перевода строки. Формат задан пользователем.
- Имя `.md` и `.html` — имя папки задачи (`task05.md`), а не файла с кодом: в части задач код лежит в `solution.py`.
- Новая версия: собрать в `patched/`, сохранить снимок в `versions/`, обновить `README.md` и `REQUESTS.md`.

## Подводные камни

- IDE загружает все `.jar` из `lib` плагина под любыми именами. Резервная копия там подменяет новую версию.
- Папка установленного плагина: `%APPDATA%\JetBrains\PyCharm2026.2\plugins\hitech-plugin\lib`. Заменять jar только при закрытом PyCharm.
- Плагин отправляет на сервер почти всё из папки задачи, включая созданные `.md` и `.html`.
- Лог IDE: `%LOCALAPPDATA%\JetBrains\PyCharm2026.2\log\idea.log`.

## Состояние

- v1 и v2 проверены в PyCharm пользователем. Вставки v3 найдены в файлах задач. v4 собрана, в PyCharm ещё не проверена.
- Открытый вопрос: для `.json` и `.csv` класть решение отдельным файлом (`data.solution.json`), потому что разделитель `#___` ломает эти форматы. Пользователь пока не ответил.
