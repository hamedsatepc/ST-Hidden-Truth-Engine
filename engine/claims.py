"""Conservative, explainable contradiction-candidate detection.

This module only compares statements inside the supplied text. It does not
verify claims against the world and intentionally labels matches as candidates.
"""
import re
from itertools import combinations

from engine.text_utils import tokenize

NEGATION = {
    "not", "no", "never", "neither", "isn't", "aren't", "wasn't", "weren't",
    "doesn't", "don't", "didn't", "cannot", "can't", "won't",
    "نیست", "نیستند", "نبود", "نبودند", "نشد", "نشدند", "نه", "هرگز", "نخواهد",
}
STOP = set("""
a an the is are was were be been being of to in on at for and or but with
this that these those it its as by from not no never یک و یا اما از به در با
برای که این آن را است هست بود شد می شود خواهد باید اگر تا
""".split())
ENGLISH_NEGATION = re.compile(
    r"\b(?:not|never|no|cannot|can't|won't|isn't|aren't|wasn't|weren't|don't|doesn't|didn't)\b",
    re.IGNORECASE,
)


def _tokens(sentence):
    return tokenize(sentence)


def _polarity(sentence, tokens):
    return -1 if ENGLISH_NEGATION.search(sentence) or any(
        token in NEGATION or token.startswith("نمی") or token.startswith("نخواهد")
        for token in tokens
    ) else 1


def find_contradiction_candidates(sentences, threshold=0.6):
    """Return pairs with strong lexical overlap and opposite negation polarity."""
    prepared = []
    for index, sentence in enumerate(sentences):
        tokens = _tokens(sentence)
        content = {
            token for token in tokens
            if len(token) > 1 and token not in STOP and token not in NEGATION
            and not token.startswith("نمی") and not token.startswith("نخواهد")
        }
        if content:
            prepared.append((index, sentence, content, _polarity(sentence, tokens)))

    candidates = []
    for left, right in combinations(prepared, 2):
        shared = left[2] & right[2]
        union = left[2] | right[2]
        similarity = len(shared) / len(union) if union else 0
        if left[3] != right[3] and len(shared) >= 2 and similarity >= threshold:
            candidates.append({
                "sentence_indices": [left[0], right[0]],
                "statements": [left[1], right[1]],
                "shared_terms": sorted(shared),
                "lexical_overlap": round(similarity, 3),
                "reason": "High lexical overlap with opposite negation polarity.",
                "confidence": "low",
                "status": "candidate_only",
            })
    return candidates[:10]
