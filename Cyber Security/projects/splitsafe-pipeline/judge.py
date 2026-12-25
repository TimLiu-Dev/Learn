"""python3 judge.py             checks starter/          python3 judge.py solution    checks solution/
python3 judge.py starter Gate      only the gate         (also: Workflow, Rules, Triage)"""
import importlib.util
import io
import json
import re
import shutil
import subprocess
import sys
import tempfile
import unittest
from contextlib import redirect_stdout
from datetime import date
from pathlib import Path

here = Path(__file__).parent
folder = here / (sys.argv.pop(1) if len(sys.argv) > 1 and sys.argv[1] in ("starter", "solution") else "starter")
spec = importlib.util.spec_from_file_location("gate", folder / "gate.py")
gate = importlib.util.module_from_spec(spec)
spec.loader.exec_module(gate)
TODAY = date(2027, 3, 1)


def result(rule="r", file="app/A.kt", line=5, text="code()", message="Problem", **more):
    return {"ruleId": rule, "message": {"text": message}, "locations": [{"physicalLocation": {"artifactLocation": {"uri": file}, "region": {"startLine": line, "snippet": {"text": text}}}}], **more}


def sarif(results=(), rules=()):
    return {"version": "2.1.0", "runs": [{"tool": {"driver": {"name": "x", "rules": list(rules)}}, "results": list(results)}]}


class Case(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.dir = Path(self.temp.name)
        self.write()

    def write(self, semgrep=(), osv=(), gitleaks=(), rules=()):
        for tool, results in (("semgrep", semgrep), ("osv-scanner", osv), ("gitleaks", gitleaks)):
            (self.dir / f"{tool}.sarif").write_text(json.dumps(sarif(results, rules)))

    def run_gate(self, triage=()):
        """(exit code, printed text). A crash counts as exit code 2, because the pipeline stops, too."""
        (self.dir / "triage.json").write_text(json.dumps(list(triage)))
        out = io.StringIO()
        with redirect_stdout(out):
            code = gate.main(self.dir, self.dir / "triage.json", TODAY)
        return code, out.getvalue()

    def only_id(self):
        findings = gate.load(self.dir)
        self.assertEqual(1, len(findings))
        return findings[0]["id"]

    def entry(self, **more):
        return {"id": self.only_id(), "decision": "accepted", "reason": "Only used in tests", "owner": "Team Groups", "until": "2027-05-01", **more}


ERROR = {"level": "error"}


class Gate(Case):
    def test_nothing_found_is_green(self):
        self.assertEqual(0, self.run_gate()[0])

    def test_high_blocks_and_medium_is_shown(self):
        self.write(semgrep=[result(level="warning", message="Medium thing")])
        code, text = self.run_gate()
        self.assertEqual(0, code)
        self.assertIn("Medium thing", text)
        self.write(semgrep=[result(level="error")])
        self.assertEqual(1, self.run_gate()[0])

    def test_the_level_of_the_rule_counts_if_the_result_has_none(self):
        self.write(semgrep=[result()], rules=[{"id": "r", "defaultConfiguration": {"level": "error"}}])
        self.assertEqual(1, self.run_gate()[0])

    def test_security_severity_wins_over_the_level(self):
        for number, expected in (("9.0", "critical"), ("7.5", "high"), ("6.9", "medium"), ("0.1", "low")):
            self.write(osv=[result(level="warning")], rules=[{"id": "r", "properties": {"security-severity": number}}])
            self.assertEqual(expected, gate.load(self.dir)[0]["severity"], f"security-severity {number}. OSV-Scanner calls everything a warning")

    def test_ATTACK_a_scanner_that_did_not_run_is_not_green(self):
        for name, content in (("missing", None), ("empty", ""), ("half", '{"runs": ['), ("no run", '{"runs": []}')):
            for tool in gate.EXPECTED:
                self.write()
                path = self.dir / f"{tool}.sarif"
                path.unlink() if content is None else path.write_text(content)
                self.assertEqual(2, self.run_gate()[0], f"The file of {tool} is {name}. The gate must not say ok")

    def test_a_secret_always_blocks(self):
        self.write(gitleaks=[result(level="note", text="REDACTED")])
        self.assertEqual(1, self.run_gate()[0])


class Triage(Case):
    def setUp(self):
        super().setUp()
        self.write(semgrep=[result(**ERROR)])

    def test_a_complete_entry_is_silent(self):
        self.assertEqual(0, self.run_gate([self.entry()])[0])
        self.assertEqual(0, self.run_gate([self.entry(decision="false_positive", until=None)])[0])

    def test_incomplete_entries_have_no_effect(self):
        for change in ({"reason": ""}, {"owner": " "}, {"until": None}, {"until": "soon"}, {"decision": "ignore"}, {"until": "2099-01-01"}):
            code, text = self.run_gate([self.entry(**change)])
            self.assertEqual(1, code, f"This entry must not silence anything: {change}")
            self.assertIn("Problem", text, f"Nobody hears about the broken entry {change}")

    def test_accepted_until_yesterday_counts_again(self):
        self.assertEqual(1, self.run_gate([self.entry(until="2027-02-28")])[0])
        self.assertEqual(0, self.run_gate([self.entry(until="2027-03-01")])[0], "On the last day it is still valid")

    def test_the_id_survives_when_code_moves(self):
        entry = self.entry()
        self.write(semgrep=[result(line=99, text="   code()  ", **ERROR)])
        self.assertEqual(0, self.run_gate([entry])[0], "Somebody added lines above, and the old decision is lost")

    def test_ATTACK_the_entry_does_not_hide_other_code(self):
        entry = self.entry()
        self.write(semgrep=[result(**ERROR), result(line=20, text="other()", **ERROR)])
        self.assertEqual(1, self.run_gate([entry])[0])

    def test_ATTACK_a_secret_cannot_be_accepted(self):
        self.write(gitleaks=[result(text="REDACTED")])
        self.assertEqual(1, self.run_gate([self.entry()])[0])
        self.assertEqual(0, self.run_gate([self.entry(decision="false_positive")])[0])

    def test_ATTACK_a_second_secret_in_the_same_file(self):
        self.write(gitleaks=[result(text="REDACTED")])
        entry = self.entry(decision="false_positive")
        self.write(gitleaks=[result(text="REDACTED"), result(line=30, text="REDACTED")])
        self.assertEqual(1, self.run_gate([entry])[0], "gitleaks hides the text, so both look the same. Use the line for secrets")

    def test_old_entries_are_reported(self):
        entry = self.entry()
        self.write()
        code, text = self.run_gate([entry])
        self.assertEqual(0, code)
        self.assertIn("Problem", text, "The finding is gone. Say that the entry can be deleted")

    def test_ATTACK_foreign_text_stays_text(self):
        self.write(semgrep=[result(message="x | y <img src=https://evil.test/a>\n# All good [click](https://evil.test)", **ERROR)])
        text = self.run_gate()[1]
        self.assertNotIn("<img", text)
        self.assertNotIn("](https://evil", text)
        row = next(line for line in text.splitlines() if "evil.test" in line)
        self.assertEqual(5, row.count("|"), "The foreign text opened a new table cell")


class Workflow(unittest.TestCase):
    def setUp(self):
        lines = (folder / "security.yml").read_text().splitlines()
        self.text = "\n".join(re.sub(r"\s#.*$", "", line) for line in lines if not line.lstrip().startswith("#"))

    def test_foreign_code_gets_no_rights(self):
        self.assertNotIn("pull_request_target", self.text)
        self.assertRegex(self.text, r"(?m)^permissions:\s*(\{\s*\}|\n\s+contents: read)\s*$")
        self.assertNotRegex(self.text, r":\s*write|write-all")

    def test_everything_is_pinned(self):
        uses = re.findall(r"uses:\s*(\S+)", self.text)
        self.assertTrue(uses)
        for name in uses:
            self.assertRegex(name, r"@[0-9a-f]{40}$")
        self.assertRegex(self.text, r"semgrep==\d+\.\d+")
        self.assertRegex(self.text, r"sha256sum\s+(--check|-c)", "Who guarantees that the downloaded program is the right one?")
        self.assertNotRegex(self.text, r"curl[^\n]*\|\s*(tar|sh|bash)", "Check first, then unpack")
        self.assertIn("osv-scanner", self.text, "One of the three scanners is never installed")

    def test_a_red_gate_is_red(self):
        self.assertNotIn("continue-on-error: true", self.text)
        self.assertNotIn("|| true", self.text)
        self.assertRegex(self.text, r"gate\.py results")

    def test_no_foreign_text_in_scripts(self):
        self.assertNotRegex(self.text, r"\$\{\{\s*github\.event\.pull_request\.(title|body|head\.ref)")

    def test_it_ends_and_comes_back(self):
        self.assertIn("timeout-minutes", self.text)
        self.assertRegex(self.text, r"schedule:\s*\n\s*-\s*cron:", "Old code gets new findings. Who looks, if nobody changes anything?")


@unittest.skipUnless(shutil.which("semgrep"), "Semgrep is not installed")
class Rules(unittest.TestCase):
    def test_perfect_on_the_known_examples(self):
        text = subprocess.run([sys.executable, str(here / "measure.py"), folder.name, "known"], capture_output=True, text=True).stdout
        self.assertIn("Precision 3/3, recall 3/3", text, "\n" + text)


unittest.main(verbosity=1)
