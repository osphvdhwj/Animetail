import importlib.util
import tempfile
import unittest
from pathlib import Path
import sys
SCRIPT=Path(__file__).resolve().parents[1]/"animetail_migrate.py"
SPEC=importlib.util.spec_from_file_location("animetail_migrate",SCRIPT)
MIGRATOR=importlib.util.module_from_spec(SPEC)
sys.modules[SPEC.name]=MIGRATOR
SPEC.loader.exec_module(MIGRATOR)
class MigrationTests(unittest.TestCase):
    def test_simple_app_clickable_is_migrated_to_app_facade(self):
        source="""package sample

import androidx.compose.foundation.clickable

fun example() {
    Modifier.clickable(onClick = onOpen)
}
"""
        updated,result=MIGRATOR.migrate_source(source)
        self.assertEqual(result.safe_clicks,1)
        self.assertIn(MIGRATOR.APP_IMPORT,updated)
        self.assertIn(".bouncyClickable(onClick = onOpen)",updated)
        self.assertNotIn("import androidx.compose.foundation.clickable",updated)
    def test_core_package_does_not_import_itself(self):
        source="""package tachiyomi.presentation.core.design

fun example() {
    Modifier.clickable(onClick = onOpen)
}
"""
        updated,result=MIGRATOR.migrate_source(source,MIGRATOR.CORE_IMPORT)
        self.assertEqual(result.safe_clicks,1)
        self.assertNotIn(MIGRATOR.CORE_IMPORT,updated)
        self.assertIn(".bouncyClickable(onClick = onOpen)",updated)
    def test_custom_clickable_is_left_unchanged(self):
        source="""package sample

import androidx.compose.foundation.clickable

fun example() {
    Modifier.clickable(
        interactionSource = source,
        indication = null,
        onClick = onOpen,
    )
}
"""
        updated,result=MIGRATOR.migrate_source(source)
        self.assertEqual(result.safe_clicks,0)
        self.assertEqual(updated,source)
    def test_comments_are_not_rewritten(self):
        source="package sample\n\n// Modifier.clickable(onClick = onOpen)\n"
        updated,result=MIGRATOR.migrate_source(source)
        self.assertEqual(result.safe_clicks,0)
        self.assertEqual(updated,source)
    def test_string_literals_are_not_rewritten(self):
        source='val example = ".clickable(onClick = onOpen)"\n'
        updated,result=MIGRATOR.migrate_source(source)
        self.assertEqual(result.safe_clicks,0)
        self.assertEqual(updated,source)
    def test_code_after_string_literal_is_migrated(self):
        source='val label = ".clickable(onClick = fake)"; Modifier.clickable(onClick = onOpen)\n'
        updated,result=MIGRATOR.migrate_source(source)
        self.assertEqual(result.safe_clicks,1)
        self.assertIn('".clickable(onClick = fake)"',updated)
        self.assertIn('Modifier.bouncyClickable(onClick = onOpen)',updated)
    def test_block_comments_are_not_rewritten(self):
        source='/* Modifier.clickable(onClick = ignored) */\\nModifier.clickable(onClick = onOpen)\\n'
        updated,result=MIGRATOR.migrate_source(source)
        self.assertEqual(result.safe_clicks,1)
        self.assertIn('/* Modifier.clickable(onClick = ignored) */',updated)
    def test_discovers_nested_modules_and_shared_dependency(self):
        with tempfile.TemporaryDirectory() as tmp:
            root=Path(tmp)
            (root/"settings.gradle.kts").write_text('include(":app")\ninclude(":core:common")\ninclude(":presentation-widget")\n')
            (root/"presentation-widget").mkdir()
            (root/"presentation-widget/build.gradle.kts").write_text("dependencies { implementation(projects.presentationCore) }")
            modules=MIGRATOR.discover_modules(root)
            self.assertEqual(modules[":core:common"],root/"core/common")
            self.assertEqual(MIGRATOR.migration_import(":presentation-widget",modules[":presentation-widget"],root),MIGRATOR.CORE_IMPORT)
    def test_discovers_rust_and_gradle_sources(self):
        with tempfile.TemporaryDirectory() as tmp:
            root=Path(tmp)
            (root/"rust/src").mkdir(parents=True)
            (root/"rust/src/lib.rs").write_text("pub fn core() {}")
            (root/"module").mkdir()
            (root/"module/build.gradle.kts").write_text("plugins {}")
            paths={p.relative_to(root).as_posix() for p in MIGRATOR.repository_sources(root)}
            self.assertIn("rust/src/lib.rs",paths)
            self.assertIn("module/build.gradle.kts",paths)

    def test_semantic_horizontal_padding_uses_shared_token_when_design_system_is_imported(self):
        source="""package sample

import tachiyomi.presentation.core.design.DS

Modifier.padding(horizontal = 16.dp)
"""
        updated,result=MIGRATOR.migrate_source(source)
        self.assertEqual(result.semantic_dimensions,1)
        self.assertIn("Modifier.padding(horizontal = DS.Spacing.screenHorizontal)",updated)
        self.assertNotIn("horizontal = 16.dp",updated)
    def test_semantic_vertical_padding_uses_shared_token_when_design_system_is_imported(self):
        source="""package sample
import eu.kanade.presentation.design.DS
Modifier.padding(vertical = 16.dp)
"""
        updated,result=MIGRATOR.migrate_source(source)
        self.assertEqual(result.semantic_dimensions,1)
        self.assertIn("vertical = DS.Spacing.screenVertical",updated)
    def test_padding_is_not_migrated_without_design_system_import(self):
        source="package sample\\nModifier.padding(horizontal = 16.dp)\\n"
        updated,result=MIGRATOR.migrate_source(source)
        self.assertEqual(result.semantic_dimensions,0)
        self.assertEqual(updated,source)
    def test_non_screen_dimensions_and_comments_are_not_migrated(self):
        source="""package sample
import tachiyomi.presentation.core.design.DS
// Modifier.padding(horizontal = 16.dp)
Modifier.padding(start = 16.dp)
Modifier.padding(horizontal = 24.dp)
"""
        updated,result=MIGRATOR.migrate_source(source)
        self.assertEqual(result.semantic_dimensions,0)
        self.assertEqual(updated,source)
    def test_arrangement_spaced_by_uses_shared_spacing_token(self):
        source="""package sample
import tachiyomi.presentation.core.design.DS
Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {}
"""
        updated,result=MIGRATOR.migrate_source(source)
        self.assertEqual(result.semantic_gaps,1)
        self.assertIn("Arrangement.spacedBy(DS.Spacing.sm)",updated)
        self.assertNotIn("spacedBy(8.dp)",updated)
    def test_arrangement_gap_is_not_migrated_without_design_system_import(self):
        source="Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {}\\n"
        updated,result=MIGRATOR.migrate_source(source)
        self.assertEqual(result.semantic_gaps,0)
        self.assertEqual(updated,source)
    def test_other_arrangement_gap_values_are_preserved(self):
        source="import tachiyomi.presentation.core.design.DS\\nArrangement.spacedBy(12.dp)\\n"
        updated,result=MIGRATOR.migrate_source(source)
        self.assertEqual(result.semantic_gaps,0)
        self.assertEqual(updated,source)
    def test_arrangement_gap_in_comments_and_strings_is_preserved(self):
        source='import tachiyomi.presentation.core.design.DS\\n// Arrangement.spacedBy(8.dp)\\nval label = "Arrangement.spacedBy(8.dp)"\\n'
        updated,result=MIGRATOR.migrate_source(source)
        self.assertEqual(result.semantic_gaps,0)
        self.assertEqual(updated,source)
    def test_arrangement_gap_scale_maps_to_matching_semantic_tokens(self):
        cases={"4.dp":"xs","8.dp":"sm","12.dp":"md","16.dp":"lg","20.dp":"xl","24.dp":"xxl","32.dp":"xxxl"}
        for literal,token in cases.items():
            with self.subTest(literal=literal):
                source="import tachiyomi.presentation.core.design.DS\\nArrangement.spacedBy("+literal+")\\n"
                updated,result=MIGRATOR.migrate_source(source)
                self.assertEqual(result.semantic_gaps,1)
                self.assertIn("Arrangement.spacedBy(DS.Spacing."+token+")",updated)
if __name__=="__main__": unittest.main()
