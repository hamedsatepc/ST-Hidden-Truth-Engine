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


if __name__ == "__main__":
    unittest.main()
