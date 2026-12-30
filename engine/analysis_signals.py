"""Explainable text signals used by the Python report generator.

These are linguistic cues for human review, not evidence that a claim is true.
"""
import re

from engine.text_utils import normalize_text, tokenize

ABSOLUTE_TERMS = (
    "always", "never", "everyone", "everybody", "all", "none", "no one",
    "impossible", "guaranteed", "certainly", "undoubtedly", "without exception",
    "همیشه", "هرگز", "همگان", "همه", "تمام", "هیچ کس", "هیچ‌کس",
    "قطعا", "قطعاً", "مطلقا", "مطلقاً", "تضمین", "بدون استثنا", "بی شک", "بی‌شک",
)
CAUSAL_TERMS = (
    "because", "therefore", "thus", "hence", "causes", "caused", "leads to",
    "results in", "due to", "as a result", "consequently", "since",
    "زیرا", "چون", "بنابراین", "در نتیجه", "به همین دلیل", "باعث",
    "منجر به", "ناشی از", "به علت", "در اثر",
)
ATTRIBUTION_TERMS = (
    "according to", "reported by", "the source", "sources say", "study found",
    "research shows", "data shows", "witness said", "officials said", "cited",
    "طبق", "بر اساس", "به گفته", "گزارش", "منبع", "منابع", "پژوهش",
    "مطالعه", "داده ها", "داده‌ها", "شاهد", "اعلام کرد", "ادعا کرد",
)
NUMBER_PATTERN = re.compile(r"(?<![^\W_])\d+(?:[.,:/-]\d+)*(?:\s*[٪%])?", re.UNICODE)
ENGLISH_NEGATION = re.compile(
    r"\b(?:not|never|no|cannot|can't|won't|isn't|aren't|wasn't|weren't|don't|doesn't|didn't)\b",
    re.IGNORECASE,
)
NEGATION = {
    "not", "never", "no", "cannot", "isn't", "aren't", "wasn't", "weren't",
    "don't", "doesn't", "didn't", "نیست", "نیستند", "نبود", "نبودند",
    "نشد", "نشدند", "نه", "هرگز", "نخواهد",
}
STOP = set("""
the a an and or but is are was were be been being to of in on at for from with
by as it this that these those he she they we you i his her their our not no never
یک و یا اما از به در با برای که این آن را است هست بود شد می شود خواهد باید
اگر تا هرگز همیشه
""".split())


def _contains_term(text: str, term: str) -> bool:
    normalized_term = term.replace("\u200c", " ")
    pattern = r"(?<![\w])" + re.escape(normalized_term) + r"(?![\w])"
    return re.search(pattern, text, flags=re.IGNORECASE | re.UNICODE) is not None


def extract_text_signals(sentences, terms):
    """Return sentence-indexed marker matches with the original sentence."""
    results = []
    for index, sentence in enumerate(sentences, start=1):
        searchable = normalize_text(sentence).replace("\u200c", " ").casefold()
        matches = [term for term in terms if _contains_term(searchable, term)]
        if matches:
            results.append({
                "sentence_index": index,
                "sentence": sentence,
                "matched_terms": list(dict.fromkeys(matches)),
            })
    return results[:30]


def extract_numeric_statements(sentences):
    """Find sentences containing numeric tokens; no numeric claim is verified."""
    results = []
    for index, sentence in enumerate(sentences, start=1):
        numbers = list(dict.fromkeys(match.group(0).strip() for match in NUMBER_PATTERN.finditer(sentence)))
        if numbers:
            results.append({
                "sentence_index": index,
                "sentence": sentence,
                "numbers": numbers,
            })
    return results[:30]


def _polarity(sentence):
    if ENGLISH_NEGATION.search(sentence):
        return -1
    tokens = tokenize(sentence)
    return -1 if any(
        token in NEGATION or token.startswith("نمی") or token.startswith("نخواهد")
        for token in tokens
    ) else 1


def _content_tokens(sentence):
    return {
        token for token in tokenize(sentence)
        if len(token) >= 3 and token not in STOP and token not in NEGATION
        and not token.startswith("نمی") and not token.startswith("نخواهد")
        and not token.isdigit()
    }


def find_similar_sentence_candidates(sentences, threshold=0.8):
    """Find highly similar same-polarity sentence pairs for review."""
    candidates = []
    prepared = [
        (index, sentence, _content_tokens(sentence), _polarity(sentence))
        for index, sentence in enumerate(sentences, start=1)
    ]
    for left_index, left in enumerate(prepared):
        for right in prepared[left_index + 1:]:
            if left[3] != right[3]:
                continue
            shared = left[2] & right[2]
            union = left[2] | right[2]
            similarity = len(shared) / len(union) if union else 0.0
            if len(shared) >= 3 and similarity >= threshold:
                candidates.append({
                    "sentence_indices": [left[0], right[0]],
                    "statements": [left[1], right[1]],
                    "shared_terms": sorted(shared),
                    "lexical_similarity": round(similarity, 3),
                })
            if len(candidates) >= 10:
                return candidates
    return candidates
