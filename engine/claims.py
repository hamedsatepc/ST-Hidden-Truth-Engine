"""Conservative, explainable contradiction-candidate detection.

This module only compares statements inside the supplied text. It does not
verify claims against the world and intentionally labels matches as candidates.
"""
import re
from itertools import combinations

TOKEN = re.compile(r"[\wآ-ی]+", re.UNICODE)
NEGATION = {
    "not", "no", "never", "neither", "isn't", "aren't", "wasn't", "weren't",
    "doesn't", "don't", "didn't", "cannot", "can't", "won't",
    "نیست", "نیستند", "نبود", "نبودند", "نمی", "نشد", "نمی‌شود", "نمی‌شود",
}
STOP = set("""
a an the is are was were be been being of to in on at for and or but with
this that these those it its as by from not no never
""".split())


def _tokens(sentence):
    return [t.casefold() for t in TOKEN.findall(sentence)]


def _polarity(tokens):
    return -1 if any(t in NEGATION or t.startswith("نمی") for t in tokens) else 1


def find_contradiction_candidates(sentences, threshold=0.6):
    """Return pairs with strong lexical overlap and opposite negation polarity."""
    prepared = []
    for index, sentence in enumerate(sentences):
        tokens = _tokens(sentence)
        content = {t for t in tokens if len(t) > 1 and t not in STOP and t not in NEGATION}
        if content:
            prepared.append((index, sentence, content, _polarity(tokens)))

    candidates = []
    for left, right in combinations(prepared, 2):
        shared = left[2] & right[2]
        union = left[2] | right[2]
        similarity = len(shared) / len(union) if union else 0
        if left[3] != right[3] and similarity >= threshold:
            candidates.append({
                "sentence_indices": [left[0], right[0]],
                "statements": [left[1], right[1]],
                "lexical_overlap": round(similarity, 3),
                "reason": "High lexical overlap with opposite negation polarity.",
                "confidence": "low",
                "status": "candidate_only",
            })
    return candidates
