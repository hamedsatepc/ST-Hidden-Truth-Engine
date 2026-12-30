import unittest
from engine.analyzer import analyze


class AnalyzerTests(unittest.TestCase):
    def test_counts_words_and_sentences(self):
        result = analyze("This is a test. Another sentence!")
        self.assertEqual(result["word_count"], 6)
        self.assertEqual(result["sentence_count"], 2)

    def test_flags_uncertainty(self):
        result = analyze("Maybe this claim is true.")
        self.assertEqual(len(result["uncertainty_markers"]), 1)

    def test_report_contains_limitations(self):
        self.assertTrue(analyze("A statement.")["limitations"])


if __name__ == "__main__":
    unittest.main()
