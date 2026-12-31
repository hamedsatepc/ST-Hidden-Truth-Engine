"""Shared desktop helpers for ST Hidden Truth Engine."""
from __future__ import annotations

from datetime import datetime, timezone
from html import unescape
from html.parser import HTMLParser
import json
from urllib.parse import quote, urlencode
from urllib.request import Request, urlopen

APP_VERSION = "1.1.0"
MAX_INPUT_CHARS = 30_000
PRIVACY_NOTICE = (
    "This report contains extracted sentence excerpts and source snippets. "
    "An excerpt may reproduce part or all of a short input. Review the report "
    "before sharing it. The original full input is not added as a separate field."
)


class _TextOnly(HTMLParser):
    def __init__(self):
        super().__init__()
        self.parts = []

    def handle_data(self, data):
        if data:
            self.parts.append(data)

    def text(self):
        return " ".join(" ".join(self.parts).split())


def clean_wikipedia_snippet(value: str) -> str:
    parser = _TextOnly()
    parser.feed(value or "")
    return unescape(parser.text())


def search_wikipedia(query: str, language: str = "fa", limit: int = 8) -> list[dict]:
    """Search Wikipedia only when explicitly called by the user."""
    query = (query or "").strip()
    if not query:
        return []
    if language not in {"fa", "en"}:
        language = "fa"
    params = urlencode({
        "action": "query",
        "list": "search",
        "srsearch": query[:300],
        "format": "json",
        "utf8": 1,
        "srlimit": max(1, min(int(limit), 10)),
    })
    url = "https://" + language + ".wikipedia.org/w/api.php?" + params
    request = Request(
        url,
        headers={
            "User-Agent": "STHiddenTruthEngine/1.1 (desktop text research application)",
            "Accept": "application/json",
        },
    )
    with urlopen(request, timeout=18) as response:
        payload = json.loads(response.read().decode("utf-8"))
    results = payload.get("query", {}).get("search", [])
    items = []
    for item in results:
        title = str(item.get("title", "")).strip()
        if not title:
            continue
        page_url = "https://" + language + ".wikipedia.org/wiki/" + quote(
            title.replace(" ", "_"), safe="()_-"
        )
        items.append({
            "page_id": item.get("pageid"),
            "title": title,
            "snippet": clean_wikipedia_snippet(item.get("snippet", "")),
            "url": page_url,
            "provider": "Wikipedia",
            "query": query,
            "assessment": "unassessed",
        })
    return items


def build_relationship_graph(report: dict, sources: list[dict] | None = None) -> dict:
    """Build explainable text/source relationships; never assign truth values."""
    sources = sources or []
    nodes: list[dict] = []
    edges: list[dict] = []
    statement_ids: dict[str, str] = {}

    def add_statement(text: str, kind: str = "statement") -> str:
        value = (text or "").strip()
        if value in statement_ids:
            return statement_ids[value]
        node_id = "statement-" + str(len(statement_ids) + 1)
        statement_ids[value] = node_id
        nodes.append({"id": node_id, "type": kind, "label": value})
        return node_id

    for claim in report.get("potential_claims", []):
        add_statement(claim, "potential_claim")

    for pair in report.get("contradiction_candidates", []):
        statements = pair.get("statements", [])
        if len(statements) != 2:
            continue
        left = add_statement(statements[0])
        right = add_statement(statements[1])
        edges.append({
            "from": left,
            "to": right,
            "type": "possible_contradiction",
            "shared_terms": pair.get("shared_terms", []),
            "score": pair.get("lexical_overlap"),
            "status": "candidate_only",
        })

    for pair in report.get("similar_sentence_candidates", []):
        statements = pair.get("statements", [])
        if len(statements) != 2:
            continue
        left = add_statement(statements[0])
        right = add_statement(statements[1])
        edges.append({
            "from": left,
            "to": right,
            "type": "near_duplicate",
            "shared_terms": pair.get("shared_terms", []),
            "score": pair.get("lexical_similarity"),
            "status": "candidate_only",
        })

    for index, source in enumerate(sources, start=1):
        source_id = "source-" + str(index)
        nodes.append({
            "id": source_id,
            "type": "source",
            "label": source.get("title", "Untitled source"),
            "url": source.get("url"),
            "provider": source.get("provider"),
        })
        query = source.get("query", "")
        if query:
            statement_id = add_statement(query, "investigated_query")
            assessment = source.get("assessment", "unassessed")
            edge_type = {
                "supports": "user_assessed_supports",
                "opposes": "user_assessed_opposes",
                "context": "user_assessed_context",
            }.get(assessment, "unassessed")
            edges.append({
                "from": statement_id,
                "to": source_id,
                "type": edge_type,
                "status": "user_assigned" if edge_type != "unassessed" else "unassessed",
            })

    return {
        "nodes": nodes,
        "edges": edges,
        "limitations": [
            "Relationships are lexical review cues, not semantic proof.",
            "Source assessments are explicitly assigned by the user.",
            "An unassessed source is not classified as supporting or opposing.",
            "The graph does not determine whether any statement is true or false.",
        ],
    }


def make_export_payload(report: dict, sources: list[dict] | None = None) -> dict:
    sources = sources or []
    return {
        "schemaVersion": "1.0",
        "application": "ST Hidden Truth Engine Linux",
        "applicationVersion": APP_VERSION,
        "exportedAt": datetime.now(timezone.utc).isoformat(),
        "privacyNotice": PRIVACY_NOTICE,
        "analysis": report,
        "sources": sources,
        "graph": build_relationship_graph(report, sources),
    }


def format_plain_report(report: dict, sources: list[dict] | None = None) -> str:
    sources = sources or []
    lines = [
        "ST Hidden Truth Engine — Linux",
        "Analysis overview",
        "Words: " + str(report.get("word_count", 0)),
        "Sentences: " + str(report.get("sentence_count", 0)),
        "Paragraphs: " + str(report.get("paragraph_count", 0)),
        "Average words per sentence: " + str(report.get("average_words_per_sentence", 0)),
        "",
        "Potential claims",
    ]
    claims = report.get("potential_claims", [])
    lines.extend(["- " + item for item in claims] if claims else ["- None detected"])
    for key, title in (
        ("uncertainty_markers", "Uncertainty markers"),
        ("repeated_concepts", "Repeated concepts"),
        ("absolute_language_signals", "Absolute-language signals"),
        ("causal_signals", "Causal-language signals"),
        ("attribution_signals", "Source-attribution signals"),
        ("numeric_statements", "Numeric statements"),
        ("contradiction_candidates", "Possible contradictions"),
        ("similar_sentence_candidates", "Near-duplicate sentences"),
    ):
        lines.extend(["", title])
        values = report.get(key, [])
        if not values:
            lines.append("- None detected")
        else:
            for item in values:
                if isinstance(item, str):
                    lines.append("- " + item)
                elif isinstance(item, dict):
                    if "term" in item:
                        lines.append("- " + str(item["term"]) + " (" + str(item.get("count", "")) + ")")
                    elif "statements" in item:
                        lines.append("- " + " / ".join(item["statements"]))
                    elif "sentence" in item:
                        lines.append("- " + str(item["sentence"]))
    lines.extend(["", "Retrieved sources"])
    if sources:
        for source in sources:
            assessment = source.get("assessment", "unassessed")
            lines.append("- " + str(source.get("title", "Untitled")) + " — " + assessment)
            lines.append("  " + str(source.get("url", "")))
    else:
        lines.append("- No external sources were retrieved.")
    lines.extend(["", "Limitations"])
    lines.extend("- " + item for item in report.get("limitations", []))
    lines.extend(["", "Privacy notice", PRIVACY_NOTICE])
    lines.extend([
        "",
        "Important: outputs are heuristic review cues. They do not establish truth or falsehood.",
    ])
    return "\n".join(lines)
