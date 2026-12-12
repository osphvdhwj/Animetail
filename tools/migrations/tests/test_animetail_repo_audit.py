import tempfile
import unittest
from pathlib import Path
import importlib.util
import sys

SCRIPT = Path(__file__).resolve().parents[1] / "animetail_repo_audit.py"
SPEC = importlib.util.spec_from_file_location("animetail_repo_audit", SCRIPT)
AUDIT = importlib.util.module_from_spec(SPEC)
sys.modules[SPEC.name] = AUDIT
SPEC.loader.exec_module(AUDIT)


class RepositoryAuditTests(unittest.TestCase):
    def test_counts_kotlin_test_and_rust_sources_by_module(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            (root / "app/src/main/java/sample").mkdir(parents=True)
            (root / "app/src/test/java/sample").mkdir(parents=True)
            (root / "rust/animetail_core/src").mkdir(parents=True)
            (root / "app/src/main/java/sample/Main.kt").write_text("class Main")
            (root / "app/src/test/java/sample/MainTest.kt").write_text("class MainTest")
            (root / "rust/animetail_core/src/lib.rs").write_text("#[no_mangle] fn sample() {}")
            data = AUDIT.audit(root)
            self.assertEqual(data["totals"]["kotlin_production"], 1)
            self.assertEqual(data["totals"]["kotlin_test"], 1)
            self.assertEqual(data["totals"]["rust_files"], 1)
            self.assertEqual(data["modules"][":app"]["kotlin_production"], 1)

    def test_discovers_native_declarations_and_jni_exports(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            kt = root / "app/src/main/java/sample/Bridge.kt"
            rs = root / "rust/core/src/lib.rs"
            kt.parent.mkdir(parents=True)
            rs.parent.mkdir(parents=True)
            kt.write_text("external fun nativeVersion(): String")
            rs.write_text("Java_sample_Bridge_nativeVersion")
            data = AUDIT.audit(root)
            self.assertEqual(data["totals"]["jni_native_declarations"], 1)
            self.assertEqual(data["totals"]["jni_export_symbols"], 1)

    def test_markdown_report_explains_read_only_scope(self):
        data = {"totals": {"kotlin_files": 0, "kotlin_production": 0, "kotlin_test": 0,
                           "rust_files": 0, "gradle_modules": 0,
                           "jni_native_declarations": 0, "jni_export_symbols": 0},
                "modules": {}, "jni": {"native_declarations": [], "exported_symbols": []}}
        report = AUDIT.markdown_report(data)
        self.assertIn("read-only inventory", report)
        self.assertIn("Migration boundaries", report)


if __name__ == "__main__":
    unittest.main()
