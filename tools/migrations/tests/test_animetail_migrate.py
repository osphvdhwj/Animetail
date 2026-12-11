import tempfile
import unittest
from pathlib import Path
import importlib.util
import sys

SCRIPT = Path(__file__).resolve().parents[1] / "animetail_migrate.py"
SPEC = importlib.util.spec_from_file_location("animetail_migrate", SCRIPT)
MIGRATOR = importlib.util.module_from_spec(SPEC)
sys.modules[SPEC.name] = MIGRATOR
SPEC.loader.exec_module(MIGRATOR)


class MigrationTests(unittest.TestCase):
    def test_simple_clickable_is_migrated_and_imported(self):
        source = """package sample

import androidx.compose.foundation.clickable

fun example() {
    Modifier.clickable(onClick = onOpen)
}
"""
        updated, result = MIGRATOR.migrate_source(source)
        self.assertEqual(result.safe_clicks, 1)
        self.assertIn("import eu.kanade.presentation.design.bouncyClickable", updated)
        self.assertIn(".bouncyClickable(onClick = onOpen)", updated)
        self.assertNotIn("import androidx.compose.foundation.clickable", updated)

    def test_default_package_with_existing_imports_is_supported(self):
        source = """import androidx.compose.foundation.clickable

fun example() {
    Modifier.clickable(onClick = onOpen)
}
"""
        updated, result = MIGRATOR.migrate_source(source)
        self.assertEqual(result.safe_clicks, 1)
        self.assertIn("import eu.kanade.presentation.design.bouncyClickable", updated)
        self.assertIn(".bouncyClickable(onClick = onOpen)", updated)

    def test_default_package_without_imports_is_supported(self):
        source = """// File-level documentation
fun example() {
    Modifier.clickable(onClick = onOpen)
}
"""
        updated, result = MIGRATOR.migrate_source(source)
        self.assertEqual(result.safe_clicks, 1)
        self.assertTrue(updated.startswith("// File-level documentation\nimport eu.kanade.presentation.design.bouncyClickable\n"))

    def test_custom_clickable_is_left_unchanged(self):
        source = """package sample

import androidx.compose.foundation.clickable

fun example() {
    Modifier.clickable(
        interactionSource = source,
        indication = null,
        onClick = onOpen,
    )
}
"""
        updated, result = MIGRATOR.migrate_source(source)
        self.assertEqual(result.safe_clicks, 0)
        self.assertEqual(updated, source)

    def test_comments_are_not_rewritten(self):
        source = """package sample

// Modifier.clickable(onClick = onOpen)
"""
        updated, result = MIGRATOR.migrate_source(source)
        self.assertEqual(result.safe_clicks, 0)
        self.assertEqual(updated, source)

    def test_repository_audit_scans_production_sources_across_modules(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            app = root / "app/src/main/java/A.kt"
            domain = root / "domain/src/main/kotlin/B.kt"
            test = root / "domain/src/test/kotlin/C.kt"
            for path in (app, domain, test):
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_text("package sample\n")
            found = {p.relative_to(root).as_posix() for p in MIGRATOR.source_files(root)}
            self.assertEqual(found, {"app/src/main/java/A.kt", "domain/src/main/kotlin/B.kt"})

    def test_apply_scope_does_not_leak_into_other_modules(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            app = root / "app/src/main/java/A.kt"
            domain = root / "domain/src/main/kotlin/B.kt"
            self.assertTrue(MIGRATOR.is_apply_path(app, root, ("app/src/main/java",)))
            self.assertFalse(MIGRATOR.is_apply_path(domain, root, ("app/src/main/java",)))


if __name__ == "__main__":
    unittest.main()
