"""Shared Unicode normalization and tokenization for text analysis."""
import unicodedata
import re

TOKEN = re.compile(r"[^\W_]+(?:\u200c[^\W_]+)*", re.UNICODE)
SENTENCE_SPLIT = re.compile(r"(?<=[.!?؟؛。])\s+|\n+")

_ARABIC_TO_PERSIAN = str.maketrans({
    "\u064a": "\u06cc",  # Arabic Yeh
    "\u0649": "\u06cc",  # Alef Maksura
    "\u0643": "\u06a9",  # Arabic Kaf
})


def normalize_text(text: str) -> str:
    """Normalize common Arabic/Persian variants while preserving ZWNJ."""
    source = unicodedata.normalize("NFKC", text).translate(_ARABIC_TO_PERSIAN)
    output = []
    for char in source:
        code = ord(char)
        category = unicodedata.category(char)
        if char == "\u0640" or category == "Mn":
            continue
        if char in {"\u200e", "\u200f", "\u202a", "\u202b", "\u202c", "\u202d", "\u202e"}:
            continue
        if 0x0660 <= code <= 0x0669:
            output.append(chr(ord("0") + code - 0x0660))
        elif 0x06F0 <= code <= 0x06F9:
            output.append(chr(ord("0") + code - 0x06F0))
        else:
            output.append(char)
    return "".join(output)


def tokenize(text: str) -> list[str]:
    """Return Unicode words, retaining ZWNJ compounds as one token."""
    return [match.group(0).casefold() for match in TOKEN.finditer(normalize_text(text))]


def split_sentences(text: str) -> list[str]:
    """Split normalized text at sentence punctuation or line breaks."""
    normalized = normalize_text(text).strip()
    if not normalized:
        return []
    return [
        sentence.strip()
        for sentence in SENTENCE_SPLIT.split(normalized)
        if sentence.strip()
    ]
