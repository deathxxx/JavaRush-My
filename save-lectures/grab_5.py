"""Открывает URL из списка в Chrome и сохраняет HTML/текст заданного элемента.

Установка:  pip install playwright
Запуск:     python grab.py urls.txt --id content
            python grab.py urls.txt --selector "div.article" --format text
"""
import argparse
import hashlib
import re
import sys
import time
from pathlib import Path
from urllib.parse import urlsplit

from playwright.sync_api import Error, Page, TimeoutError, sync_playwright

# Делает шаг вниз. Сначала пробует саму страницу и всех родителей нужного элемента,
# а если прокручивать там нечего, то самый большой блок с собственной прокруткой.
# Возвращает, на сколько пикселей сдвинулось (0 = достигнут низ).
SCROLL_JS = """
(target) => {
  const root = document.scrollingElement || document.documentElement;
  const room = e => e.scrollHeight - e.clientHeight;
  const scrollable = e => /auto|scroll|overlay/.test(getComputedStyle(e).overflowY);
  const list = [root];
  if (document.body && document.body !== root) list.push(document.body);
  for (let e = target; e; e = e.parentElement) {
    if (!list.includes(e) && scrollable(e)) list.push(e);
  }
  if (!list.some(e => room(e) > 2)) {
    let best = null, bestArea = 0;
    for (const e of document.querySelectorAll('body *')) {
      const area = e.clientWidth * e.clientHeight;
      if (area > bestArea && room(e) > 2 && scrollable(e)) { best = e; bestArea = area; }
    }
    if (best) list.push(best);
  }
  for (const e of list) {
    const before = e.scrollTop;
    e.scrollBy({top: Math.min(e.clientHeight, innerHeight) * 0.8, behavior: 'instant'});
    const moved = e.scrollTop - before;
    if (moved >= 1) return moved;
  }
  return 0;
}
"""


def read_urls(path: Path) -> list[str]:
    """По одному URL на строку; пустые строки, # и дубли пропускаются."""
    lines = (line.strip() for line in path.read_text(encoding="utf-8-sig").splitlines())
    return list(dict.fromkeys(l for l in lines if l and not l.startswith("#")))


def file_stem(url: str) -> str:
    """Читаемое имя + хеш URL, чтобы разные адреса не затирали друг друга."""
    parts = urlsplit(url)
    name = re.sub(r"[^\w-]+", "_", f"{parts.netloc}{parts.path}").strip("_")[:80]
    return f"{name}_{hashlib.sha1(url.encode()).hexdigest()[:8]}"


def scroll_down(page: Page, selector: str, pause: float, max_seconds: float) -> tuple[int, bool]:
    """Листает вниз, пока низ не перестанет отодвигаться. Возвращает (пикселей, дошли ли до низа)."""
    deadline = time.monotonic() + max_seconds
    at_bottom = 0
    total = 0
    while at_bottom < 4:  # несколько проверок подряд: даём догрузиться новым порциям
        if time.monotonic() > deadline:
            return round(total), False
        target = page.query_selector(selector)
        moved = page.evaluate(SCROLL_JS, target)
        total += moved
        at_bottom = 0 if moved else at_bottom + 1
        page.wait_for_timeout(pause * 1000)
    return round(total), True


def diagnose(page: Page, selectors: list[str], base: Path) -> None:
    """Печатает, что реально открылось, и сохраняет снимок страницы."""
    try:
        print(f"    открыт адрес: {page.url}")
        print(f"    заголовок:    {page.title()}")
        for sel in selectors:
            counts = [frame.locator(sel).count() for frame in page.frames]
            print(f"    найдено {counts[0]} (в iframe: {sum(counts[1:])}): {sel}")
        base.parent.mkdir(parents=True, exist_ok=True)
        base.with_name(base.name + ".html").write_text(page.content(), encoding="utf-8")
        page.screenshot(path=base.with_name(base.name + ".png"))
        print(f"    снимок и HTML: {base}.png / .html")
    except Error as e:
        print(f"    диагностика не удалась: {str(e).splitlines()[0]}")


def parse_args() -> argparse.Namespace:
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("urls", type=Path, help="файл со списком URL")
    target = p.add_mutually_exclusive_group(required=True)
    target.add_argument("--id", help="id элемента, без #")
    target.add_argument("--selector", help="CSS-селектор")
    p.add_argument("--out", type=Path, default=Path("output"), help="папка для результатов")
    p.add_argument("--format", choices=["html", "text"], default="html")
    p.add_argument("--inner", action="store_true", help="сохранить только содержимое, без самого тега")
    p.add_argument("--wait-for", help="CSS-селектор: дождаться его появления до прокрутки и сохранения")
    p.add_argument("--timeout", type=float, default=30, help="таймаут, сек")
    p.add_argument("--delay", type=float, default=1, help="пауза между страницами, сек")
    p.add_argument("--no-scroll", action="store_true", help="не прокручивать страницу")
    p.add_argument("--scroll-pause", type=float, default=0.5, help="пауза между шагами прокрутки, сек")
    p.add_argument("--scroll-max", type=float, default=120, help="максимум времени на прокрутку страницы, сек")
    p.add_argument("--headless", action="store_true", help="без окна браузера")
    p.add_argument("--force", action="store_true", help="перекачать уже сохранённое")
    p.add_argument("--profile", type=Path, default=Path("chrome-profile"),
                   help="папка профиля: хранит куки и логин между запусками")
    p.add_argument("--login", action="store_true",
                   help="перед стартом открыть первый URL и дождаться ручного входа")
    args = p.parse_args()
    if args.login and args.headless:
        p.error("--login не работает вместе с --headless")
    return args


def main() -> int:
    args = parse_args()
    urls = read_urls(args.urls)
    if not urls:
        print("Список URL пуст")
        return 1

    # [id="..."] вместо #id: работает и с id, которые начинаются с цифры
    if args.id:
        escaped = args.id.replace("\\", "\\\\").replace('"', '\\"')
        selector = f'[id="{escaped}"]'
    else:
        selector = args.selector

    ext = "html" if args.format == "html" else "txt"
    timeout = args.timeout * 1000
    args.out.mkdir(parents=True, exist_ok=True)
    failed = []

    with sync_playwright() as p:
        context = p.chromium.launch_persistent_context(
            str(args.profile.resolve()), channel="chrome", headless=args.headless
        )
        page = context.pages[0] if context.pages else context.new_page()

        if args.login:
            page.goto(urls[0], wait_until="domcontentloaded", timeout=timeout)
            input("Войдите на сайт в окне Chrome и нажмите Enter здесь... ")

        for i, url in enumerate(urls, 1):
            prefix = f"[{i}/{len(urls)}]"
            target = args.out / f"{file_stem(url)}.{ext}"
            if target.exists() and not args.force:
                print(f"{prefix} уже есть: {url}")
                continue
            try:
                response = page.goto(url, wait_until="domcontentloaded", timeout=timeout)
                if response and response.status >= 400:
                    raise RuntimeError(f"HTTP {response.status}")
                element = page.locator(selector).first
                if args.wait_for:
                    page.locator(args.wait_for).first.wait_for(state="attached", timeout=timeout)
                if not args.no_scroll:
                    try:
                        element.wait_for(state="attached", timeout=min(timeout, 5000))
                    except TimeoutError:
                        pass  # элемент может появиться только после прокрутки
                    pixels, finished = scroll_down(page, selector, args.scroll_pause, args.scroll_max)
                    print(f"{prefix} прокручено {pixels} px")
                    if not finished:
                        print(f"{prefix} прокрутка остановлена по --scroll-max, сохраняю что есть")
                element.wait_for(state="attached", timeout=timeout)
                if args.format == "html":
                    content = element.evaluate("(el, inner) => inner ? el.innerHTML : el.outerHTML", args.inner)
                else:
                    content = element.inner_text()
                target.write_text(content, encoding="utf-8")
                print(f"{prefix} OK: {url} -> {target}")
            except (Error, RuntimeError) as e:
                reason = str(e).splitlines()[0]
                failed.append(url)
                print(f"{prefix} ОШИБКА: {url}: {reason}")
                diagnose(page, [x for x in (selector, args.wait_for) if x], args.out / "debug" / file_stem(url))
            page.wait_for_timeout(args.delay * 1000)

        context.close()

    # Файл можно сразу подать на вход для повторного запуска
    failed_file = args.out / "failed.txt"
    if failed:
        failed_file.write_text("\n".join(failed) + "\n", encoding="utf-8")
        print(f"Не удалось: {len(failed)}, список в {failed_file}")
    else:
        failed_file.unlink(missing_ok=True)
    print(f"Готово: {len(urls) - len(failed)} из {len(urls)}")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
