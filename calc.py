#!/usr/bin/env python3
# """
# folder_stats.py — статистика по структуре <язык>/core/levelNN/taskMM.
#
# Использование:
#     python folder_stats.py "C:\Users\esyrygin\javarush\2484112\javarush-project"
#     python folder_stats.py . --days 7          # только созданное за 7 дней
#     python folder_stats.py . --show-tasks      # показать имена тасков
# """

import argparse
import os
import sys
from datetime import datetime, timedelta
from pathlib import Path


def creation_time(p: Path) -> float:
    """Время создания папки (Windows — st_ctime, macOS — st_birthtime)."""
    st = p.stat()
    if hasattr(st, "st_birthtime"):
        return st.st_birthtime
    return st.st_ctime


def find_core_dirs(root: Path):
    """Все папки с именем 'core' (регистронезависимо, без скрытых)."""
    cores = []
    for dirpath, dirnames, _ in os.walk(root):
        # пропускаем скрытые (например .git, .idea, .vscode)
        dirnames[:] = [d for d in dirnames if not d.startswith(".")]
        for d in dirnames:
            if d.lower() == "core":
                cores.append(Path(dirpath) / d)
    return sorted(cores)


def analyze_core(core_dir: Path, since_ts: float | None = None):
    """Возвращает список уровней с задачами."""
    levels = []
    for entry in sorted(core_dir.iterdir(), key=lambda p: p.name.lower()):
        if not entry.is_dir() or not entry.name.lower().startswith("level"):
            continue
        lvl_ct = creation_time(entry)
        if since_ts is not None and lvl_ct < since_ts:
            continue

        tasks = []
        for t in sorted(entry.iterdir(), key=lambda p: p.name.lower()):
            if not t.is_dir() or not t.name.lower().startswith("task"):
                continue
            t_ct = creation_time(t)
            if since_ts is not None and t_ct < since_ts:
                continue
            tasks.append({"name": t.name, "created": t_ct})

        levels.append({"name": entry.name, "created": lvl_ct, "tasks": tasks})
    return levels


def main():
    parser = argparse.ArgumentParser(description="Статистика папок levelXX/taskYY.")
    parser.add_argument("root", nargs="?", default=".", help="Корневая папка проекта")
    parser.add_argument("--days", type=int,
                        help="Учитывать только созданные за последние N дней")
    parser.add_argument("--show-tasks", action="store_true",
                        help="Показывать имена тасков")
    args = parser.parse_args()

    root = Path(args.root).resolve()
    if not root.is_dir():
        print(f"Ошибка: {root} не является папкой", file=sys.stderr)
        sys.exit(1)

    since_ts = None
    if args.days:
        since_ts = (datetime.now() - timedelta(days=args.days)).timestamp()

    cores = find_core_dirs(root)
    if not cores:
        print("Папки 'core' не найдены.")
        return

    grand_levels = 0
    grand_tasks = 0
    summary = []

    for core in cores:
        language = core.parent.name
        levels = analyze_core(core, since_ts)
        total_tasks = sum(len(l["tasks"]) for l in levels)

        grand_levels += len(levels)
        grand_tasks += total_tasks
        summary.append((language, len(levels), total_tasks))

        print(f"\n=== Язык: {language} ===")
        print(f"  Путь:    {core}")
        print(f"  Уровней: {len(levels)}")
        print(f"  Тасков:  {total_tasks}")
        for l in levels:
            cdate = datetime.fromtimestamp(l["created"]).strftime("%Y-%m-%d %H:%M")
            print(f"    {l['name']:<8} {len(l['tasks']):>3} тасков   "
                  f"(создан {cdate})")
            if args.show_tasks and l["tasks"]:
                print("      " + ", ".join(t["name"] for t in l["tasks"]))

    # Сводная таблица
    print("\n=== СВОДКА ПО ЯЗЫКАМ ===")
    print(f"  {'язык':<15} {'уровней':>8} {'тасков':>8}")
    for lang, lvls, tsks in summary:
        print(f"  {lang:<15} {lvls:>8} {tsks:>8}")
    print(f"  {'ИТОГО':<15} {grand_levels:>8} {grand_tasks:>8}")


if __name__ == "__main__":
    main()