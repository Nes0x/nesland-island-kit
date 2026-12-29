import copy
from pathlib import Path
import tempfile
import unittest
import xml.etree.ElementTree as ET

from translation_contributions import KIT, plan, android_text, encode_android

NESLAND = "Nes0x/Nesland"
TASKER = "Nes0x/TaskerIslandIntegration"


class ContributionsTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.roots = {repo: Path(self.temp.name) / repo.split("/")[1] for repo in (KIT, NESLAND, TASKER)}
        self.resource(KIT, "island-cards-ui", "values", '<string name="shared">Label</string><string name="overridden">Kit</string>')
        self.resource(KIT, "island-cards-ui", "values-pt-rBR", '<string name="shared">Texto</string>')
        self.resource(KIT, "island-cards-ui", "values-pt-rPT", '<string name="shared">Outro</string>')
        self.resource(NESLAND, "app", "values", '<string name="overridden">App</string><string name="count">Count %1$d</string>')
        self.resource(NESLAND, "app", "values-pt-rBR", '<string name="count">Total %1$d</string><string name="overridden">App BR</string>')
        self.resource(TASKER, "app", "values", '<string name="host">Tasker</string>')
        self.entry = dict(key="shared", repository=KIT, sourcePath="island-cards-ui/src/main/res/values/strings.xml",
                          source="Label", baseline="Texto", translation="Novo", reviewRequired=False)
        self.bundle = dict(schema=1, app=NESLAND, locale="pt-BR", entries=[self.entry])

    def resource(self, repo, module, qualifier, strings):
        path = self.roots[repo] / module / "src/main/res" / qualifier / "strings.xml"
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text("<resources>" + strings + "</resources>", encoding="utf-8")

    def test_route_shared_and_host_and_preserve_region(self):
        self.bundle["entries"].append(dict(key="count", repository=NESLAND,
            sourcePath="app/src/main/res/values/strings.xml", source="Count %1$d",
            baseline="Total %1$d", translation="Contagem %1$d", reviewRequired=False))
        changes = plan(self.bundle, self.roots)
        self.assertEqual(len(changes), 2)
        self.assertTrue(all("values-pt-rBR" in str(path) for path in changes))
        self.assertTrue(any("Novo" in text for text in changes.values()))
        self.assertTrue(any("Contagem %1$d" in text for text in changes.values()))
        self.assertTrue(any("App BR" in text for text in changes.values()))

    def test_host_override_cannot_be_routed_to_kit(self):
        self.entry.update(key="overridden", source="Kit", baseline="Kit")
        with self.assertRaisesRegex(ValueError, "owner/path"):
            plan(self.bundle, self.roots)

    def test_stale_source_and_baseline_and_unreviewed(self):
        for field, value in [("source", "Old"), ("baseline", "Old"), ("reviewRequired", True)]:
            bundle = copy.deepcopy(self.bundle)
            bundle["entries"][0][field] = value
            with self.assertRaises(ValueError):
                plan(bundle, self.roots)

    def test_wrong_placeholders(self):
        self.bundle["entries"] = [dict(key="count", repository=NESLAND,
            sourcePath="app/src/main/res/values/strings.xml", source="Count %1$d",
            baseline="Total %1$d", translation="Contagem %1$s", reviewRequired=False)]
        with self.assertRaisesRegex(ValueError, "formatting"):
            plan(self.bundle, self.roots)

    def test_escaped_text_and_idempotence(self):
        value = 'A & <B> "quoted" \\ slash\nnext'
        self.assertEqual(android_text(ET.fromstring("<string>" + encode_android(value) + "</string>")), value)
        self.entry["translation"] = value
        changes = plan(self.bundle, self.roots)
        for path, text in changes.items():
            path.write_text(text, encoding="utf-8")
        self.assertEqual(plan(self.bundle, self.roots), {})

    def test_reject_duplicate_and_path_traversal(self):
        self.bundle["entries"].append(copy.deepcopy(self.entry))
        with self.assertRaisesRegex(ValueError, "duplicate"):
            plan(self.bundle, self.roots)
        self.bundle["entries"].pop()
        self.entry["sourcePath"] = "../../.github/workflows/ci.yml"
        with self.assertRaisesRegex(ValueError, "resource identity"):
            plan(self.bundle, self.roots)

    def test_tasker_own_text_and_missing_locale(self):
        bundle = dict(schema=1, app=TASKER, locale="pl", entries=[dict(key="host", repository=TASKER,
            sourcePath="app/src/main/res/values/strings.xml", source="Tasker", baseline="Tasker",
            translation="Tasker po polsku", reviewRequired=False)])
        changes = plan(bundle, self.roots)
        self.assertEqual(len(changes), 1)
        path = next(iter(changes))
        self.assertTrue(path.is_relative_to(self.roots[TASKER]))
        self.assertIn("values-pl", str(path))


if __name__ == "__main__":
    unittest.main()
