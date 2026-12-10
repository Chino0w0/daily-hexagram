"""离线移动端原型验收，在临时浏览器配置中运行，不改现有手记。

依赖：python -m pip install playwright
默认浏览器：python -m playwright install chromium
运行：python tests/browser_smoke.py index.html
使用已安装的 Chrome：python tests/browser_smoke.py index.html --channel chrome
"""
from __future__ import annotations

import argparse
from datetime import datetime, timezone, timedelta
import json
import re
from pathlib import Path

try:
    from playwright.sync_api import Page, sync_playwright
except ImportError:
    raise SystemExit("此项浏览器检查为可选依赖；请先运行 python -m pip install playwright。")


def mobile(browser, width=360):
    return browser.new_context(
        viewport={"width": width, "height": 800}, device_scale_factor=1,
        is_mobile=True, has_touch=True, locale="zh-CN", timezone_id="Asia/Shanghai",
    )


def viewport_check(page: Page, expected_width: int):
    info = page.evaluate("""() => ({
      view: innerWidth, body: document.body.scrollWidth,
      doc: document.documentElement.scrollWidth
    })""")
    assert abs(info["view"] - expected_width) <= 1, (expected_width, info)
    assert info["body"] <= expected_width + 1 and info["doc"] <= expected_width + 1, info


TONGREN_LINES = [
    r"同人于门.*无咎", r"同人于宗.*吝", r"伏戎于莽.*升其高陵.*三岁不兴",
    r"乘其[庸墉].*弗克攻.*吉", r"同人.*先号[啕咷]而后笑.*大师克相遇", r"同人于郊.*无悔",
]


def observe(page: Page):
    log = {"exceptions": [], "network": []}
    page.on("pageerror", lambda err: log["exceptions"].append(str(err)))
    page.on("request", lambda req: log["network"].append(req.url) if req.url.startswith(("http://", "https://")) else None)
    return log


def body_text(page: Page):
    return page.locator("body").inner_text()


def tab(page: Page, name: str):
    page.locator(f".nav-btn[data-tab='{name}']").click()


def hero(page: Page):
    return page.locator(".hero h2").inner_text().strip()


def library_open(page: Page, query: str):
    tab(page, "library")
    page.locator(".search input").fill(query)
    result = page.locator(".lib-item")
    assert result.count() == 1, (query, result.all_text_contents())
    result.click()


def yao_open(page: Page):
    panel = page.locator("details.yao-panel, .yao-panel details")
    if panel.get_attribute("open") is None:
        panel.locator("summary").click()
    return panel.inner_text()


def check_library_and_lines(page: Page, width: int):
    tab(page, "library")
    search = page.locator(".search input")
    search.fill("")
    assert page.locator(".lib-item").count() == 64
    viewport_check(page, width)
    search.fill("不存在的卦名")
    assert page.locator(".lib-item").count() == 0
    search.fill("第十三卦")
    page.locator(".lib-item").click()
    assert "同人" in hero(page)
    assert len(page.locator(".summary-text").inner_text()) >= 10
    readings = page.locator(".methods .method")
    assert readings.count() == 4
    for name, excerpt in [("卦辞", "同人于野"), ("彖曰", "柔得位得中"), ("象曰", "君子以类族辨物"), ("河洛理数", "吉")]:
        readings.filter(has_text=name).click()
        assert excerpt in page.locator(".method-body").inner_text(), name
    yao_text = yao_open(page)
    shown_lines = page.locator(".yao-list li > span").all_text_contents()
    assert len(shown_lines) == 6
    for place, (pattern, line) in enumerate(zip(TONGREN_LINES, shown_lines), start=1):
        assert re.search(pattern, line, re.DOTALL), (place, pattern, line)
    assert "用九" not in yao_text and "用六" not in yao_text, yao_text
    assert page.locator(".yao-list li b").all_text_contents() == ["初九","六二","九三","九四","九五","上九"]
    assert page.locator(".line-btn .line-name").all_text_contents() == ["上九","九五","九四","九三","六二","初九"]
    for kind, expected, fragment, explanation in [
            ("互卦", "姤", "女壮", "作下卦"), ("综卦", "大有", "元亨", "上下倒置"), ("错卦", "师", "丈人", "逐爻")]:
        library_open(page, "同人")
        linked = page.locator(".relation").filter(has_text=kind)
        assert expected in linked.inner_text(), (kind, expected)
        linked.click()
        assert expected in hero(page), (kind, hero(page))
        assert fragment in page.locator(".method-body").inner_text(), (expected, fragment)
        assert explanation in page.locator(".source-path").inner_text()
        page.locator("[data-act=back]").click()
        assert "同人" in hero(page)
    # Renderer stacks the uppermost line first, so the initial line is the final visual row.
    for visual_row, expected in enumerate(["泽火革", "离为火", "风火家人", "天雷无妄", "乾为天", "天山遁"]):
        library_open(page, "天火同人")
        lines = page.locator(".line-btn")
        assert lines.count() == 6
        lines.nth(visual_row).click()
        assert expected in hero(page), (visual_row, hero(page))
        lines.nth(visual_row).click()
        assert "同人" in hero(page)
    for query, phrase, additional, excluded in [
            ("１", "乾", "见群龙无首", "用六"), ("第二卦", "坤", "利永贞", "用九")]:
        library_open(page, query)
        assert phrase in hero(page)
        yao_text = yao_open(page)
        assert additional in yao_text and excluded not in yao_text, yao_text
    viewport_check(page, width)


def set_day(page: Page, year: int, month: int, day: int):
    # UTC is still the preceding date at 00:05 in Shanghai.
    page.clock.set_fixed_time(datetime(year, month, day, 0, 5, tzinfo=timezone(timedelta(hours=8))))


def all_reading_views(page: Page):
    # Exercise the actual front door and rendering events for every catalogue item.
    errors = page.evaluate("""() => {
      const issues = [];
      for (let id = 1; id <= 64; id++) {
        document.querySelector(".nav-btn[data-tab=library]").click();
        const input = document.querySelector(".search input");
        input.value = String(id); input.dispatchEvent(new Event("input", {bubbles:true}));
        const results = document.querySelectorAll(".lib-item");
        if (results.length !== 1) { issues.push([id, "catalog", results.length]); continue; }
        const expected = results[0].querySelector(".lib-name").textContent.trim();
        results[0].click();
        if (document.querySelector(".hero h2").textContent.trim() !== expected) issues.push([id, "title"]);
        if (document.querySelector(".summary-text").textContent.trim().length < 8) issues.push([id, "summary"]);
        if (document.querySelectorAll(".relation").length !== 3) issues.push([id, "relations"]);
        const lines = Array.from(document.querySelectorAll(".yao-list li > span"), e => e.textContent.trim());
        if (lines.length !== 6 || lines.some(t => !t || t.includes("原文待补"))) issues.push([id, "yaoci"]);
        if (document.querySelectorAll(".extra-line").length !== (id === 1 || id === 2 ? 1 : 0)) issues.push([id,"extra"]);
        for (const method of document.querySelectorAll(".methods .method")) {
          method.click();
          const pt = document.querySelector("#method-panel > p");
          if (!pt || !pt.textContent.trim() || /此处暂缺|资料尚待校核/.test(pt.textContent)) issues.push([id, method.textContent]);
        }
      }
      return issues;
    }""")
    assert not errors, errors


def storage(page: Page):
    return page.evaluate("() => Object.fromEntries(Object.keys(localStorage).map(k => [k, localStorage[k]]))")


def record(page: Page, date: str):
    date_rows = [v for k, v in storage(page).items() if k.endswith(":" + date)]
    assert len(date_rows) == 1, (date, date_rows)
    return json.loads(date_rows[0])


def check_daily_calendar(page: Page, width: int):
    tab(page, "today")
    today = "2026-12-31"
    draw_button = page.locator("[data-act=draw]")
    assert draw_button.is_visible()
    # Deliver a user's two close taps while the first draw is still settling.
    draw_button.evaluate("el => { el.click(); el.click(); }")
    page.locator("[data-act=journal-today]").wait_for()
    original_name, snapshot = hero(page), storage(page)
    drawn = record(page, today)
    assert len(snapshot) == 1 and not page.locator("[data-act=draw]").count()
    assert len(drawn["drawnAt"]) > 10 and drawn["drawnAt"].startswith("2026-12-30T")

    library_open(page, "同人")
    page.locator(".line-btn").last.click()
    assert hero(page) == "天山遁"
    page.locator(".relation").first.click()
    tab(page, "today")
    assert storage(page) == snapshot and hero(page) == original_name

    tab(page, "calendar")
    viewport_check(page, width)
    active = page.locator(".day.today")
    assert active.get_attribute("data-day") == today
    grade = active.locator(".day-tag").inner_text()
    assert grade in {"吉", "凶", "小吉"} and grade == drawn["bookGrade"]
    assert page.locator(".day-tag").count() == 1
    assert active.locator(".day-daynote").count() == 0
    assert page.locator(".record-name").inner_text() == original_name
    note = "今天我先听了同伴的不同意见。\n明天还想再试一次。"
    self_grade = "凶" if grade != "凶" else "吉"
    page.locator(".grade-option").filter(has_text=re.compile("^" + self_grade + "$")).click()
    page.locator("#note").fill(note)
    page.get_by_role("button", name="保存手记").click()
    saved = record(page, today)
    assert saved["hexagramId"] == drawn["hexagramId"] and saved["bookGrade"] == grade
    assert saved["note"] == note and saved["personalGrade"] == self_grade
    assert active.locator(".day-tag").inner_text() == grade
    assert active.locator(".day-daynote").count() == 1
    page.reload(wait_until="load")
    assert hero(page) == original_name and not page.locator("[data-act=draw]").count()
    tab(page, "calendar")
    assert page.locator("#note").input_value() == note
    assert page.locator("input[name=personalGrade]:checked").input_value() == self_grade
    assert page.locator(".day.today .day-tag").inner_text() == grade

    # Move to a new local day/month/year inside this disposable browser only.
    set_day(page, 2027, 1, 1)
    page.reload(wait_until="load")
    assert page.locator("[data-act=draw]").is_visible() and hero(page) == "天火同人"
    tab(page, "calendar")
    assert "2027年1月" in page.locator(".month-title").inner_text()
    assert not page.locator(".day.today .day-tag").count() and page.locator("#note").input_value() == ""
    page.get_by_role("button", name="上个月").click()
    page.locator("[data-day='2026-12-31']").click()
    assert page.locator("#note").input_value() == note
    assert page.locator(".record-name").inner_text() == original_name
    page.locator("[data-act=open-record]").click()
    assert hero(page) == original_name and today in page.locator(".source-path").inner_text()
    old_label = page.locator(".date-line").inner_text()
    assert "2026年12月31日" in old_label or "查阅日" in old_label, old_label
    page.locator("[data-act=back]").click()
    page.locator("[data-act=cal-today]").click()
    next_note = "新年的早晨，先记一笔感受。"
    page.locator("#note").fill(next_note)
    page.get_by_role("button", name="保存手记").click()
    next_day = "2027-01-01"
    assert record(page, next_day)["hexagramId"] is None
    page.locator("[data-act=draw-from-cal]").click()
    page.locator("[data-act=journal-today]").wait_for()
    second = record(page, next_day)
    assert 1 <= second["hexagramId"] <= 64 and second["note"] == next_note
    assert len(storage(page)) == 2 and record(page, today) == saved
    print(f"日期、起卦、手记、刷新和跨年通过：{today}，{original_name}，日签为{grade}，自评为{self_grade}。")


def show_each_grade(page: Page):
    # The main test used unmodified browser randomness. Here choose a repeatable draw
    # for each content grade to check all three calendar labels in one month.
    for day, tag in enumerate(["吉", "小吉", "凶"], start=2):
        set_day(page, 2027, 1, day)
        page.reload(wait_until="load")
        picked = page.evaluate("""tag => {
          const match = YI_ENGINE.list.find(h => YI_READINGS[h.id].calendarTag === tag);
          if (!match) return null;
          const original = crypto.getRandomValues;
          crypto.getRandomValues = a => {
            crypto.getRandomValues = original;
            a.fill(match.id - 1); return a;
          };
          return match.title;
        }""", tag)
        assert picked, tag
        page.locator("[data-act=draw]").click()
        page.locator("[data-act=journal-today]").wait_for()
        assert hero(page) == picked
        tab(page, "calendar")
        assert page.locator(".day.today .day-tag").inner_text() == tag
    assert set(page.locator(".day-tag").all_text_contents()) == {"吉", "小吉", "凶"}


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("page", type=Path, help="生成的独立 HTML 文件")
    parser.add_argument("--channel", choices=["chrome", "msedge", "chromium"], help="不传则使用 Playwright 自带 Chromium")
    parser.add_argument("--width", type=int, default=390, help="移动视口宽度，默认 390 像素")
    parser.add_argument("--artifacts", type=Path, help="可选：保存界面截图的目录")
    args = parser.parse_args()
    if not args.page.is_file() or args.width < 200:
        parser.error("请指定生成的 HTML 文件，以及至少 200 像素的视口宽度。")
    if args.artifacts:
        args.artifacts.mkdir(parents=True, exist_ok=True)
    with sync_playwright() as pw:
        with pw.chromium.launch(headless=True, channel=args.channel) as browser:
            print(f"Chromium {browser.version} · {args.width}px · Asia/Shanghai")
            with mobile(browser, args.width) as ctx:
                page = ctx.new_page()
                page.set_default_timeout(6000)
                log = observe(page)
                set_day(page, 2026, 12, 31)
                page.goto(args.page.resolve().as_uri(), wait_until="load")
                try:
                    initial = storage(page)
                    assert "同人" in hero(page) and "示例" in body_text(page)
                    assert len(page.locator(".summary-text").inner_text()) >= 10
                    viewport_check(page, args.width)
                    if args.artifacts:
                        page.screenshot(path=str(args.artifacts / f"home-{args.width}.png"), full_page=True)
                    check_library_and_lines(page, args.width)
                    all_reading_views(page)
                    assert storage(page) == initial, "查阅或翻爻修改了日历记录。"
                    check_daily_calendar(page, args.width)
                    show_each_grade(page)
                    viewport_check(page, args.width)
                    assert log == {"exceptions": [], "network": []}, log
                    if args.artifacts:
                        page.screenshot(path=str(args.artifacts / f"calendar-{args.width}.png"), full_page=True)
                    print("通过：六十四卦四栏与六爻、互综错与翻爻、查卦、跨日归档、日签/自评/感受与手机布局。")
                except Exception:
                    if args.artifacts:
                        page.screenshot(path=str(args.artifacts / f"failed-{args.width}.png"))
                    raise


if __name__ == "__main__":
    main()
