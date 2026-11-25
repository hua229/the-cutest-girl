"""5.0.1 targeted UI checks. Requires the isolated APK and existing synthetic fixtures.

Only emulator-5556 / com.thecutestgirl.app.verification.iosui is supported.
No record is saved or deleted; inherited teardown restores display/theme and
checks the complete fixture digest. Use --checks headers anniversary guards.
"""
import argparse
import datetime as dt
from pathlib import Path
import shutil
import sys

from ios_ui_state_qa import StateQa
from ios_ui_qa import bounds, center, png_region_digest, require

OUTPUT = Path(__file__).resolve().parents[1] / ".verification/release-v5.0.1/ui"


class PatchQa(StateQa):
    def test_fixed_header(self, name):
        self.normal("light")
        self.fixture_home(name)
        before = self.header_geometry(name)
        before_image = self.snapshot("fixed-header-" + {"穿搭": "outfit", "饮食": "meal", "点滴": "event"}[name] + "-before")
        self.scroll_up()
        self.scroll_up()
        after = self.header_geometry(name)
        after_image = self.snapshot("fixed-header-" + {"穿搭": "outfit", "饮食": "meal", "点滴": "event"}[name] + "-after")
        require(before["actions"] == after["actions"], "Header action geometry changed while scrolling")
        require(before["date_controls"] == after["date_controls"], "Date controls moved/disappeared while scrolling")
        rectangle = before["title"]["bounds"]
        before_hash, after_hash = png_region_digest(before_image, rectangle), png_region_digest(after_image, rectangle)
        require(before_hash == after_hash, "Rendered title size/position changed while scrolling")
        return {"before": before, "after": after, "title_pixels_unchanged": True,
                "title_region": rectangle, "title_pixel_sha256": before_hash}

    def anniversary_pair(self, expected):
        root, number = self.content_leaf(str(expected))
        parents, card = self.parents(root), number
        while card.get("clickable") != "true" and card in parents:
            card = parents[card]
        require(card.get("clickable") == "true", "Anniversary has no interactive card")
        units = [n for n in card.iter("node") if n.get("text") == "天"]
        require(len(units) == 1, "Anniversary unit is absent or ambiguous")
        unit = units[0]
        n, u, c = bounds(number), bounds(unit), bounds(card)
        width, height = self.size()
        for rectangle in (n, u):
            require(self.fully_inside(rectangle, (0, 0, width, height)), "Anniversary text extends outside the screen")
            require(self.fully_inside(rectangle, c), "Anniversary text extends outside its card")
        require(n[2] <= u[0], "Day unit is not positioned after its numeral")
        overlap = min(n[3], u[3]) - max(n[1], u[1])
        require(overlap > 0 and overlap >= (u[3] - u[1]) * 0.65, "Number and day unit are not on one line")
        require(0 < u[3] - u[1] < n[3] - n[1], "Day unit is not slightly smaller than the number")
        require("…" not in number.get("text", "") and "…" not in unit.get("text", ""), "Anniversary text is truncated")
        return {"number": expected, "number_bounds": n, "unit_bounds": u, "card_bounds": c,
                "vertical_overlap_px": overlap, "baseline": "alignByBaseline in Compose; PNG visually reviewed"}

    def test_anniversary_layout(self, theme, narrow):
        self.normal(theme)
        if narrow:
            self.narrow_large_font()
        self.home("点滴")
        today = dt.date.fromisoformat(self.shell("date", "+%F"))
        old = next(row for row in self.fixture["events"] if row["id"] == "iosqa-anniversary-past")
        future = next(row for row in self.fixture["events"] if row["id"] == "iosqa-anniversary-future")
        past_days = (today - dt.date.fromisoformat(old["date"])).days + 1
        future_days = (dt.date.fromisoformat(future["date"]) - today).days
        require(len(str(past_days)) == 5 and future_days > 0, "Reseed the anniversary fixtures")
        past = self.anniversary_pair(past_days)
        self.expect(present=("第",))
        suffix = theme + ("-320dp-200" if narrow else "-regular")
        self.snapshot("anniversary-past-" + suffix)
        # Move inside the horizontal card list; never start in the outer page gutter.
        card = past["card_bounds"]
        y = (past["number_bounds"][1] + past["number_bounds"][3]) // 2
        for _ in range(2):
            self.shell("input", "swipe", card[2] - 16, y, card[0] + 16, y, 400)
        upcoming = self.anniversary_pair(future_days)
        self.expect(present=("还有",))
        self.snapshot("anniversary-future-" + suffix)
        return {"theme": theme, "width": "320dp" if narrow else "normal", "font_scale": 2.0 if narrow else 1.0,
                "past": past, "future": upcoming, "source_sizes": {"prefix_sp": 20, "unit_ratio": 0.75, "numeral_max_sp": 52}}

    def run_checks(self, groups):
        try:
            self.preflight()
            self.baseline()
            if "headers" in groups:
                for name, code in (("穿搭", "outfit"), ("饮食", "meal"), ("点滴", "event")):
                    self.check("fixed-header-" + code, lambda name=name: self.test_fixed_header(name))
            if "anniversary" in groups:
                for theme in ("light", "dark"):
                    for narrow in (False, True):
                        self.check("anniversary-" + theme + ("-320dp-200" if narrow else "-regular"),
                                   lambda theme=theme, narrow=narrow: self.test_anniversary_layout(theme, narrow))
            if "guards" in groups or "topreturn" in groups:
                self.check("outfit-fixed-header-and-return-to-top", self.test_top_return)
            if "guards" in groups:
                self.check("manual-theme-settings-return-preserves-scroll", self.test_manual_home_position)
                self.check("meal-previous-next-and-date-picker", self.test_meal_dates)
                self.check("dark-narrow-keyboard-continue-discard", self.test_keyboard)
        except KeyboardInterrupt:
            self.report["fatal_error"] = "Interrupted; restoring display settings and theme"
        except Exception as error:
            self.report["fatal_error"] = type(error).__name__ + ": " + str(error)
        finally:
            self.restore()
            if self.fixture_hash:
                try:
                    _, digest = self.fixture_digest()
                    self.report["fixture_digest_after"] = digest
                    self.report["fixture_unchanged"] = digest == self.fixture_hash
                except Exception as error:
                    self.report["fixture_unchanged"] = False
                    self.report["fixture_integrity_error"] = str(error)
            self.report["finished_at"] = dt.datetime.now(dt.timezone.utc).isoformat()
            self.report["passed"] = bool(self.report["checks"]) and not self.report.get("fatal_error") and all(
                item["status"] == "passed" for item in self.report["checks"]
            ) and all(item["status"] == "restored" for item in self.report["restoration"]) and self.report.get("fixture_unchanged", False)
            self.flush_report()
        print(self.report_path, "passed=" + str(self.report["passed"]), flush=True)
        return 0 if self.report["passed"] else 1


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--adb", default=shutil.which("adb") or "E:/appdate/Android/Sdk/platform-tools/adb.exe")
    parser.add_argument("--checks", nargs="+", choices=("headers", "anniversary", "guards", "topreturn"), default=["headers", "anniversary", "guards"])
    parser.add_argument("--output", type=Path, default=OUTPUT)
    args = parser.parse_args()
    sys.exit(PatchQa(args.adb, args.output).run_checks(args.checks))
