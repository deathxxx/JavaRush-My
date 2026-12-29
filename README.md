# Доработка плагина (plugin-main 251.1.281)

В плагин добавлены три кнопки: две копируют условие задачи, третья вставляет готовое решение в файлы задачи.
Плагин декомпилирован, изменены только нужные классы, остальное содержимое jar взято из оригинала.

## Что добавлено

| Кнопка | Где находится | Что делает |
|---|---|---|
| **Копировать в буфер** | заголовок панели «Условие» | Копирует заголовок, условие и требования обычным текстом |
| **Копировать и сохранить в .md и .html** | там же | Копирует текст и создаёт в папке задачи файлы `task<номер>.md` и `task<номер>.html` |
| **Вставить решение в конец файлов задачи** | панель инструментов diff-окна, которое открывает «Решение» | Комментирует старое содержимое файла задачи и дописывает в конец файл решения |

### Копирование и сохранение условия

- Пока условие не загружено, кнопки неактивны.
- Имя берётся от папки задачи: для `level07\task05\solution.py` получатся `task05.md` и `task05.html`.
- Файлы с кодом кнопка сохранения не меняет.
- Если `.md` или `.html` уже есть и отличаются, плагин спросит, перезаписать ли их.
- Если папка задачи не найдена, текст только копируется.

### Вставка решения

Обрабатываются все файлы решения с любым расширением. Всё, что было в файле, комментируется, затем после трёх переводов строки идут разделитель и решение. Для `.py`:

```
# <старый код>



#_____________________________
<содержимое файла из решения>
```

Вид комментария выбирается по расширению:

| Файлы | Старый код | Разделитель |
|---|---|---|
| `.py`, `.sh`, `.yml`, `.toml`, `.rb`, `.r`, `.ps1`, `.properties`, `.env`, `Dockerfile`, `requirements.txt` и подобные | `# ` в каждой строке | `#____` |
| `.java`, `.kt`, `.js`, `.ts`, `.c`, `.cpp`, `.cs`, `.go`, `.rs`, `.scss` и подобные | `// ` в каждой строке | `// #____` |
| `.sql`, `.lua`, `.hs` | `-- ` в каждой строке | `-- #____` |
| `.ini` | `; ` в каждой строке | `; #____` |
| `.bat`, `.cmd` | `REM ` в каждой строке | `REM #____` |
| `.css` | один блок `/* … */` | `/* #____ */` |
| `.html`, `.xml`, `.svg`, `.vue`, `.md` | один блок `<!-- … -->` | `<!-- #____ -->` |
| `.json`, `.csv`, `.txt`, неизвестные | не меняется | `#____` |

- Пустые строки не комментируются. Первая строка `#!/bin/bash` остаётся на месте.
- В `.css` и `.html` старые комментарии внутри блока получают пробел (`*/` → `* /`), иначе они закрыли бы блок раньше времени.
- Если решение уже вставлено версией v3 или v4, повторное нажатие закомментирует старый код над ним.
- Полный список расширений — в `service\CommentStyle.java`.
- Файлы сопоставляются по пути внутри папки задачи. Если пути не совпали, то по уникальному имени.
- Если такого файла в папке задачи нет, он создаётся с содержимым решения, без разделителя. Так же заполняется пустой файл.
- Двоичные файлы (`.xlsx`, картинки) и файлы, которые сервер отдал только ссылкой, пропускаются. Их список будет в уведомлении.
- Файлы сразу сохраняются, вставку можно отменить через Ctrl+Z.
- Решение, которое уже стоит в конце файла, повторно не вставляется.

## Важно

- **Доработка для личного использования.** Распространять изменённый плагин без разрешения авторов нельзя.
- **Файлы `.md` и `.html` уходят на сервер** вместе с решением при нажатии «Проверить». Как на них реагирует проверка, неизвестно.
- **Файлы `.json`, `.csv` и `.txt` не комментируются:** в этих форматах нет комментариев. Старое содержимое остаётся, а разделитель `#___` ломает `.json` и добавляет лишние строки в `.csv`. После вставки такие файлы нужно поправить.
- **В `.xml` решение может не разобраться,** если оно начинается с `<?xml …?>`: эта строка должна быть первой в файле, а перед ней окажется комментарий.
- **Решение вставляется рабочим кодом.** При запуске выполнится только оно, на проверку уйдёт весь файл вместе с закомментированным старым кодом.
- **Обновление плагина затрёт доработку.** Для новой версии плагина правки нужно переносить и собирать заново.

## Подготовка (pre-setup)

Шаги 1–2 нужны перед установкой. Шаги 3–5 — для диагностики и новых правок. Команды — для PowerShell.

### 1. Что понадобится

- Для установки: PyCharm 2026.2 с плагином JavaRush 251.1.281.
- Для сборки: JDK 17 (`jar`, `javap`, `jcmd`), Vineflower для декомпиляции. `javac` берётся из PyCharm.

Перед установкой закройте PyCharm и отключите автообновление плагинов, чтобы правки не затёрлись.

### 2. Найти папку плагина

Плагины, установленные вручную, лежат в `%APPDATA%\JetBrains\PyCharm<версия>\plugins`. Папка этого плагина называется `hitech-plugin`, поэтому поиск по слову `rush` её не находит. Искать нужно по имени jar:

```powershell
Get-ChildItem "$env:APPDATA\JetBrains\*\plugins\*\lib\plugin-main-*.jar" | Select-Object FullName
```

В `lib` должны быть только `plugin-main-251.1.281.jar` и `plugin-main-251.1.281-searchableOptions.jar`, без лишних копий `plugin-main`.

| Что | Имя |
|---|---|
| id плагина | `com.hitechrush.javarush` |
| Название в списке плагинов | JavaRush |
| Папка | `hitech-plugin` |
| Пакет с кодом | `com.homework.plugin` |

### 3. Проверить, что плагин загрузился

В PyCharm: **Help → Show Log in Explorer**, в `idea.log` найдите `Loaded custom plugins`. Или командой:

```powershell
Select-String 'Loaded custom plugins' "$env:LOCALAPPDATA\JetBrains\PyCharm2026.2\log\idea.log" | Select-Object -Last 1
```

В строке должно быть `JavaRush (251.1.281)`. Номер у оригинала и доработки одинаковый, поэтому доработку проверяйте по наличию кнопок.

### 4. Найти класс, который отвечает за панель

Боковые панели создают классы, реализующие `ToolWindowFactory`, в методе `createToolWindowContent()`. Они указаны в `META-INF\plugin.xml`:

| Панель | Сторона | Класс |
|---|---|---|
| `Tasks` | слева | `com.homework.plugin.toolwindow.TaskViewToolWindowFactory` |
| `Condition` | справа | `com.homework.plugin.toolwindow.ConditionToolWindowFactory` |

В каком jar лежит класс (больше одного jar в ответе — признак лишней копии):

```powershell
$lib = "$env:APPDATA\JetBrains\PyCharm2026.2\plugins\hitech-plugin\lib"
Get-ChildItem $lib -Filter *.jar | ForEach-Object {
  $jar = $_.Name
  tar -tf $_.FullName | Select-String 'ToolWindowFactory' | ForEach-Object { "$jar -> $_" }
}
```

Узнать класс элемента прямо в интерфейсе: **Help → Edit Custom Properties**, добавить `idea.is.internal=true`, перезапустить PyCharm, включить **Tools → Internal Actions → UI → UI Inspector** и нажать Ctrl+Alt+клик по элементу.

### 5. Дополнительная диагностика

- **Классы в памяти.** Сначала откройте панель: её содержимое может создаваться при первом открытии. Вторая команда ненадолго приостанавливает IDE.

  ```powershell
  $jcmd = "C:\Program Files\Java\jdk-17\bin\jcmd.exe"
  & $jcmd -l
  & $jcmd <pid> GC.class_histogram | Select-String 'com.homework.plugin'
  ```

  Если открыто несколько IDE, в списке будет несколько `com.intellij.idea.Main`. PID PyCharm покажет `Get-Process pycharm64`.
- **Журнал загрузки классов.** Создайте папку `C:\Temp`, в **Help → Edit Custom VM Options** добавьте `-Xlog:class+load=info:file=C:/Temp/classload.log`, перезапустите PyCharm и ищите в журнале `com.homework.plugin`. После проверки строку уберите: файл быстро растёт.
- **Какие файлы читает плагин.** Process Monitor с фильтром `Process Name is pycharm64.exe`, `Operation is CreateFile` и `ReadFile`.
- **Версия Java классов.** У плагина `major version: 65`, то есть Java 21, поэтому при сборке указан `--release 21`:

  ```powershell
  & "C:\Program Files\Java\jdk-17\bin\javap.exe" -v -cp "D:\java\lib\plugin-main-251.1.281.jar" com.homework.plugin.toolwindow.ConditionToolWindowFactory | Select-String 'major'
  ```
- **Ошибки после замены классов.** Ищите в `idea.log` имя класса, `VerifyError` или `NoSuchMethodError`.

## Установка

1. Закрыть PyCharm.
2. Скопировать с заменой `patched\plugin-main-251.1.281.jar` в
   `%APPDATA%\JetBrains\PyCharm2026.2\plugins\hitech-plugin\lib\`.
3. Запустить PyCharm.

Не храните в этой папке резервные копии `.jar`: IDE загружает все jar из `lib` под любыми именами, и может сработать старая версия.
Чтобы вернуть исходный плагин, скопируйте туда же `plugin-main-251.1.281.jar` из корня этой папки.

## Версии

В каждой папке лежат jar и исходники.

| Папка | Содержимое | Проверка в PyCharm |
|---|---|---|
| `versions\v1-copy-button` | копирование условия | кнопка появилась |
| `versions\v2-copy-and-save` | + сохранение в `.md` и `.html` | кнопка появилась |
| `versions\v3-insert-solution` | + вставка решения в `.py` | вставки есть в файлах задач |
| `versions\v4-all-files` | вставка во все файлы решения; имена `.md` и `.html` по папке задачи | ещё не проверялась |
| `versions\v5-comment-old` | + старое содержимое и разделитель комментируются по расширению файла | ещё не проверялась |

`patched\` содержит последнюю версию (сейчас v5), `plugin-main-251.1.281.jar` в корне — неизменённый оригинал.

## Изменения в исходниках

Пути указаны от `src\com\homework\plugin\`.

| Файл | Изменение |
|---|---|
| `toolwindow\ConditionToolWindowFactory.java` | подключены две кнопки; исправлена ошибка декомпиляции: `super.init` → `ToolWindowFactory.super.init` |
| `toolwindow\CopyConditionAction.java` | новый: кнопка копирования |
| `toolwindow\SaveConditionAction.java` | новый: кнопка сохранения |
| `toolwindow\ConditionText.java` | новый: сборка обычного текста, Markdown и HTML |
| `toolwindow\ConditionMarkdown.java` | новый: перевод HTML в Markdown |
| `service\CorrectSolutionService.java` | в diff-окно добавлена кнопка вставки |
| `service\InsertSolutionAction.java` | новый: кнопка вставки решения |
| `service\SolutionAppend.java` | новый: сопоставление файлов решения и формат вставки |
| `service\CommentStyle.java` | новый: вид комментария по расширению файла |

В `src\localization\*.properties` добавлены ключи `condition.copy`, `condition.save*` и `solution.insert*` на всех 9 языках.

## Сборка

Исходники получены так:

```
java -jar vineflower.jar plugin.jar src
```

Весь плагин пересобирать не нужно: компилируются только изменённые классы и заменяются в копии оригинального jar.
Нужны PyCharm 2026.2 (его `javac` и библиотеки) и JDK 17 (утилита `jar`). Команды для PowerShell:

```powershell
$root  = "D:\java\lib"
$jbr   = "C:\Program Files\JetBrains\PyCharm2026.2"
$jar   = "C:\Program Files\Java\jdk-17\bin\jar.exe"
$build = "$env:TEMP\hitech-plugin-build"

New-Item -ItemType Directory -Force "$build\classes" | Out-Null
Copy-Item "$root\plugin-main-251.1.281.jar" "$build\plugin-main-251.1.281.jar" -Force

Set-Location "$root\src"
$tw  = "com\homework\plugin\toolwindow"
$svc = "com\homework\plugin\service"
$cp  = "$root\plugin-main-251.1.281.jar;$jbr\lib\*;$jbr\lib\modules\*;$root\*"
& "$jbr\jbr\bin\javac.exe" --release 21 -encoding UTF-8 -g -proc:none -implicit:none -cp $cp -d "$build\classes" `
  "$tw\ConditionToolWindowFactory.java" "$tw\ConditionText.java" "$tw\ConditionMarkdown.java" `
  "$tw\CopyConditionAction.java" "$tw\SaveConditionAction.java" `
  "$svc\CorrectSolutionService.java" "$svc\InsertSolutionAction.java" "$svc\SolutionAppend.java" "$svc\CommentStyle.java"

& $jar uf "$build\plugin-main-251.1.281.jar" -C "$build\classes" com -C "$root\src" localization
```

Готовый jar появится в `%TEMP%\hitech-plugin-build`. Если добавляете новый класс, допишите его в список для `javac`.
