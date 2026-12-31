"""Qt desktop interface with native Persian shaping and RTL layout."""
from __future__ import annotations

import json
import sqlite3
import sys
from datetime import datetime, timezone
from pathlib import Path

from PySide6.QtCore import Qt
from PySide6.QtGui import QAction, QFont
from PySide6.QtWidgets import (
    QApplication, QFileDialog, QHBoxLayout, QLabel, QMainWindow, QMessageBox,
    QPushButton, QComboBox, QSplitter, QTabWidget, QTextBrowser, QTextEdit,
    QVBoxLayout, QWidget, QStatusBar,
)

from engine.analyzer import analyze
from linux.core import (
    APP_VERSION, MAX_INPUT_CHARS, format_plain_report,
    make_export_payload, search_wikipedia,
)

APP_NAME = "ST Hidden Truth Engine"
DATA_DIR = Path.home() / ".local" / "share" / "st-hidden-truth-engine"
DB_PATH = DATA_DIR / "history.sqlite3"


def init_db():
    DATA_DIR.mkdir(parents=True, exist_ok=True)
    with sqlite3.connect(DB_PATH) as db:
        db.execute("""CREATE TABLE IF NOT EXISTS cases (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            created_at TEXT NOT NULL, preview TEXT NOT NULL,
            input_text TEXT NOT NULL, report_json TEXT NOT NULL
        )""")


class MainWindow(QMainWindow):
    def __init__(self):
        super().__init__()
        self.setWindowTitle(f"{APP_NAME} {APP_VERSION}")
        self.resize(1120, 760)
        self.report = None
        self.sources = []
        self.current_text = ""
        self.language = "fa"
        self._build_ui()
        self.apply_language()

    def _build_ui(self):
        central = QWidget()
        root = QVBoxLayout(central)
        top = QHBoxLayout()
        self.heading = QLabel(APP_NAME)
        self.heading.setObjectName("heading")
        top.addWidget(self.heading)
        top.addStretch(1)
        self.language_box = QComboBox()
        self.language_box.addItem("فارسی", "fa")
        self.language_box.addItem("English", "en")
        self.language_box.currentIndexChanged.connect(self.change_language)
        top.addWidget(self.language_box)
        root.addLayout(top)

        split = QSplitter(Qt.Orientation.Vertical)
        input_panel = QWidget()
        input_layout = QVBoxLayout(input_panel)
        self.input_label = QLabel("متن مورد بررسی")
        input_layout.addWidget(self.input_label)
        self.input = QTextEdit()
        self.input.setPlaceholderText("متن فارسی یا انگلیسی را اینجا وارد کنید…")
        self.input.setMinimumHeight(170)
        input_layout.addWidget(self.input)
        actions = QHBoxLayout()
        self.analyze_btn = QPushButton("تحلیل متن")
        self.analyze_btn.clicked.connect(self.run_analysis)
        self.clear_btn = QPushButton("پاک‌کردن")
        self.clear_btn.clicked.connect(self.input.clear)
        self.export_btn = QPushButton("خروجی گرفتن")
        self.export_btn.clicked.connect(self.export_report)
        self.history_btn = QPushButton("تاریخچه")
        self.history_btn.clicked.connect(self.show_history)
        self.wiki_btn = QPushButton("جستجوی ویکی‌پدیا")
        self.wiki_btn.clicked.connect(self.search_sources)
        for button in (self.analyze_btn, self.clear_btn, self.export_btn, self.history_btn, self.wiki_btn):
            actions.addWidget(button)
        actions.addStretch(1)
        input_layout.addLayout(actions)
        split.addWidget(input_panel)

        self.tabs = QTabWidget()
        self.overview = QTextBrowser()
        self.signals = QTextBrowser()
        self.relationships = QTextBrowser()
        self.sources_view = QTextBrowser()
        self.tabs.addTab(self.overview, "نمای کلی")
        self.tabs.addTab(self.signals, "نشانه‌ها")
        self.tabs.addTab(self.relationships, "روابط")
        self.tabs.addTab(self.sources_view, "منابع")
        split.addWidget(self.tabs)
        split.setSizes([280, 450])
        root.addWidget(split)
        self.setCentralWidget(central)
        self.setStatusBar(QStatusBar())
        self.statusBar().showMessage("تحلیل به‌صورت محلی انجام می‌شود؛ جستجوی وب فقط با درخواست شما فعال می‌شود.")

        menu = self.menuBar().addMenu("فایل")
        open_action = QAction("باز کردن فایل متنی…", self)
        open_action.triggered.connect(self.open_text)
        menu.addAction(open_action)
        save_action = QAction("ذخیره گزارش…", self)
        save_action.triggered.connect(self.export_report)
        menu.addAction(save_action)

        self.setStyleSheet("""
            QMainWindow, QWidget { background: #f5f7fb; color: #172033; font-size: 13px; }
            QLabel#heading { font-size: 20px; font-weight: 700; color: #176b55; padding: 8px; }
            QTextEdit, QTextBrowser { background: white; border: 1px solid #dce3ec;
                border-radius: 10px; padding: 10px; selection-background-color: #b7e5d5; }
            QPushButton { background: #176b55; color: white; border: 0; border-radius: 8px;
                padding: 9px 16px; font-weight: 600; }
            QPushButton:hover { background: #125641; }
            QComboBox, QTabWidget::pane { background: white; border: 1px solid #dce3ec;
                border-radius: 8px; padding: 5px; }
            QTabBar::tab { padding: 9px 16px; }
        """)

    def change_language(self):
        self.language = self.language_box.currentData() or "fa"
        self.apply_language()

    def apply_language(self):
        direction = Qt.LayoutDirection.RightToLeft if self.language == "fa" else Qt.LayoutDirection.LeftToRight
        self.setLayoutDirection(direction)
        for widget in (self.input, self.overview, self.signals, self.relationships, self.sources_view):
            widget.setLayoutDirection(direction)
            widget.document().setDefaultTextOption(
                widget.document().defaultTextOption()
            )
        font = QFont("Noto Sans Arabic" if self.language == "fa" else "Noto Sans", 10)
        QApplication.instance().setFont(font)
        if self.language == "fa":
            self.input_label.setText("متن مورد بررسی")
            self.input.setPlaceholderText("متن فارسی یا انگلیسی را اینجا وارد کنید…")
            self.analyze_btn.setText("تحلیل متن")
            self.clear_btn.setText("پاک‌کردن")
            self.export_btn.setText("خروجی گرفتن")
            self.history_btn.setText("تاریخچه")
            self.wiki_btn.setText("جستجوی ویکی‌پدیا")
            self.tabs.setTabText(0, "نمای کلی")
            self.tabs.setTabText(1, "نشانه‌ها")
            self.tabs.setTabText(2, "روابط")
            self.tabs.setTabText(3, "منابع")
        else:
            self.input_label.setText("Text to investigate")
            self.input.setPlaceholderText("Enter Persian or English text here…")
            self.analyze_btn.setText("Analyze")
            self.clear_btn.setText("Clear")
            self.export_btn.setText("Export")
            self.history_btn.setText("History")
            self.wiki_btn.setText("Search Wikipedia")
            self.tabs.setTabText(0, "Overview")
            self.tabs.setTabText(1, "Signals")
            self.tabs.setTabText(2, "Relationships")
            self.tabs.setTabText(3, "Sources")

    def run_analysis(self):
        text = self.input.toPlainText().strip()
        if not text:
            QMessageBox.information(self, "ST", "ابتدا متن را وارد کنید.")
            return
        if len(text) > MAX_INPUT_CHARS:
            QMessageBox.warning(self, "ST", f"حداکثر طول ورودی {MAX_INPUT_CHARS:,} نویسه است.")
            return
        try:
            self.report = analyze(text)
            self.sources = []
            self.current_text = text
            self.render_report()
            self.save_case(text, self.report)
            self.statusBar().showMessage("تحلیل محلی انجام شد. هیچ ادعایی به‌عنوان حقیقت یا دروغ تأیید نشده است.")
        except Exception as exc:
            QMessageBox.critical(self, "Analysis error", str(exc))

    def render_report(self):
        r = self.report
        overview = [
            f"<h2>{'خلاصه تحلیل' if self.language == 'fa' else 'Analysis overview'}</h2>",
            f"<p>Words: {r.get('word_count', 0)} | Sentences: {r.get('sentence_count', 0)} | "
            f"Paragraphs: {r.get('paragraph_count', 0)} | Average words/sentence: {r.get('average_words_per_sentence', 0)}</p>",
            f"<h3>{'ادعاهای بالقوه' if self.language == 'fa' else 'Potential claims'}</h3>",
            self._list_html(r.get("potential_claims", [])),
            "<hr><b>Important:</b> Heuristic signals only. This tool does not determine truth or falsehood."
        ]
        self.overview.setHtml("".join(overview))
        sections = [
            ("uncertainty_markers", "Uncertainty markers"),
            ("absolute_language_signals", "Absolute-language signals"),
            ("causal_signals", "Causal-language signals"),
            ("attribution_signals", "Source-attribution signals"),
            ("numeric_statements", "Numeric statements"),
            ("repeated_concepts", "Repeated concepts"),
            ("contradiction_candidates", "Possible contradictions"),
            ("similar_sentence_candidates", "Near-duplicate sentences"),
        ]
        html = []
        for key, title in sections:
            html.append(f"<h3>{title}</h3>{self._list_html(r.get(key, []))}")
        self.signals.setHtml("".join(html))
        rel = ["<h3>Relationship review cues</h3>",
               self._list_html([f"{e.get('type')}: {e.get('from')} → {e.get('to')}" for e in
                                make_export_payload(r, self.sources)["graph"]["edges"]]),
               "<p>The graph contains candidate relationships, not proof.</p>"]
        self.relationships.setHtml("".join(rel))
        self.sources_view.setHtml("<p>No external sources retrieved. Select a phrase in the input and use Search Wikipedia.</p>")

    def search_sources(self):
        phrase = self.input.textCursor().selectedText().replace("\u2029", " ").strip()
        if not phrase:
            QMessageBox.information(self, "Wikipedia", "ابتدا یک عبارت را در متن انتخاب کنید.")
            return
        try:
            self.statusBar().showMessage("Searching Wikipedia…")
            QApplication.setOverrideCursor(Qt.CursorShape.WaitCursor)
            found = search_wikipedia(phrase, "fa" if self.language == "fa" else "en")
            QApplication.restoreOverrideCursor()
            self.sources.extend(found)
            blocks = []
            for item in self.sources:
                title = item.get("title", "Untitled")
                url = item.get("url", "")
                snippet = item.get("snippet", "")
                safe_title = title.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                safe_snippet = snippet.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                blocks.append(f'<h3><a href="{url}">{safe_title}</a></h3><p>{safe_snippet}</p><small>Wikipedia · unassessed</small>')
            self.sources_view.setHtml("".join(blocks) if blocks else "<p>No results found.</p>")
            self.statusBar().showMessage(f"Retrieved {len(found)} Wikipedia results. They are references, not verification.")
        except Exception as exc:
            QApplication.restoreOverrideCursor()
            QMessageBox.warning(self, "Wikipedia search failed", str(exc))

    @staticmethod
    def _list_html(items):
        if not items:
            return "<p>None detected.</p>"
        rows = []
        for item in items:
            if isinstance(item, dict):
                if "statements" in item:
                    value = " / ".join(map(str, item["statements"]))
                elif "term" in item:
                    value = f"{item['term']} ({item.get('count', '')})"
                elif "sentence" in item:
                    value = str(item["sentence"])
                else:
                    value = json.dumps(item, ensure_ascii=False)
            else:
                value = str(item)
            rows.append("<li>" + value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;") + "</li>")
        return "<ul>" + "".join(rows) + "</ul>"

    def save_case(self, text, report):
        init_db()
        with sqlite3.connect(DB_PATH) as db:
            db.execute("INSERT INTO cases(created_at, preview, input_text, report_json) VALUES (?, ?, ?, ?)",
                       (datetime.now(timezone.utc).isoformat(), text[:180], text,
                        json.dumps(report, ensure_ascii=False)))

    def show_history(self):
        init_db()
        with sqlite3.connect(DB_PATH) as db:
            rows = db.execute("SELECT id, created_at, preview FROM cases ORDER BY id DESC LIMIT 100").fetchall()
        if not rows:
            QMessageBox.information(self, "History", "No saved investigations yet.")
            return
        lines = [f"{row[0]} | {row[1]} | {row[2]}" for row in rows]
        chosen, ok = QFileDialog.getSaveFileName(self, "Save history list", "history.txt", "Text (*.txt)")
        if ok and chosen:
            Path(chosen).write_text("\n".join(lines), encoding="utf-8")

    def export_report(self):
        if not self.report:
            QMessageBox.information(self, "ST", "ابتدا یک متن را تحلیل کنید.")
            return
        path, selected = QFileDialog.getSaveFileName(
            self, "Export report", "st-investigation-report.json",
            "JSON (*.json);;Text report (*.txt)"
        )
        if not path:
            return
        try:
            if path.lower().endswith(".txt"):
                content = format_plain_report(self.report, self.sources)
            else:
                content = json.dumps(make_export_payload(self.report, self.sources), ensure_ascii=False, indent=2)
            Path(path).write_text(content, encoding="utf-8")
            self.statusBar().showMessage(f"Saved: {path}")
        except OSError as exc:
            QMessageBox.critical(self, "Export error", str(exc))

    def open_text(self):
        path, _ = QFileDialog.getOpenFileName(self, "Open text file", "", "Text files (*.txt *.md);;All files (*)")
        if path:
            try:
                self.input.setPlainText(Path(path).read_text(encoding="utf-8"))
            except (OSError, UnicodeError) as exc:
                QMessageBox.critical(self, "Open error", str(exc))


def main():
    app = QApplication(sys.argv)
    app.setApplicationName(APP_NAME)
    init_db()
    window = MainWindow()
    window.show()
    sys.exit(app.exec())


if __name__ == "__main__":
    main()
