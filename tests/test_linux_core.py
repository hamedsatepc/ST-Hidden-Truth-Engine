import unittest

from engine.analyzer import analyze
from linux.core import (
    APP_VERSION,
    build_relationship_graph,
    clean_wikipedia_snippet,
    make_export_payload,
)


class LinuxDesktopCoreTests(unittest.TestCase):
    def test_export_contains_versioned_analysis_and_privacy_notice(self):
        report = analyze("This is an example statement. This is another example statement.")
        payload = make_export_payload(report, [])
        self.assertEqual(payload["schemaVersion"], "1.0")
        self.assertEqual(payload["applicationVersion"], APP_VERSION)
        self.assertIn("privacyNotice", payload)
        self.assertIn("analysis", payload)
        self.assertNotIn("originalText", payload)

    def test_graph_marks_manual_source_assessments_as_user_assigned(self):
        report = analyze("This technology is useful in many cases.")
        sources = [{
            "title": "Example source",
            "url": "https://example.org/article",
            "provider": "Wikipedia",
            "query": "This technology is useful in many cases.",
            "assessment": "supports",
        }]
        graph = build_relationship_graph(report, sources)
        edge = next(item for item in graph["edges"] if item["type"] == "user_assessed_supports")
        self.assertEqual(edge["status"], "user_assigned")
        self.assertTrue(any(node["type"] == "source" for node in graph["nodes"]))

    def test_unassessed_source_is_not_labeled_as_support_or_opposition(self):
        report = analyze("A statement that should be reviewed.")
        graph = build_relationship_graph(report, [{
            "title": "Unknown source",
            "url": "https://example.org",
            "query": "A statement that should be reviewed.",
            "assessment": "unassessed",
        }])
        edge = next(item for item in graph["edges"] if item["type"] == "unassessed")
        self.assertEqual(edge["status"], "unassessed")

    def test_wikipedia_snippet_strips_markup(self):
        value = clean_wikipedia_snippet(
            'A <span class="searchmatch">sample</span> &amp; a result'
        )
        self.assertEqual(value, "A sample & a result")


if __name__ == "__main__":
    unittest.main()
