"""Regression checks for target snapshot traversal without starting RubyMine."""

import pathlib
import subprocess
import sys
import tempfile
import unittest


class SnapshotTraversalTest(unittest.TestCase):
    def test_hidden_subtrees_are_pruned_but_dotfiles_are_hashed(self):
        script = pathlib.Path(__file__).with_name("crystal-inspect-audit.sh").read_text()
        snapshot = script.split('python3 - "$PROJECT_DIR" <<\'EOF\'\n', 1)[1].split("\nEOF", 1)[0]
        with tempfile.TemporaryDirectory(prefix="crystal-audit-target-") as directory:
            root = pathlib.Path(directory)
            (root / "main.cr").write_text("puts 1\n")
            (root / "src/nested").mkdir(parents=True)

            def fingerprint():
                return subprocess.check_output([sys.executable, "-c", snapshot, directory], text=True)

            initial = fingerprint()
            for path in (".cache", "src/nested/.cache"):
                cache = root / path
                cache.mkdir(parents=True)
                (cache / "invalid.cr").write_text("invalid cached source")
                # Entering the cache would trip the cycle guard, not merely change the digest.
                (cache / "loop").symlink_to(cache, target_is_directory=True)
            with_caches = fingerprint()
            self.assertEqual(initial, with_caches)
            (root / ".cache/invalid.cr").write_text("changed cache")
            (root / "src/nested/.cache/invalid.cr").write_text("changed nested cache")
            self.assertEqual(with_caches, fingerprint())
            (root / ".ameba.yml").write_text("{}\n")
            self.assertNotEqual(with_caches, fingerprint())
            self.assertNotEqual(initial, fingerprint())


if __name__ == "__main__":
    unittest.main()
