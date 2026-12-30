import unittest

from engine.analyzer import analyze


class ExplainableAnalysisSignalTests(unittest.TestCase):
    def test_extracts_absolute_language_with_sentence_context(self):
        report = analyze("همه افراد همیشه موفق هستند. This result is guaranteed.")
        self.assertEqual(len(report["absolute_language_signals"]), 2)
        first = report["absolute_language_signals"][0]
        self.assertEqual(first["sentence_index"], 1)
        self.assertIn("همه", first["matched_terms"])
        self.assertIn("همیشه", first["matched_terms"])
        self.assertIn(
            "guaranteed",
            report["absolute_language_signals"][1]["matched_terms"],
        )

    def test_extracts_causal_and_attribution_language(self):
        report = analyze(
            "این تغییر باعث افزایش فروش شد. طبق گزارش رسمی، فروش رشد کرد."
        )
        self.assertTrue(any("باعث" in item["matched_terms"]
                            for item in report["causal_signals"]))
        self.assertTrue(any("طبق" in item["matched_terms"]
                            for item in report["attribution_signals"]))
        self.assertTrue(any("گزارش" in item["matched_terms"]
                            for item in report["attribution_signals"]))

    def test_extracts_numbers_after_persian_digit_normalization(self):
        report = analyze("فروش در سال ۱۴۰۴ به ۲۵ درصد رسید.")
        self.assertEqual(len(report["numeric_statements"]), 1)
        numbers = report["numeric_statements"][0]["numbers"]
        self.assertIn("1404", numbers)
        self.assertIn("25", numbers)

    def test_reports_paragraph_and_sentence_statistics(self):
        report = analyze(
            "The first claim is clear. Another claim is here.\n\nA third statement follows."
        )
        self.assertEqual(report["paragraph_count"], 2)
        self.assertEqual(report["sentence_count"], 3)
        self.assertGreater(report["average_words_per_sentence"], 0)

    def test_detects_near_duplicate_sentences_with_positions(self):
        report = analyze(
            "The engine is active today. The engine is active today."
        )
        self.assertEqual(len(report["similar_sentence_candidates"]), 1)
        pair = report["similar_sentence_candidates"][0]
        self.assertEqual(pair["sentence_indices"], [1, 2])
        self.assertEqual(pair["lexical_similarity"], 1.0)

    def test_opposite_polarity_pair_is_not_reported_as_near_duplicate(self):
        report = analyze(
            "The engine is active today. The engine is not active today."
        )
        self.assertEqual(report["similar_sentence_candidates"], [])
        self.assertEqual(len(report["contradiction_candidates"]), 1)

    def test_empty_input_has_zero_paragraphs_and_average(self):
        report = analyze("")
        self.assertEqual(report["paragraph_count"], 0)
        self.assertEqual(report["average_words_per_sentence"], 0.0)


if __name__ == "__main__":
    unittest.main()
