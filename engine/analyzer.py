"""Transparent text-signal analyzer. It does not establish factual truth."""
import argparse
import json
import re
from collections import Counter
from pathlib import Path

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
    pattern = r"(?<![\w])" + re.escape(term) + r"(?![\w])"
    return re.search(pattern, text, flags=re.IGNORECASE) is not None


def analyze(text: str) -> dict:
    normalized = normalize_text(text)
    words = tokenize(normalized)
    sentences = split_sentences(normalized)
    claims = [sentence for sentence in sentences if CLAIM_MARKERS.search(sentence)]

    uncertainty_text = normalized.replace("\u200c", " ").casefold()
    uncertainty = [
        term for term in UNCERTAINTY_TERMS
        if _contains_term(uncertainty_text, term.casefold())
    ]

    frequencies = Counter(
        word for word in words
        if len(word) > 2 and word not in STOP and not word.isdigit()
    )
    return {
        "word_count": len(words),
        "sentence_count": len(sentences),
        "potential_claims": claims[:20],
        "contradiction_candidates": find_contradiction_candidates(sentences),
        "uncertainty_markers": uncertainty,
        "repeated_concepts": [
            {"term": term, "count": count}
            for term, count in frequencies.most_common(20)
            if count > 1
        ],
        "limitations": [
            "No external sources were consulted.",
            "Claim markers are heuristic and may produce false positives or miss claims.",
            "Repeated words are not proof of meaningful relationships.",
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
