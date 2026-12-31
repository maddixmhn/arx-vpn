import importlib.util
import io
import os
import sys
import tempfile
import unittest
from contextlib import redirect_stderr, redirect_stdout

HERE = os.path.dirname(os.path.abspath(__file__))
spec = importlib.util.spec_from_file_location("apk_budget", os.path.join(HERE, "..", "apk-budget.py"))
apk_budget = importlib.util.module_from_spec(spec)
spec.loader.exec_module(apk_budget)


class ApkBudget(unittest.TestCase):
    def setUp(self):
        self.dir = tempfile.TemporaryDirectory()
        self.addCleanup(self.dir.cleanup)
        self.dist = os.path.join(self.dir.name, "dist")
        os.mkdir(self.dist)

    def budget(self, text):
        path = os.path.join(self.dir.name, "budget.txt")
        with open(path, "w", encoding="utf-8") as f:
            f.write(text)
        return path

    def apk(self, name, mib):
        with open(os.path.join(self.dist, f"ARX-VPN-1.0-{name}-unsigned.apk"), "wb") as f:
            f.truncate(int(mib * 1048576))

    def run_check(self, budget_text):
        out, err = io.StringIO(), io.StringIO()
        with redirect_stdout(out), redirect_stderr(err):
            code = apk_budget.main(["apk-budget.py", self.budget(budget_text), self.dist, "1.0"])
        return code, out.getvalue(), err.getvalue()

    def test_under_the_ceiling_passes(self):
        self.apk("arm64-v8a", 10)
        code, out, err = self.run_check("arm64-v8a 10.5  # note\n\n")
        self.assertEqual(code, 0, err)
        self.assertIn("| arm64-v8a | 10.0 MiB | 10.5 MiB |", out)

    def test_over_the_ceiling_fails(self):
        self.apk("arm64-v8a", 11)
        code, _, err = self.run_check("arm64-v8a 10.5\n")
        self.assertEqual(code, 1)
        self.assertIn("over its ceiling", err)

    def test_a_missing_download_fails(self):
        code, out, err = self.run_check("x86 50\n")
        self.assertEqual(code, 1)
        self.assertIn("was not built", err)
        self.assertIn("| x86 | missing |", out)

    def test_the_play_bundle_is_read_by_its_own_name(self):
        with open(os.path.join(self.dist, "ARX-VPN-1.0-play.aab"), "wb") as f:
            f.truncate(1048576)
        self.assertEqual(self.run_check("play 2\n")[0], 0)

    def test_bad_budget_files_stop(self):
        for text in ("arm64-v8a\n", "arm64-v8a ten\n", "arm64-v8a 1\narm64-v8a 2\n", "# nothing\n"):
            with self.subTest(text=text), self.assertRaises(SystemExit):
                apk_budget.read_budget(self.budget(text))

    def test_the_shipped_budget_is_valid(self):
        budget = apk_budget.read_budget(os.path.join(HERE, "..", "apk-budget.txt"))
        self.assertEqual(set(budget), {"arm64-v8a", "armeabi-v7a", "universal", "x86", "x86_64"})


if __name__ == "__main__":
    unittest.main()
