"""Transparent text-signal analyzer. It does not establish factual truth."""
import argparse
import json
import re
from collections import Counter
from pathlib import Path
from engine.claims import find_contradiction_candidates

UNCERTAINTY = re.compile(r"\b(maybe|perhaps|possibly|probably|allegedly|apparently|might|could|should|seems|suggests|unclear)\b|شاید|احتمالا|احتمالاً|ظاهراً|ظاهرا|ممکن است", re.I)
CLAIM_MARKERS = re.compile(r"\b(is|are|was|were|will|proves|shows|causes|always|never|all|none)\b|است|هست|نیست|همیشه|هرگز|ثابت می‌کند|نشان می‌دهد", re.I)
TOKEN = re.compile(r"[\wآ-ی]+", re.UNICODE)
STOP = set("the and for that with this from have are was were has had not but you your their they them then than into about after before when where what which who will would could should can may might must also there here".split())

def analyze(text: str) -> dict:
    words = TOKEN.findall(text)
    sentences = [s.strip() for s in re.split(r"[.!?؟]+", text) if s.strip()]
    claims = [s for s in sentences if CLAIM_MARKERS.search(s)]
    uncertainty = UNCERTAINTY.findall(text)
    frequencies = Counter(w.casefold() for w in words if len(w) > 3 and w.casefold() not in STOP and not w.isdigit())
    return {
        "word_count": len(words),
        "sentence_count": len(sentences),
        "potential_claims": claims,
        "contradiction_candidates": find_contradiction_candidates(sentences),
        "uncertainty_markers": uncertainty,
        "repeated_concepts": [{"term": term, "count": count} for term, count in frequencies.most_common(20) if count > 1],
        "limitations": ["No external sources were consulted.", "Claim markers are heuristic and may produce false positives or miss claims.", "Repeated words are not proof of meaningful relationships.", "This report does not determine whether claims are true or false."],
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
    Path(args.output).write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(f"Analysis report written to {args.output}")

if __name__ == "__main__":
    main()
