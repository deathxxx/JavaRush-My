#!/usr/bin/env python3
# """
# folder_stats.py — статистика по уровням и таскам в проекте.
# Структура: <язык>/.../levelNN/.../<таск>/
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


def count_today(data):
    """Считает уровни и таски, созданные сегодня (с 00:00 локального времени)."""
    today_start = datetime.now().replace(
        hour=0, minute=0, second=0, microsecond=0
    ).timestamp()
    result = {}
    for lang, info in data.items():
        new_lvls = new_tsks = 0
        for l in info["levels"].values():
            if l["created"] >= today_start:
                new_lvls += 1
            for ts in l["tasks_created"].values():
                if ts >= today_start:
                    new_tsks += 1
        result[lang] = (new_lvls, new_tsks)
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

    # ---- ИТОГО с колонкой «новых за сегодня» ----
    today_stats = count_today(data)

    print("\n" + "=" * 82)
    print("ИТОГО")
    print("=" * 82)
    print(f"  {'язык':<20} {'уровней':>8} {'тасков':>8} "
          f"{'новых за сегодня':>20}")
    print(f"  {'':<20} {'':>8} {'':>8} {'(уровн./таск.)':>20}")
    print("-" * 82)

    for lang, nl, nt in summary:
        nlv, ntk = today_stats.get(lang, (0, 0))
        today_str = f"+{nlv} / +{ntk}" if (nlv or ntk) else "—"
        print(f"  {lang:<20} {nl:>8} {nt:>8} {today_str:>20}")

    g_lvl = sum(v[0] for v in today_stats.values())
    g_tsk = sum(v[1] for v in today_stats.values())
    g_today = f"+{g_lvl} / +{g_tsk}" if (g_lvl or g_tsk) else "—"
    print("-" * 82)
    print(f"  {'ВСЕГО':<20} {grand_levels:>8} {grand_tasks:>8} {g_today:>20}")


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
    ap = argparse.ArgumentParser()
    ap.add_argument("root", help="Папка с языками")
    ap.add_argument("--level-prefix", default="level")
    ap.add_argument("--days", type=int)
    ap.add_argument("--show-tasks", action="store_true")
    ap.add_argument("--no-diff", action="store_true")
    ap.add_argument("--reset", action="store_true")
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