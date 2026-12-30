"""Transparent text-signal analyzer. It does not establish factual truth."""
import argparse
import json
import re
from collections import Counter
from pathlib import Path

from engine.analysis_signals import (
    ABSOLUTE_TERMS,
    ATTRIBUTION_TERMS,
    CAUSAL_TERMS,
    NUMBER_PATTERN,
    extract_numeric_statements,
    extract_text_signals,
    find_similar_sentence_candidates,
)
from engine.claims import find_contradiction_candidates
from engine.text_utils import normalize_text, split_sentences, tokenize

UNCERTAINTY_TERMS = (
    "maybe", "perhaps", "possibly", "probably", "allegedly", "apparently",
    "might", "could", "should", "seems", "suggests", "unclear", "unknown", "it is possible",
    "احتمالا", "احتمالاً", "شاید", "ممکن", "ممکن است", "احتمالی",
    "ظاهرا", "ظاهراً", "گفته می شود", "نامشخص", "بعید است", "به نظر می رسد",
)
CLAIM_MARKERS = re.compile(
    r"\b(is|are|was|were|will|proves|shows|causes|always|never|all|none|has|have)\b"
    r"|است|هست|نیست|نیستند|بود|شد|می‌شود|می\s+شود|خواهد|باید|همیشه|هرگز|دارند|دارد",
    re.IGNORECASE,
)
STOP = set("""
the and for that with this from have are was were has had not but you your
their they them then than into about after before when where what which who
will would could should can may might must also there here یک و یا اما از به
در با برای که این آن را است هست بود شد می شود خواهد باید اگر تا هرگز همیشه
""".split())


def _contains_term(text: str, term: str) -> bool:
    normalized_term = term.replace("\u200c", " ")
    pattern = r"(?<![\w])" + re.escape(normalized_term) + r"(?![\w])"
    return re.search(pattern, text, flags=re.IGNORECASE | re.UNICODE) is not None


def analyze(text: str) -> dict:
    normalized = normalize_text(text).strip()
    words = tokenize(normalized)
    sentences = split_sentences(normalized)
    potential_claims = [
        sentence for sentence in sentences
        if len(tokenize(sentence)) >= 4
        and (CLAIM_MARKERS.search(sentence) or NUMBER_PATTERN.search(sentence))
    ]

    uncertainty_text = normalized.replace("\u200c", " ").casefold()
    uncertainty = [
        term for term in UNCERTAINTY_TERMS
        if _contains_term(uncertainty_text, term.casefold())
    ]

    frequencies = Counter(
        word for word in words
        if len(word) > 2 and word not in STOP and not word.isdigit()
    )
    paragraphs = [
        paragraph for paragraph in re.split(r"\n\s*\n+", normalized)
        if paragraph.strip()
    ]
    return {
        "word_count": len(words),
        "sentence_count": len(sentences),
        "paragraph_count": max(1, len(paragraphs)) if normalized else 0,
        "average_words_per_sentence": round(len(words) / len(sentences), 1) if sentences else 0.0,
        "potential_claims": potential_claims[:30],
        "contradiction_candidates": find_contradiction_candidates(sentences),
        "uncertainty_markers": list(dict.fromkeys(uncertainty)),
        "absolute_language_signals": extract_text_signals(sentences, ABSOLUTE_TERMS),
        "causal_signals": extract_text_signals(sentences, CAUSAL_TERMS),
        "attribution_signals": extract_text_signals(sentences, ATTRIBUTION_TERMS),
        "numeric_statements": extract_numeric_statements(sentences),
        "similar_sentence_candidates": find_similar_sentence_candidates(sentences),
        "repeated_concepts": [
            {"term": term, "count": count}
            for term, count in frequencies.most_common(20)
            if count > 1
        ],
        "limitations": [
            "No external sources were consulted.",
            "Claim markers are heuristic and may produce false positives or miss claims.",
            "Absolute and causal language markers are not proof of manipulation or causation.",
            "Source-attribution markers do not establish that a cited source exists or is reliable.",
            "Numeric extraction identifies values but does not validate them.",
            "Repeated words and similar sentences are review cues, not proof of meaningful relationships.",
            "Contradiction candidates are based on lexical overlap and negation cues only.",
            "This report does not determine whether claims are true or false.",
        ],
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--text", help="Text to analyze")
    parser.add_argument("--input", help="UTF-8 text file")
    parser.add_argument("--output", default="report.json")
    args = parser.parse_args()
    if bool(args.text) == bool(args.input):
        parser.error("provide exactly one of --text or --input")
    text = args.text if args.text is not None else Path(args.input).read_text(encoding="utf-8")
    if not text.strip():
        parser.error("input text is empty")
    report = analyze(text)
    Path(args.output).write_text(
        json.dumps(report, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )
    print(f"Analysis report written to {args.output}")


if __name__ == "__main__":
    main()
