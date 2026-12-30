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

    def test_normalizes_arabic_kaf_and_yeh(self):
        result = analyze("كلمه علي کلمه علی")
        self.assertEqual(result["word_count"], 4)
        self.assertEqual(result["repeated_concepts"][0]["term"], "کلمه")
        self.assertEqual(result["repeated_concepts"][0]["count"], 2)

    def test_keeps_zwnj_compounds_as_single_words(self):
        result = analyze("می‌رود. این دستگاه فعال می‌شود.")
        self.assertEqual(result["word_count"], 5)
        self.assertEqual(result["sentence_count"], 2)

    def test_recognizes_spaced_persian_compound_verb(self):
        result = analyze("این دستگاه به صورت خودکار فعال می شود.")
        self.assertEqual(len(result["potential_claims"]), 1)

    def test_detects_persian_uncertainty_phrase(self):
        result = analyze("گفته می‌شود این نتیجه شاید درست باشد.")
        self.assertIn("گفته می شود", result["uncertainty_markers"])
        self.assertIn("شاید", result["uncertainty_markers"])

    def test_does_not_match_english_uncertainty_inside_another_word(self):
        result = analyze("The almightiness of the system is notable.")
        self.assertNotIn("might", result["uncertainty_markers"])


if __name__ == "__main__":
    unittest.main()
