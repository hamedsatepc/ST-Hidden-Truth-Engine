import unittest

from engine.claims import find_contradiction_candidates


class ContradictionCandidateTests(unittest.TestCase):
    def test_detects_opposite_negation_with_shared_terms(self):
        result = find_contradiction_candidates([
            "The sky is blue.",
            "The sky is not blue.",
        ])
        self.assertEqual(len(result), 1)
        self.assertEqual(result[0]["status"], "candidate_only")
        self.assertIn("sky", result[0]["shared_terms"])

    def test_does_not_flag_same_polarity(self):
        result = find_contradiction_candidates([
            "The sky is blue.",
            "The ocean is blue.",
        ])
        self.assertEqual(result, [])

    def test_keeps_unrelated_sentences_separate(self):
        result = find_contradiction_candidates([
            "The sky is blue.",
            "The engine is not working.",
        ])
        self.assertEqual(result, [])

    def test_detects_persian_opposite_polarity(self):
        result = find_contradiction_candidates([
            "تهران پایتخت ایران است.",
            "تهران پایتخت ایران نیست.",
        ])
        self.assertEqual(len(result), 1)
        self.assertEqual(result[0]["status"], "candidate_only")
        self.assertIn("تهران", result[0]["shared_terms"])

    def test_rejects_pairs_below_jaccard_threshold(self):
        result = find_contradiction_candidates([
            "The engine is active today.",
            "The engine is not active today under all operating conditions.",
        ])
        self.assertEqual(result, [])

    def test_detects_english_contraction_negation(self):
        result = find_contradiction_candidates([
            "The engine is active today.",
            "The engine isn't active today.",
        ])
        self.assertEqual(len(result), 1)


if __name__ == "__main__":
    unittest.main()
