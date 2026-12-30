# #!/usr/bin/env python3
# """
# folder_stats.py — статистика по уровням и таскам в проекте.
#
# Структура: <язык>/.../levelNN/.../<таск>/
#     golang/core/level01/task01/
#     python/level01/task01/              (без core — тоже работает)
#     chatgptapp/v1/day03/exercise01/     (если префиксы другие — см. флаги)
#
# Запуск:
#     python folder_stats.py "C:\\Users\\esyrygin\\javarush\\2484112\\javarush-project\\src\\ru\\javarush"
#     python folder_stats.py . --show-tasks
#     python folder_stats.py . --days 7
#     python folder_stats.py . --reset
# """

import argparse
import json
import os
import sys
from datetime import datetime, timedelta
from pathlib import Path

STATE_NAME = ".folder_stats_state.json"


def creation_time(p: Path) -> float:
    st = p.stat()
    return getattr(st, "st_birthtime", st.st_ctime)


def find_levels(language_dir: Path, level_prefix: str):
    """Все папки level* внутри языка (любая глубина). Внутрь level* не спускаемся."""
    levels = []
    for dirpath, dirnames, _ in os.walk(language_dir):
        keep = []
        for d in dirnames:
            if d.startswith("."):
                continue
            if d.lower().startswith(level_prefix.lower()):
                levels.append(Path(dirpath) / d)
            else:
                keep.append(d)
        dirnames[:] = keep
    return sorted(levels, key=lambda p: (str(p.parent), p.name))


def get_tasks(level_dir: Path, level_prefix: str):
    """Таски = видимые подпапки уровня (кроме вложенных level*)."""
    return [
        d for d in sorted(level_dir.iterdir())
        if d.is_dir()
        and not d.name.startswith(".")
        and not d.name.lower().startswith(level_prefix.lower())
    ]


def scan(root: Path, level_prefix: str):
    result = {}
    for lang in sorted(root.iterdir(), key=lambda p: p.name.lower()):
        if not lang.is_dir() or lang.name.startswith("."):
            continue
        levels = {}
        for lvl in find_levels(lang, level_prefix):
            tasks = get_tasks(lvl, level_prefix)
            rel = str(lvl.relative_to(lang))
            levels[rel] = {
                "created": creation_time(lvl),
                "tasks": [t.name for t in tasks],
                "tasks_created": {t.name: creation_time(t) for t in tasks},
            }
        result[lang.name] = {"path": str(lang), "levels": levels}
    return result


def load_state(path: Path):
    if not path.exists():
        return None
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except Exception:
        return None


def save_state(path: Path, data):
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2),
                    encoding="utf-8")


def report(data, since_ts=None, days_label="", show_tasks=False):
    def lvl_visible(lvl):
        return since_ts is None or lvl["created"] >= since_ts

    def tasks_visible(lvl):
        if since_ts is None:
            return lvl["tasks"]
        return [t for t in lvl["tasks"]
                if lvl["tasks_created"][t] >= since_ts]

    print("=" * 62)
    print("СТАТИСТИКА ПО ЯЗЫКАМ")
    if since_ts is not None and days_label:
        print(f"(только созданное за последние {days_label})")
    print("=" * 62)

    summary = []
    grand_levels = grand_tasks = 0

    for lang, info in data.items():
        visible = {rel: l for rel, l in info["levels"].items() if lvl_visible(l)}
        n_levels = len(visible)
        n_tasks = sum(len(tasks_visible(l)) for l in visible.values())
        summary.append((lang, n_levels, n_tasks))
        grand_levels += n_levels
        grand_tasks += n_tasks

        print(f"\n=== {lang} ===")
        print(f"  Путь:    {info['path']}")
        if n_levels == 0:
            print("  (уровней не найдено)")
            continue
        print(f"  Уровней: {n_levels}")
        print(f"  Тасков:  {n_tasks}")
        for rel, l in visible.items():
            tasks = tasks_visible(l)
            date = datetime.fromtimestamp(l["created"]).strftime("%Y-%m-%d")
            print(f"    {rel:<32} {len(tasks):>3} тасков   ({date})")
            if show_tasks and tasks:
                print(f"      {', '.join(tasks)}")

    print("\n" + "=" * 62)
    print("ИТОГО")
    print("=" * 62)
    print(f"  {'язык':<20} {'уровней':>8} {'тасков':>8}")
    for lang, nl, nt in summary:
        print(f"  {lang:<20} {nl:>8} {nt:>8}")
    print(f"  {'ВСЕГО':<20} {grand_levels:>8} {grand_tasks:>8}")


def diff(old, new):
    added_levels, added_tasks = {}, {}
    for lang, info in new.items():
        old_levels = old.get(lang, {}).get("levels", {})
        for rel, l in info["levels"].items():
            if rel not in old_levels:
                added_levels.setdefault(lang, []).append((rel, l["created"]))
            else:
                old_t = set(old_levels[rel]["tasks"])
                for t in l["tasks"]:
                    if t not in old_t:
                        added_tasks.setdefault(lang, []).append((rel, t))
    return added_levels, added_tasks


def report_diff(old, new):
    added_l, added_t = diff(old, new)
    if not added_l and not added_t:
        print("\n=== С прошлого запуска ничего нового ===")
        return

    print("\n=== НОВОЕ С ПРОШЛОГО ЗАПУСКА ===")
    if added_l:
        print(f"Новых уровней: {sum(len(v) for v in added_l.values())}")
        for lang, items in added_l.items():
            for rel, ts in items:
                print(f"  + {lang}/{rel}  "
                      f"({datetime.fromtimestamp(ts):%Y-%m-%d %H:%M})")
    if added_t:
        print(f"Новых тасков: {sum(len(v) for v in added_t.values())}")
        for lang, items in added_t.items():
            for rel, t in items:
                print(f"  + {lang}/{rel}/{t}")


def main():
    ap = argparse.ArgumentParser(
        description="Уровни/таски по всем языковым папкам. "
                    "Языки — видимые подпапки указанного корня."
    )
    ap.add_argument("root",
        help="Папка, где лежат языки (golang, python, chatgptapp, system, ...)")
    ap.add_argument("--level-prefix", default="level",
        help="Префикс уровней (по умолчанию 'level')")
    ap.add_argument("--days", type=int, help="Только за последние N дней")
    ap.add_argument("--show-tasks", action="store_true",
        help="Показать имена тасков")
    ap.add_argument("--no-diff", action="store_true",
        help="Не сравнивать с прошлым запуском")
    ap.add_argument("--reset", action="store_true",
        help="Забыть прошлое состояние")
    args = ap.parse_args()

    root = Path(args.root).resolve()
    if not root.is_dir():
        print(f"Ошибка: {root} не папка", file=sys.stderr)
        sys.exit(1)

    since = None
    days_label = ""
    if args.days:
        since = (datetime.now() - timedelta(days=args.days)).timestamp()
        days_label = f"{args.days} дн."

    data = scan(root, args.level_prefix)

    if len(data) == 1 and not any(info["levels"] for info in data.values()):
        print("Внимание: ни в одной подпапке не найдено level*. "
              "Проверьте путь — возможно, корень нужно указать глубже.",
              file=sys.stderr)

    report(data, since_ts=since, days_label=days_label,
           show_tasks=args.show_tasks)

    state_path = root / STATE_NAME
    if not args.no_diff:
        old = None if args.reset else load_state(state_path)
        if old is not None:
            report_diff(old, data)
        else:
            print(f"\n(Первый запуск — состояние сохранено в {STATE_NAME})")

    save_state(state_path, data)


if __name__ == "__main__":
    main()