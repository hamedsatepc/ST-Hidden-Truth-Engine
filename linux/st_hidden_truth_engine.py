"""Lightweight Tk desktop application for ST Hidden Truth Engine."""
from __future__ import annotations

import json
import os
from pathlib import Path
import sqlite3
import threading
import tkinter as tk
from tkinter import filedialog, messagebox, ttk
import webbrowser

from engine.analyzer import analyze
from linux.core import (
    APP_VERSION,
    MAX_INPUT_CHARS,
    build_relationship_graph,
    format_plain_report,
    make_export_payload,
    search_wikipedia,
)

STRINGS = {
    "en": {
        "title": "ST Hidden Truth Engine",
        "subtitle": "TEXT INTELLIGENCE LAB  ·  LINUX DESKTOP",
        "hero": "Look beyond the obvious.",
        "intro": "Explore claims, uncertainty, contradictions, and recurring ideas hidden inside text.",
        "input": "Text to investigate",
        "placeholder": "Paste an article, statement, conversation, or any text here…",
        "counter": "characters",
        "sample": "Sample",
        "paste": "Paste",
        "clear": "Clear",
        "analyze": "Analyze text",
        "analyzing": "Analyzing…",
        "save": "Save case",
        "copy": "Copy report",
        "json": "Export JSON",
        "text": "Export TXT",
        "hint": "Local analysis runs on this computer. The text is not uploaded during analysis.",
        "overview": "Overview",
        "claims": "Potential claims",
        "signals": "Language signals",
        "relationships": "Relationships",
        "sources": "Sources",
        "history": "History",
        "words": "Words",
        "sentences": "Sentences",
        "paragraphs": "Paragraphs",
        "average": "Avg. words / sentence",
        "summary": "Analysis summary",
        "empty": "Run an analysis to see findings here.",
        "no_claims": "No potential claims detected.",
        "choose_claim": "Claim or custom search phrase",
        "search": "Search Wikipedia",
        "searching": "Searching Wikipedia…",
        "search_language": "Search language",
        "open": "Open source",
        "supports": "Supports",
        "opposes": "Opposes",
        "context": "Context",
        "unassessed": "Unassessed",
        "source_hint": "Online search is optional and sends only the selected phrase to Wikipedia.",
        "source_detail": "Select a result to inspect its snippet and assessment.",
        "relation": "Relationship",
        "evidence": "Shared terms / statements",
        "score": "Score",
        "load": "Open case",
        "delete": "Delete case",
        "date": "Saved",
        "case_title": "Case",
        "no_history": "No saved cases yet.",
        "save_ok": "Investigation saved locally.",
        "deleted": "Saved case deleted.",
        "nothing_to_export": "Analyze text before exporting a report.",
        "need_text": "Enter some text first.",
        "too_long": "The input limit is 30,000 characters.",
        "no_selection": "Select a saved case first.",
        "select_source": "Select a source first.",
        "search_error": "Wikipedia search failed",
        "no_results": "No results found.",
        "ready": "Ready",
        "theme": "Dark mode",
        "light": "Light mode",
        "language": "فارسی",
        "privacy": "Privacy & limitations",
        "privacy_text": "The analysis is heuristic, not a truth verdict. Extracted excerpts may reproduce all of a short input. Review exported reports before sharing.",
        "warning": "Not fact-checked",
        "limitations": "Important limitations",
        "source_status": "User assessment",
        "status": "Status",
        "no_sources": "No external sources searched.",
        "clipboard_error": "Could not read the clipboard.",
        "save_error": "Could not save this case.",
        "export_done": "Report exported.",
        "copy_done": "Report copied.",
        "about": "About",
    },
    "fa": {
        "title": "موتور کشف حقایق پنهان ST",
        "subtitle": "آزمایشگاه هوشمندی متن  ·  نسخه دسکتاپ لینوکس",
        "hero": "فراتر از ظاهر متن را ببین.",
        "intro": "ادعاها، عدم‌قطعیت‌ها، تناقض‌های احتمالی و مفاهیم تکرارشونده را در متن بررسی کن.",
        "input": "متن مورد بررسی",
        "placeholder": "مقاله، خبر، گفتگو یا هر متن دیگری را اینجا وارد کن…",
        "counter": "کاراکتر",
        "sample": "نمونه",
        "paste": "چسباندن",
        "clear": "پاک کردن",
        "analyze": "تحلیل متن",
        "analyzing": "در حال تحلیل…",
        "save": "ذخیره پرونده",
        "copy": "کپی گزارش",
        "json": "خروجی JSON",
        "text": "خروجی متنی",
        "hint": "تحلیل روی همین رایانه انجام می‌شود و متن در مرحله تحلیل آپلود نمی‌شود.",
        "overview": "نمای کلی",
        "claims": "ادعاهای احتمالی",
        "signals": "نشانه‌های زبانی",
        "relationships": "ارتباط‌ها",
        "sources": "منابع",
        "history": "تاریخچه",
        "words": "واژه‌ها",
        "sentences": "جمله‌ها",
        "paragraphs": "پاراگراف‌ها",
        "average": "میانگین واژه در جمله",
        "summary": "خلاصه تحلیل",
        "empty": "برای مشاهده نتایج، ابتدا متن را تحلیل کن.",
        "no_claims": "ادعای احتمالی مشخصی پیدا نشد.",
        "choose_claim": "ادعا یا عبارت دلخواه برای جست‌وجو",
        "search": "جست‌وجو در ویکی‌پدیا",
        "searching": "در حال جست‌وجو در ویکی‌پدیا…",
        "search_language": "زبان جست‌وجو",
        "open": "باز کردن منبع",
        "supports": "تأییدکننده",
        "opposes": "مخالف",
        "context": "زمینه‌ای",
        "unassessed": "ارزیابی‌نشده",
        "source_hint": "جست‌وجوی آنلاین اختیاری است و فقط عبارت انتخاب‌شده را به ویکی‌پدیا می‌فرستد.",
        "source_detail": "برای دیدن خلاصه و ارزیابی، یک نتیجه را انتخاب کن.",
        "relation": "نوع ارتباط",
        "evidence": "واژه‌های مشترک / جمله‌ها",
        "score": "امتیاز",
        "load": "باز کردن پرونده",
        "delete": "حذف پرونده",
        "date": "زمان ذخیره",
        "case_title": "پرونده",
        "no_history": "هنوز پرونده‌ای ذخیره نشده است.",
        "save_ok": "پرونده به‌صورت محلی ذخیره شد.",
        "deleted": "پرونده ذخیره‌شده حذف شد.",
        "nothing_to_export": "برای گرفتن خروجی ابتدا متنی را تحلیل کن.",
        "need_text": "ابتدا مقداری متن وارد کن.",
        "too_long": "حداکثر طول متن ۳۰٬۰۰۰ کاراکتر است.",
        "no_selection": "ابتدا یک پرونده ذخیره‌شده را انتخاب کن.",
        "select_source": "ابتدا یک منبع را انتخاب کن.",
        "search_error": "جست‌وجوی ویکی‌پدیا ناموفق بود",
        "no_results": "نتیجه‌ای پیدا نشد.",
        "ready": "آماده",
        "theme": "حالت تاریک",
        "light": "حالت روشن",
        "language": "English",
        "privacy": "حریم خصوصی و محدودیت‌ها",
        "privacy_text": "تحلیل‌ها فقط نشانه‌های ابتکاری هستند و حکم حقیقت نیستند. گزیده‌های استخراج‌شده ممکن است تمام یک ورودی کوتاه را بازتاب دهند؛ پیش از اشتراک‌گذاری خروجی را بررسی کن.",
        "warning": "راستی‌آزمایی نشده",
        "limitations": "محدودیت‌های مهم",
        "source_status": "ارزیابی کاربر",
        "status": "وضعیت",
        "no_sources": "هنوز منبع بیرونی جست‌وجو نشده است.",
        "clipboard_error": "خواندن کلیپ‌بورد ممکن نبود.",
        "save_error": "ذخیره پرونده ممکن نشد.",
        "export_done": "گزارش صادر شد.",
        "copy_done": "گزارش کپی شد.",
        "about": "درباره",
    },
}


class HiddenTruthDesktop:
    def __init__(self, root: tk.Tk):
        self.root = root
        self.language = "fa"
        self.dark = False
        self.current_input = ""
        self.report = None
        self.sources: list[dict] = []
        self.graph = {"nodes": [], "edges": []}
        self.analyzing = False
        self.searching = False
        self.db_path = self._database_path()
        self._init_database()
        self.build_ui()
        self.refresh_history()

    def t(self, key: str) -> str:
        return STRINGS[self.language].get(key, STRINGS["en"].get(key, key))

    def _database_path(self) -> Path:
        base = Path(os.environ.get("XDG_DATA_HOME", Path.home() / ".local" / "share"))
        return base / "st-hidden-truth-engine" / "history.sqlite3"

    def _connect(self):
        self.db_path.parent.mkdir(parents=True, exist_ok=True)
        connection = sqlite3.connect(self.db_path)
        connection.row_factory = sqlite3.Row
        return connection

    def _init_database(self):
        with self._connect() as db:
            db.execute("""
                CREATE TABLE IF NOT EXISTS investigations (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    title TEXT NOT NULL,
                    text TEXT NOT NULL,
                    created_at TEXT NOT NULL
                )
            """)

    def build_ui(self):
        for child in self.root.winfo_children():
            child.destroy()

        self.root.title(self.t("title") + "  ·  " + APP_VERSION)
        self.root.geometry("1160x850")
        self.root.minsize(860, 680)
        bg = "#edf1f8" if not self.dark else "#111827"
        surface = "#ffffff" if not self.dark else "#1e293b"
        fg = "#20283a" if not self.dark else "#e5eaf4"
        muted = "#748096" if not self.dark else "#9aa8bd"
        accent = "#626ed4" if not self.dark else "#9aa5ff"
        entry_bg = "#f8faff" if not self.dark else "#111c2f"
        border = "#dce3ef" if not self.dark else "#334155"
        self.colors = {"bg": bg, "surface": surface, "fg": fg, "muted": muted,
                       "accent": accent, "entry": entry_bg, "border": border}
        self.root.configure(bg=bg)
        style = ttk.Style(self.root)
        style.theme_use("clam")
        style.configure("TFrame", background=bg)
        style.configure("Card.TFrame", background=surface)
        style.configure("TLabel", background=bg, foreground=fg, font=("TkDefaultFont", 10))
        style.configure("Card.TLabel", background=surface, foreground=fg)
        style.configure("Muted.TLabel", background=surface, foreground=muted)
        style.configure("Hero.TLabel", background=bg, foreground=fg, font=("TkDefaultFont", 21, "bold"))
        style.configure("Brand.TLabel", background=bg, foreground=accent, font=("TkDefaultFont", 12, "bold"))
        style.configure("TButton", padding=(11, 7), font=("TkDefaultFont", 9))
        style.configure("Primary.TButton", background=accent, foreground="#ffffff", padding=(15, 9), font=("TkDefaultFont", 10, "bold"))
        style.map("Primary.TButton", background=[("active", accent), ("disabled", border)])
        style.configure("TNotebook", background=bg, borderwidth=0)
        style.configure("TNotebook.Tab", background=surface, foreground=fg, padding=(12, 8))
        style.map("TNotebook.Tab", background=[("selected", accent)], foreground=[("selected", "#ffffff")])
        style.configure("Treeview", background=surface, fieldbackground=surface, foreground=fg, rowheight=27, bordercolor=border)
        style.configure("Treeview.Heading", background=bg, foreground=muted, font=("TkDefaultFont", 9, "bold"))
        style.map("Treeview", background=[("selected", accent)], foreground=[("selected", "#ffffff")])

        outer = ttk.Frame(self.root, padding=(22, 18))
        outer.pack(fill="both", expand=True)
        header = ttk.Frame(outer)
        header.pack(fill="x")
        brand = ttk.Frame(header)
        brand.pack(side="left", fill="x", expand=True)
        ttk.Label(brand, text="ST", style="Brand.TLabel", font=("TkDefaultFont", 19, "bold")).pack(side="left", padx=(0, 12))
        title_box = ttk.Frame(brand)
        title_box.pack(side="left")
        ttk.Label(title_box, text=self.t("title"), style="Brand.TLabel").pack(anchor="w")
        ttk.Label(title_box, text=self.t("subtitle"), foreground=muted).pack(anchor="w")
        ttk.Button(header, text=self.t("language"), command=self.toggle_language).pack(side="right", padx=(7, 0))
        ttk.Button(header, text=self.t("light") if self.dark else self.t("theme"), command=self.toggle_theme).pack(side="right")

        ttk.Label(outer, text=self.t("hero"), style="Hero.TLabel").pack(anchor="w", pady=(25, 4))
        ttk.Label(outer, text=self.t("intro"), foreground=muted, wraplength=950).pack(anchor="w", pady=(0, 15))

        input_card = ttk.Frame(outer, style="Card.TFrame", padding=14)
        input_card.pack(fill="x", pady=(0, 12))
        input_head = ttk.Frame(input_card, style="Card.TFrame")
        input_head.pack(fill="x")
        ttk.Label(input_head, text=self.t("input"), style="Card.TLabel", font=("TkDefaultFont", 11, "bold")).pack(side="left")
        self.counter_label = ttk.Label(input_head, text="0 / 30,000 " + self.t("counter"), style="Muted.TLabel")
        self.counter_label.pack(side="right")
        text_frame = ttk.Frame(input_card, style="Card.TFrame")
        text_frame.pack(fill="x", pady=(10, 8))
        self.input_text = tk.Text(
            text_frame, height=8, wrap="word", undo=True,
            font=("TkDefaultFont", 11), padx=12, pady=10,
            bg=entry_bg, fg=fg, insertbackground=fg,
            relief="flat", highlightthickness=1,
            highlightbackground=border, highlightcolor=accent,
        )
        self.input_text.pack(side="left", fill="both", expand=True)
        input_scroll = ttk.Scrollbar(text_frame, orient="vertical", command=self.input_text.yview)
        input_scroll.pack(side="right", fill="y")
        self.input_text.configure(yscrollcommand=input_scroll.set)
        self.input_text.insert("1.0", self.current_input)
        self.input_text.tag_configure("rtl", justify="right")
        if self.language == "fa":
            self.input_text.tag_add("rtl", "1.0", "end")
        self.input_text.bind("<KeyRelease>", self.on_input_change)
        self.input_text.bind("<<Paste>>", lambda _event: self.root.after(30, self.on_input_change))

        actions = ttk.Frame(input_card, style="Card.TFrame")
        actions.pack(fill="x")
        ttk.Button(actions, text=self.t("sample"), command=self.insert_sample).pack(side="left")
        ttk.Button(actions, text=self.t("paste"), command=self.paste_text).pack(side="left", padx=5)
        ttk.Button(actions, text=self.t("clear"), command=self.clear_text).pack(side="left", padx=5)
        self.analyze_button = ttk.Button(actions, text=self.t("analyze"), style="Primary.TButton", command=self.run_analysis)
        self.analyze_button.pack(side="right")
        ttk.Label(input_card, text=self.t("hint"), style="Muted.TLabel", wraplength=1000).pack(anchor="w", pady=(8, 0))
        self.update_counter()

        toolbar = ttk.Frame(outer)
        toolbar.pack(fill="x", pady=(0, 10))
        ttk.Button(toolbar, text=self.t("save"), command=self.save_case).pack(side="left")
        ttk.Button(toolbar, text=self.t("copy"), command=self.copy_report).pack(side="left", padx=5)
        ttk.Button(toolbar, text=self.t("json"), command=self.export_json).pack(side="left", padx=5)
        ttk.Button(toolbar, text=self.t("text"), command=self.export_text).pack(side="left", padx=5)
        self.status_label = ttk.Label(toolbar, text=self.t("ready"), foreground=muted)
        self.status_label.pack(side="right")

        self.notebook = ttk.Notebook(outer)
        self.notebook.pack(fill="both", expand=True)
        self._build_overview_tab()
        self._build_claims_tab()
        self._build_signals_tab()
        self._build_relationships_tab()
        self._build_sources_tab()
        self._build_history_tab()

        privacy = ttk.Label(outer, text=self.t("privacy_text"), foreground=muted, wraplength=1080)
        privacy.pack(fill="x", pady=(9, 0))
        if self.report:
            self.render_report()

    def _make_tab(self, key: str):
        frame = ttk.Frame(self.notebook, padding=12)
        self.notebook.add(frame, text=self.t(key))
        return frame

    def _build_overview_tab(self):
        self.overview_tab = self._make_tab("overview")
        metric_row = ttk.Frame(self.overview_tab)
        metric_row.pack(fill="x", pady=(0, 12))
        self.metric_values = {}
        for key in ("words", "sentences", "paragraphs", "average"):
            card = ttk.Frame(metric_row, style="Card.TFrame", padding=12)
            card.pack(side="left", fill="both", expand=True, padx=(0, 7))
            ttk.Label(card, text=self.t(key), style="Muted.TLabel").pack(anchor="w")
            value = ttk.Label(card, text="—", style="Card.TLabel", font=("TkDefaultFont", 19, "bold"))
            value.pack(anchor="w", pady=(5, 0))
            self.metric_values[key] = value
        ttk.Label(self.overview_tab, text=self.t("summary"), font=("TkDefaultFont", 11, "bold")).pack(anchor="w", pady=(5, 6))
        self.overview_text = self._readonly_text(self.overview_tab, height=10)
        self.overview_text.pack(fill="both", expand=True)

    def _build_claims_tab(self):
        self.claims_tab = self._make_tab("claims")
        self.claim_list = tk.Listbox(
            self.claims_tab, bg=self.colors["surface"], fg=self.colors["fg"],
            selectbackground=self.colors["accent"], font=("TkDefaultFont", 10),
            relief="flat", activestyle="none", exportselection=False,
        )
        self.claim_list.pack(side="left", fill="both", expand=True)
        scroll = ttk.Scrollbar(self.claims_tab, orient="vertical", command=self.claim_list.yview)
        scroll.pack(side="right", fill="y")
        self.claim_list.configure(yscrollcommand=scroll.set)
        self.claim_list.bind("<<ListboxSelect>>", self.on_claim_selected)

    def _build_signals_tab(self):
        self.signals_tab = self._make_tab("signals")
        self.signals_text = self._readonly_text(self.signals_tab)
        self.signals_text.pack(fill="both", expand=True)

    def _build_relationships_tab(self):
        self.relationships_tab = self._make_tab("relationships")
        self.relationship_tree = ttk.Treeview(
            self.relationships_tab, columns=("type", "evidence", "score"),
            show="headings", selectmode="browse",
        )
        self.relationship_tree.heading("type", text=self.t("relation"))
        self.relationship_tree.heading("evidence", text=self.t("evidence"))
        self.relationship_tree.heading("score", text=self.t("score"))
        self.relationship_tree.column("type", width=190, stretch=False)
        self.relationship_tree.column("evidence", width=600)
        self.relationship_tree.column("score", width=90, stretch=False, anchor="center")
        self.relationship_tree.pack(fill="both", expand=True)

    def _build_sources_tab(self):
        self.sources_tab = self._make_tab("sources")
        ttk.Label(self.sources_tab, text=self.t("source_hint"), foreground=self.colors["muted"], wraplength=1000).pack(anchor="w", pady=(0, 8))
        search_row = ttk.Frame(self.sources_tab)
        search_row.pack(fill="x", pady=(0, 8))
        self.query_var = tk.StringVar()
        self.query_box = ttk.Combobox(search_row, textvariable=self.query_var)
        self.query_box.pack(side="left", fill="x", expand=True)
        self.query_box.bind("<<ComboboxSelected>>", self.on_claim_selected)
        ttk.Button(search_row, text=self.t("search"), command=self.search_sources).pack(side="left", padx=6)
        self.search_lang = tk.StringVar(value="fa")
        ttk.Combobox(search_row, width=5, textvariable=self.search_lang, values=("fa", "en"), state="readonly").pack(side="left")
        source_columns = ("title", "assessment")
        self.source_tree = ttk.Treeview(self.sources_tab, columns=source_columns, show="headings", height=5, selectmode="browse")
        self.source_tree.heading("title", text=self.t("sources"))
        self.source_tree.heading("assessment", text=self.t("source_status"))
        self.source_tree.column("title", width=650)
        self.source_tree.column("assessment", width=160, stretch=False)
        self.source_tree.pack(fill="both", expand=True)
        self.source_tree.bind("<<TreeviewSelect>>", self.on_source_selected)
        self.source_detail = self._readonly_text(self.sources_tab, height=4)
        self.source_detail.pack(fill="x", pady=(8, 7))
        source_actions = ttk.Frame(self.sources_tab)
        source_actions.pack(fill="x")
        ttk.Button(source_actions, text=self.t("open"), command=self.open_source).pack(side="left")
        ttk.Button(source_actions, text=self.t("supports"), command=lambda: self.assess_source("supports")).pack(side="left", padx=4)
        ttk.Button(source_actions, text=self.t("opposes"), command=lambda: self.assess_source("opposes")).pack(side="left", padx=4)
        ttk.Button(source_actions, text=self.t("context"), command=lambda: self.assess_source("context")).pack(side="left", padx=4)
        ttk.Button(source_actions, text=self.t("unassessed"), command=lambda: self.assess_source("unassessed")).pack(side="left", padx=4)

    def _build_history_tab(self):
        self.history_tab = self._make_tab("history")
        self.history_tree = ttk.Treeview(self.history_tab, columns=("title", "date"), show="headings", selectmode="browse")
        self.history_tree.heading("title", text=self.t("case_title"))
        self.history_tree.heading("date", text=self.t("date"))
        self.history_tree.column("title", width=650)
        self.history_tree.column("date", width=220, stretch=False)
        self.history_tree.pack(fill="both", expand=True, pady=(0, 8))
        buttons = ttk.Frame(self.history_tab)
        buttons.pack(fill="x")
        ttk.Button(buttons, text=self.t("load"), command=self.load_case).pack(side="left")
        ttk.Button(buttons, text=self.t("delete"), command=self.delete_case).pack(side="left", padx=6)

    def _readonly_text(self, parent, height=12):
        widget = tk.Text(
            parent, height=height, wrap="word", font=("TkDefaultFont", 10),
            bg=self.colors["surface"], fg=self.colors["fg"],
            insertbackground=self.colors["fg"], relief="flat",
            padx=12, pady=10, state="disabled",
        )
        widget.tag_configure("rtl", justify="right")
        return widget

    def _set_text(self, widget, value: str):
        widget.configure(state="normal")
        widget.delete("1.0", "end")
        widget.insert("1.0", value)
        if self.language == "fa":
            widget.tag_add("rtl", "1.0", "end")
        widget.configure(state="disabled")

    def on_input_change(self, _event=None):
        self.current_input = self.input_text.get("1.0", "end-1c")
        self.update_counter()

    def update_counter(self):
        if hasattr(self, "counter_label"):
            value = len(self.input_text.get("1.0", "end-1c")) if hasattr(self, "input_text") else 0
            self.counter_label.configure(text=f"{value:,} / 30,000 {self.t('counter')}")

    def insert_sample(self):
        sample = (
            "گزارش‌ها می‌گویند این فناوری همیشه بهترین نتیجه را می‌دهد. "
            "برخی پژوهش‌ها احتمال می‌دهند که هزینه‌ها کاهش یافته باشد. "
            "این فناوری در سال ۲۰۲۴ به ۳۵ درصد رشد رسید. "
            "اما یک بررسی دیگر می‌گوید این فناوری همیشه بهترین نتیجه را نمی‌دهد."
            if self.language == "fa" else
            "Reports say this technology always produces the best result. "
            "Some studies suggest that costs may have decreased. "
            "The technology reached 35 percent growth in 2024. "
            "However, another review says this technology does not always produce the best result."
        )
        self.input_text.delete("1.0", "end")
        self.input_text.insert("1.0", sample)
        self.on_input_change()

    def paste_text(self):
        try:
            value = self.root.clipboard_get()
            if len(value) > MAX_INPUT_CHARS:
                messagebox.showwarning(self.t("title"), self.t("too_long"))
                return
            self.input_text.insert("insert", value)
            self.on_input_change()
        except tk.TclError:
            messagebox.showwarning(self.t("title"), self.t("clipboard_error"))

    def clear_text(self):
        self.input_text.delete("1.0", "end")
        self.on_input_change()

    def run_analysis(self):
        self.on_input_change()
        source_text = self.current_input.strip()
        if not source_text:
            messagebox.showinfo(self.t("title"), self.t("need_text"))
            return
        if len(source_text) > MAX_INPUT_CHARS:
            messagebox.showwarning(self.t("title"), self.t("too_long"))
            return
        if self.analyzing:
            return
        self.analyzing = True
        self.analyze_button.configure(state="disabled", text=self.t("analyzing"))
        self.status_label.configure(text=self.t("analyzing"))

        def worker():
            try:
                result = analyze(source_text)
                error = None
            except Exception as exc:
                result, error = None, str(exc)
            self.root.after(0, lambda: self._analysis_finished(result, error))

        threading.Thread(target=worker, daemon=True).start()

    def _analysis_finished(self, result, error):
        self.analyzing = False
        self.analyze_button.configure(state="normal", text=self.t("analyze"))
        if error:
            self.status_label.configure(text=error)
            messagebox.showerror(self.t("title"), error)
            return
        self.report = result
        self.sources = []
        self.render_report()
        self.status_label.configure(text=self.t("ready"))
        self.notebook.select(self.overview_tab)

    def render_report(self):
        if not self.report:
            return
        report = self.report
        mapping = {
            "words": report.get("word_count", 0),
            "sentences": report.get("sentence_count", 0),
            "paragraphs": report.get("paragraph_count", 0),
            "average": report.get("average_words_per_sentence", 0),
        }
        for key, value in mapping.items():
            self.metric_values[key].configure(text=str(value))
        summary = [
            self.t("claims") + ": " + str(len(report.get("potential_claims", []))),
            "Uncertainty markers: " + str(len(report.get("uncertainty_markers", []))),
            "Contradiction candidates: " + str(len(report.get("contradiction_candidates", []))),
            "Near-duplicate pairs: " + str(len(report.get("similar_sentence_candidates", []))),
            "Numeric statements: " + str(len(report.get("numeric_statements", []))),
            "",
            self.t("warning") + ": " + self.t("privacy_text"),
            "",
            self.t("limitations") + ":",
        ]
        summary.extend("• " + item for item in report.get("limitations", []))
        self._set_text(self.overview_text, "\n".join(summary))

        self.claim_list.delete(0, "end")
        claims = report.get("potential_claims", [])
        for claim in claims:
            self.claim_list.insert("end", claim)
        if not claims:
            self.claim_list.insert("end", self.t("no_claims"))
        self.query_box.configure(values=claims)
        self.query_var.set(claims[0] if claims else "")
        self._render_signals()
        self.render_graph()
        self.render_sources()

    def _render_signals(self):
        sections = [
            ("Uncertainty markers", self.report.get("uncertainty_markers", [])),
            ("Repeated concepts", self.report.get("repeated_concepts", [])),
            ("Absolute-language signals", self.report.get("absolute_language_signals", [])),
            ("Causal-language signals", self.report.get("causal_signals", [])),
            ("Source-attribution signals", self.report.get("attribution_signals", [])),
            ("Numeric statements", self.report.get("numeric_statements", [])),
        ]
        lines = []
        for title, items in sections:
            lines.extend([title, "—" * min(50, len(title) + 10)])
            if not items:
                lines.append("No signals detected.")
            for item in items:
                if isinstance(item, str):
                    lines.append("• " + item)
                elif isinstance(item, dict):
                    if "term" in item:
                        lines.append("• " + str(item["term"]) + "  × " + str(item.get("count", "")))
                    else:
                        sentence = item.get("sentence", "")
                        matched = item.get("matched_terms", item.get("numbers", []))
                        lines.append("• " + str(sentence))
                        if matched:
                            lines.append("  Matched: " + ", ".join(str(x) for x in matched))
            lines.append("")
        self._set_text(self.signals_text, "\n".join(lines))

    def render_graph(self):
        self.graph = build_relationship_graph(self.report, self.sources)
        self.relationship_tree.delete(*self.relationship_tree.get_children())
        labels = {
            "possible_contradiction": "Possible contradiction",
            "near_duplicate": "Near duplicate",
            "user_assessed_supports": "User: supports",
            "user_assessed_opposes": "User: opposes",
            "user_assessed_context": "User: context",
            "unassessed": "Unassessed source",
        }
        nodes = {item["id"]: item for item in self.graph["nodes"]}
        for edge in self.graph["edges"]:
            left = nodes.get(edge["from"], {}).get("label", "")
            right = nodes.get(edge["to"], {}).get("label", "")
            evidence = edge.get("shared_terms", [])
            detail = " ↔ ".join([str(left)[:90], str(right)[:90]])
            if evidence:
                detail += "  |  " + ", ".join(evidence[:8])
            score = edge.get("score")
            self.relationship_tree.insert("", "end", values=(
                labels.get(edge["type"], edge["type"]), detail,
                str(score) if score is not None else "—",
            ))
        if not self.graph["edges"]:
            self.relationship_tree.insert("", "end", values=(
                "No relationships detected", "No candidate edges to display.", "—"
            ))

    def on_claim_selected(self, _event=None):
        if not hasattr(self, "claim_list"):
            return
        selection = self.claim_list.curselection()
        if selection and self.report:
            claims = self.report.get("potential_claims", [])
            if selection[0] < len(claims):
                self.query_var.set(claims[selection[0]])

    def search_sources(self):
        query = self.query_var.get().strip()
        if not query:
            messagebox.showinfo(self.t("title"), self.t("need_text"))
            return
        if self.searching:
            return
        language = self.search_lang.get()
        self.searching = True
        self.status_label.configure(text=self.t("searching"))

        def worker():
            try:
                result = search_wikipedia(query, language=language)
                error = None
            except Exception as exc:
                result, error = [], str(exc)
            self.root.after(0, lambda: self._search_finished(query, result, error))

        threading.Thread(target=worker, daemon=True).start()

    def _search_finished(self, query, result, error):
        self.searching = False
        if error:
            self.status_label.configure(text=self.t("ready"))
            messagebox.showerror(self.t("search_error"), error)
            return
        if not result:
            self.status_label.configure(text=self.t("no_results"))
            return
        self.sources = [item for item in self.sources if item.get("query") != query]
        self.sources.extend(result)
        self.render_sources()
        self.render_graph()
        self.status_label.configure(text=str(len(result)) + " " + self.t("sources"))

    def render_sources(self):
        if not hasattr(self, "source_tree"):
            return
        self.source_tree.delete(*self.source_tree.get_children())
        for index, source in enumerate(self.sources):
            self.source_tree.insert("", "end", iid=str(index), values=(
                source.get("title", ""),
                self._assessment_label(source.get("assessment", "unassessed")),
            ))
        if not self.sources:
            self._set_text(self.source_detail, self.t("source_detail"))

    def _assessment_label(self, assessment):
        return {
            "supports": self.t("supports"),
            "opposes": self.t("opposes"),
            "context": self.t("context"),
            "unassessed": self.t("unassessed"),
        }.get(assessment, self.t("unassessed"))

    def _selected_source_index(self):
        selection = self.source_tree.selection()
        if not selection:
            return None
        try:
            index = int(selection[0])
            return index if 0 <= index < len(self.sources) else None
        except ValueError:
            return None

    def on_source_selected(self, _event=None):
        index = self._selected_source_index()
        if index is None:
            return
        source = self.sources[index]
        detail = (
            source.get("title", "") + "\n\n" +
            source.get("snippet", "") + "\n\n" +
            source.get("url", "") + "\n\n" +
            self.t("source_status") + ": " + self._assessment_label(source.get("assessment"))
        )
        self._set_text(self.source_detail, detail)

    def open_source(self):
        index = self._selected_source_index()
        if index is None:
            messagebox.showinfo(self.t("title"), self.t("select_source"))
            return
        webbrowser.open(self.sources[index].get("url", ""))

    def assess_source(self, assessment):
        index = self._selected_source_index()
        if index is None:
            messagebox.showinfo(self.t("title"), self.t("select_source"))
            return
        self.sources[index]["assessment"] = assessment
        self.source_tree.item(str(index), values=(
            self.sources[index].get("title", ""), self._assessment_label(assessment)
        ))
        self.on_source_selected()
        self.render_graph()

    def save_case(self):
        self.on_input_change()
        text = self.current_input.strip()
        if not text:
            messagebox.showinfo(self.t("title"), self.t("need_text"))
            return
        title = next((line.strip() for line in text.splitlines() if line.strip()), "")[:72]
        if not title:
            title = self.t("case_title")
        stamp = __import__("datetime").datetime.now().astimezone().isoformat(timespec="seconds")
        try:
            with self._connect() as db:
                db.execute(
                    "INSERT INTO investigations(title,text,created_at) VALUES(?,?,?)",
                    (title, text, stamp),
                )
                db.execute("""
                    DELETE FROM investigations
                    WHERE id NOT IN (
                        SELECT id FROM investigations ORDER BY id DESC LIMIT 100
                    )
                """)
            self.refresh_history()
            self.status_label.configure(text=self.t("save_ok"))
        except sqlite3.Error as exc:
            messagebox.showerror(self.t("save_error"), str(exc))

    def refresh_history(self):
        if not hasattr(self, "history_tree"):
            return
        self.history_tree.delete(*self.history_tree.get_children())
        with self._connect() as db:
            records = db.execute(
                "SELECT id,title,created_at FROM investigations ORDER BY id DESC LIMIT 100"
            ).fetchall()
        for row in records:
            self.history_tree.insert("", "end", iid=str(row["id"]), values=(row["title"], row["created_at"]))

    def load_case(self):
        selection = self.history_tree.selection()
        if not selection:
            messagebox.showinfo(self.t("title"), self.t("no_selection"))
            return
        with self._connect() as db:
            row = db.execute("SELECT text FROM investigations WHERE id=?", (int(selection[0]),)).fetchone()
        if row:
            self.input_text.delete("1.0", "end")
            self.input_text.insert("1.0", row["text"])
            self.on_input_change()
            self.run_analysis()

    def delete_case(self):
        selection = self.history_tree.selection()
        if not selection:
            messagebox.showinfo(self.t("title"), self.t("no_selection"))
            return
        with self._connect() as db:
            db.execute("DELETE FROM investigations WHERE id=?", (int(selection[0]),))
        self.refresh_history()
        self.status_label.configure(text=self.t("deleted"))

    def _require_report(self):
        if not self.report:
            messagebox.showinfo(self.t("title"), self.t("nothing_to_export"))
            return False
        return True

    def export_json(self):
        if not self._require_report():
            return
        path = filedialog.asksaveasfilename(
            title=self.t("json"), defaultextension=".json",
            filetypes=[("JSON", "*.json")], initialfile="st-hidden-truth-report.json",
        )
        if not path:
            return
        payload = make_export_payload(self.report, self.sources)
        Path(path).write_text(json.dumps(payload, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        self.status_label.configure(text=self.t("export_done"))

    def export_text(self):
        if not self._require_report():
            return
        path = filedialog.asksaveasfilename(
            title=self.t("text"), defaultextension=".txt",
            filetypes=[("Text", "*.txt")], initialfile="st-hidden-truth-report.txt",
        )
        if not path:
            return
        Path(path).write_text(format_plain_report(self.report, self.sources), encoding="utf-8")
        self.status_label.configure(text=self.t("export_done"))

    def copy_report(self):
        if not self._require_report():
            return
        self.root.clipboard_clear()
        self.root.clipboard_append(format_plain_report(self.report, self.sources))
        self.status_label.configure(text=self.t("copy_done"))

    def toggle_theme(self):
        self.on_input_change()
        self.dark = not self.dark
        self.build_ui()
        self.refresh_history()

    def toggle_language(self):
        self.on_input_change()
        self.language = "en" if self.language == "fa" else "fa"
        self.build_ui()
        self.refresh_history()


def main():
    root = tk.Tk()
    app = HiddenTruthDesktop(root)
    root.mainloop()


if __name__ == "__main__":
    main()
