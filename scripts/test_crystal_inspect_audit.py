"""Regression checks for scripts/crystal-inspect-audit.sh CLI, path resolution, and exit codes."""

import json
import os
import pathlib
import stat
import subprocess
import tempfile
import unittest


SCRIPT_PATH = pathlib.Path(__file__).with_name("crystal-inspect-audit.sh")


class CrystalInspectAuditCliTest(unittest.TestCase):
    def _make_fake_gradlew(self, root: pathlib.Path, exit_code: int = 0, write_report: bool = True):
        capture_file = root / "captured_invocation.json"
        gradlew = root / "fake-gradlew"
        report_block = ""
        if write_report:
            report_block = """
for arg in sys.argv[1:]:
    if arg.startswith("-PcrystalAuditReportDir="):
        report_dir = pathlib.Path(arg.split("=", 1)[1])
        report_dir.mkdir(parents=True, exist_ok=True)
        (report_dir / "report.txt").write_text("Target: fake\\nsrc/app.cr:1:1: [ERROR] [SyntaxError] sample\\n", encoding="utf-8")
        (report_dir / "diagnostics.tsv").write_text("path\\tline\\tcolumn\\tseverity\\tcategory\\tinjected\\tmessage\\n", encoding="utf-8")
        (report_dir / "diagnostics.json").write_text("{}", encoding="utf-8")
"""
        gradlew.write_text(
            f"""#!/usr/bin/env python3
import json
import os
import pathlib
import sys

pathlib.Path({str(capture_file)!r}).write_text(
    json.dumps({{"cwd": os.getcwd(), "argv": sys.argv[1:]}}),
    encoding="utf-8",
)
{report_block}
sys.exit({exit_code})
""",
            encoding="utf-8",
        )
        gradlew.chmod(gradlew.stat().st_mode | stat.S_IXUSR)
        return gradlew, capture_file

    def _run_script(self, args, cwd=None, env_extra=None):
        env = os.environ.copy()
        if env_extra:
            env.update(env_extra)
        return subprocess.run(
            ["bash", str(SCRIPT_PATH), *args],
            cwd=cwd,
            env=env,
            text=True,
            capture_output=True,
        )

    def test_help_prints_usage_and_exits_zero(self):
        proc = self._run_script(["--help"])
        self.assertEqual(proc.returncode, 0, proc.stderr)
        self.assertIn("Usage:", proc.stdout)

    def test_invalid_cli_arguments_exit_two(self):
        with tempfile.TemporaryDirectory(prefix="crystal-audit-cli-") as tmp:
            project_dir = pathlib.Path(tmp) / "proj"
            project_dir.mkdir()

            for bad_args in [
                [],
                ["--unknown-flag", str(project_dir)],
                [str(project_dir), "--output"],
                [str(project_dir), "--subdir"],
                [str(project_dir), "--subdir", "../escape"],
                [str(project_dir), "--subdir", "/abs/path"],
                [str(project_dir), "--subdir", "does-not-exist"],
                [str(project_dir), "--crystal"],
                [str(project_dir), "--fail-on"],
                [str(project_dir), "--fail-on", "bogus"],
                [str(project_dir), "extra-positional"],
                [str(pathlib.Path(tmp) / "does-not-exist")],
                ["/"],
            ]:
                proc = self._run_script(bad_args)
                self.assertEqual(proc.returncode, 2, f"Expected exit 2 for {bad_args}, got {proc.returncode}: {proc.stderr}")

    def test_invalid_or_non_executable_crystal_exits_two(self):
        with tempfile.TemporaryDirectory(prefix="crystal-audit-crystal-") as tmp:
            root = pathlib.Path(tmp)
            project_dir = root / "proj"
            project_dir.mkdir()

            missing_crystal = root / "no-such-crystal"
            proc_missing = self._run_script([str(project_dir), "--crystal", str(missing_crystal)])
            self.assertEqual(proc_missing.returncode, 2)

            non_exec_crystal = root / "crystal-not-exec"
            non_exec_crystal.write_text("#!/bin/sh\n")
            non_exec_crystal.chmod(0o644)
            proc_non_exec = self._run_script([str(project_dir), "--crystal", str(non_exec_crystal)])
            self.assertEqual(proc_non_exec.returncode, 2)

    def test_resolves_relative_paths_before_cd_and_handles_non_git_and_symlinks(self):
        with tempfile.TemporaryDirectory(prefix="crystal-audit-rel-") as tmp:
            root = pathlib.Path(tmp)
            caller_cwd = root / "caller"
            caller_cwd.mkdir()

            # Non-Git project containing shard-style lib/<shard>/lib -> .. symlink cycle
            project_dir = caller_cwd / "target_proj"
            (project_dir / "lib" / "lsp").mkdir(parents=True)
            (project_dir / "lib" / "lsp" / "lib").symlink_to("..")
            (project_dir / "main.cr").write_text("puts 1\n")

            fake_crystal = caller_cwd / "bin" / "crystal"
            fake_crystal.parent.mkdir()
            fake_crystal.write_text("#!/bin/sh\necho Crystal 1.21.1\n")
            fake_crystal.chmod(0o755)

            gradlew, capture_file = self._make_fake_gradlew(root, exit_code=0, write_report=True)

            proc = self._run_script(
                [
                    "target_proj",
                    "--output",
                    "out_reports",
                    "--crystal",
                    "bin/crystal",
                    "--no-ameba",
                    "--include-platform",
                    "--include-parse-inspection",
                    "--fail-on",
                    "warning",
                ],
                cwd=caller_cwd,
                env_extra={"CRYSTAL_AUDIT_GRADLEW": str(gradlew)},
            )
            self.assertEqual(proc.returncode, 0, proc.stderr)
            self.assertIn("src/app.cr:1:1: [ERROR] [SyntaxError] sample", proc.stdout)

            invocation = json.loads(capture_file.read_text(encoding="utf-8"))
            self.assertEqual(invocation["cwd"], str(SCRIPT_PATH.resolve().parent.parent))
            argv = invocation["argv"]
            self.assertIn("diagnosticAudit", argv)
            self.assertIn(f"-PcrystalAuditRoot={project_dir.resolve()}", argv)
            self.assertIn(f"-PcrystalAuditReportDir={(caller_cwd / 'out_reports').resolve()}", argv)
            self.assertIn(f"-PcrystalAuditCrystalPath={fake_crystal.resolve()}", argv)
            self.assertIn("-PcrystalAuditAmeba=false", argv)
            self.assertIn("-PcrystalAuditIncludePlatform=true", argv)
            self.assertIn("-PcrystalAuditIncludeParseInspection=true", argv)
            self.assertIn("-PcrystalAuditFailOn=warning", argv)

    def test_nonzero_gradlew_exits_one_and_still_prints_report(self):
        with tempfile.TemporaryDirectory(prefix="crystal-audit-fail-") as tmp:
            root = pathlib.Path(tmp)
            project_dir = root / "proj"
            project_dir.mkdir()
            out_dir = root / "out"

            gradlew, _ = self._make_fake_gradlew(root, exit_code=1, write_report=True)
            proc = self._run_script(
                [str(project_dir), "--output", str(out_dir), "--fail-on", "error"],
                env_extra={"CRYSTAL_AUDIT_GRADLEW": str(gradlew)},
            )
            self.assertEqual(proc.returncode, 1)
            self.assertIn("src/app.cr:1:1: [ERROR] [SyntaxError] sample", proc.stdout)


if __name__ == "__main__":
    unittest.main()
