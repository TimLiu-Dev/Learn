"""python3 judge.py            checks starter/audit.py        python3 judge.py solution   checks the solution"""
import importlib.util
import sys
import unittest
from pathlib import Path

here = Path(__file__).parent
folder = sys.argv.pop(1) if len(sys.argv) > 1 and not sys.argv[1].startswith("-") else "starter"
spec = importlib.util.spec_from_file_location("audit", here / folder / "audit.py")
module = importlib.util.module_from_spec(spec)
spec.loader.exec_module(module)
HEAD = "permissions:\n  contents: read\njobs:\n  a:\n    steps:\n"


def file(name):
    return sorted(module.audit((here / "workflows" / name).read_text()))


class Judge(unittest.TestCase):
    def test_greet_has_four_problems(self):
        self.assertEqual([(1, "no-permissions"), (8, "unpinned"), (10, "foreign-code"), (13, "injection")], file("greet.yml"))

    def test_release_has_three_problems(self):
        self.assertEqual([(4, "no-permissions"), (9, "unpinned"), (10, "injection")], file("release.yml"))

    def test_good_files_are_quiet(self):
        self.assertEqual([], file("build.yml"))
        self.assertEqual([], file("label.yml"), "pull_request_target without foreign code is what it was made for")

    def test_short_and_wrong_pins(self):
        for ref in ("v5", "main", "1111111", "1" * 39, "sha-" + "1" * 40):
            self.assertEqual([(6, "unpinned")], module.audit(HEAD + f"      - uses: a/b@{ref}\n"), ref)

    def test_the_value_in_env_is_fine(self):
        text = HEAD + "      - run: |\n          echo \"$T\"\n        env:\n          T: ${{ github.event.issue.title }}\n"
        self.assertEqual([], module.audit(text), "env after a long run step does not belong to the script")

    def test_head_ref_is_foreign_and_sha_is_not(self):
        self.assertEqual([(6, "injection")], module.audit(HEAD + "      - run: git switch ${{ github.head_ref }}\n"))
        self.assertEqual([], module.audit(HEAD + "      - run: echo ${{ github.sha }} ${{ github.event.number }}\n"))


unittest.main(verbosity=1)
