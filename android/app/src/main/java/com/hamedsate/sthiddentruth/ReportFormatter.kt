package com.hamedsate.sthiddentruth

/**
 * Produces a plain-text summary for copying or sharing.
 * No separate full-input block is appended, but extracted sentence excerpts may reproduce input text.
 */
object ReportFormatter {
    fun toPlainText(
        report: AnalysisReport,
        persian: Boolean = false,
        evidenceSources: List<EvidenceSource> = emptyList(),
        evidenceAssessments: Map<String, String> = emptyMap(),
        evidenceQuery: String = ""
    ): String {
        val out = StringBuilder()
        if (persian) {
            out.appendLine("گزارش موتور ST Hidden Truth Engine")
            out.appendLine("واژه‌ها: " + report.wordCount)
            out.appendLine("جمله‌ها: " + report.sentenceCount)
            out.appendLine("پاراگراف‌ها: " + report.paragraphCount)
            out.appendLine("میانگین واژه در جمله: " + "%.1f".format(java.util.Locale.ROOT, report.averageWordsPerSentence))
            out.appendLine("ادعاهای احتمالی: " + report.potentialClaims.size)
            appendList(out, "ادعاهای احتمالی", report.potentialClaims)
            appendList(out, "نشانه‌های عدم‌قطعیت", report.uncertaintyMarkers)
            appendTextSignals(out, "زبان مطلق یا قطعی", report.absoluteLanguageSignals)
            appendTextSignals(out, "عبارت‌های علت‌ومعلولی", report.causalSignals)
            appendTextSignals(out, "ارجاع به منبع یا گزارش", report.attributionSignals)
            out.appendLine()
            out.appendLine("جمله‌های دارای عدد یا مقدار:")
            if (report.numericStatements.isEmpty()) out.appendLine("موردی پیدا نشد.")
            report.numericStatements.forEach { item ->
                out.appendLine("- جمله ${item.sentenceIndex}: ${item.sentence}")
                out.appendLine("  اعداد: " + item.numbers.joinToString("، "))
            }
            out.appendLine()
            out.appendLine("مفاهیم پرتکرار:")
            if (report.repeatedConcepts.isEmpty()) out.appendLine("موردی پیدا نشد.")
            report.repeatedConcepts.forEach { (term, count) ->
                out.appendLine("- " + term + " × " + count)
            }
            out.appendLine()
            out.appendLine("جفت‌های نیازمند بررسی:")
            if (report.contradictionCandidates.isEmpty()) out.appendLine("موردی پیدا نشد.")
            report.contradictionCandidates.forEachIndexed { index, candidate ->
                out.appendLine((index + 1).toString() + ". " + candidate.first)
                out.appendLine("   ↔ " + candidate.second)
                out.appendLine("   واژه‌های مشترک: " + candidate.sharedTerms.joinToString("، "))
                out.appendLine("   هم‌پوشانی واژگانی: " + (candidate.similarity * 100).toInt() + "٪")
            }
            out.appendLine()
            out.appendLine("جمله‌های مشابه یا تکراری:")
            if (report.similarSentenceCandidates.isEmpty()) out.appendLine("موردی پیدا نشد.")
            report.similarSentenceCandidates.forEachIndexed { index, item ->
                out.appendLine((index + 1).toString() + ". [${item.firstIndex}] ${item.first}")
                out.appendLine("   [${item.secondIndex}] ${item.second}")
                out.appendLine("   شباهت واژگانی: " + (item.similarity * 100).toInt() + "٪")
            }
            out.appendLine()
            out.appendLine("حریم خصوصی: این گزارش متن کامل را در یک بخش جداگانه اضافه نمی‌کند؛ اما جمله‌های استخراج‌شده ممکن است بخشی یا تمام یک ورودی کوتاه را بازتاب دهند. پیش از اشتراک‌گذاری، گزارش را بررسی کنید.")
            out.appendLine()
            out.appendLine("محدودیت: این گزارش صحت ادعاها را تأیید نمی‌کند. نشانه‌ها بر اساس الگوهای زبانی و مقایسه واژه‌ها استخراج شده‌اند؛ نتایج ممکن است خطا داشته باشند و نیازمند بررسی انسانی و منابع مستقل هستند.")
        } else {
            out.appendLine("ST Hidden Truth Engine — Analysis Report")
            out.appendLine("Words: " + report.wordCount)
            out.appendLine("Sentences: " + report.sentenceCount)
            out.appendLine("Paragraphs: " + report.paragraphCount)
            out.appendLine("Average words per sentence: " + "%.1f".format(java.util.Locale.ROOT, report.averageWordsPerSentence))
            out.appendLine("Potential claims: " + report.potentialClaims.size)
            appendList(out, "Potential claims", report.potentialClaims)
            appendList(out, "Uncertainty signals", report.uncertaintyMarkers)
            appendTextSignals(out, "Absolute-language signals", report.absoluteLanguageSignals)
            appendTextSignals(out, "Causal-language signals", report.causalSignals)
            appendTextSignals(out, "Source-attribution signals", report.attributionSignals)
            out.appendLine()
            out.appendLine("Statements containing numbers:")
            if (report.numericStatements.isEmpty()) out.appendLine("None found.")
            report.numericStatements.forEach { item ->
                out.appendLine("- Sentence ${item.sentenceIndex}: ${item.sentence}")
                out.appendLine("  Numbers: " + item.numbers.joinToString(", "))
            }
            out.appendLine()
            out.appendLine("Repeated concepts:")
            if (report.repeatedConcepts.isEmpty()) out.appendLine("None found.")
            report.repeatedConcepts.forEach { (term, count) ->
                out.appendLine("- " + term + " × " + count)
            }
            out.appendLine()
            out.appendLine("Statement pairs to review:")
            if (report.contradictionCandidates.isEmpty()) out.appendLine("None found.")
            report.contradictionCandidates.forEachIndexed { index, candidate ->
                out.appendLine((index + 1).toString() + ". " + candidate.first)
                out.appendLine("   ↔ " + candidate.second)
                out.appendLine("   Shared terms: " + candidate.sharedTerms.joinToString(", "))
                out.appendLine("   Lexical overlap: " + (candidate.similarity * 100).toInt() + "%")
            }
            out.appendLine()
            out.appendLine("Similar or repeated sentences:")
            if (report.similarSentenceCandidates.isEmpty()) out.appendLine("None found.")
            report.similarSentenceCandidates.forEachIndexed { index, item ->
                out.appendLine((index + 1).toString() + ". [${item.firstIndex}] ${item.first}")
                out.appendLine("   [${item.secondIndex}] ${item.second}")
                out.appendLine("   Lexical similarity: " + (item.similarity * 100).toInt() + "%")
            }
            out.appendLine()
            out.appendLine("Privacy: This report does not append a separate full-input block, but extracted sentence excerpts may reproduce part or all of a short input. Review it before sharing.")
            out.appendLine()
            out.appendLine("Limitation: This report does not verify claims. Signals are extracted from language patterns and word comparisons; results can be wrong and require human review and independent sources.")
        }
        if (evidenceSources.isNotEmpty()) {
            out.appendLine()
            out.appendLine()
            out.appendLine(if (persian) "منابع بررسی‌شده" else "Retrieved sources")
            if (evidenceQuery.isNotBlank()) {
                out.appendLine((if (persian) "ادعای مورد جست‌وجو: " else "Claim searched: ") + evidenceQuery)
            }
            val supportingCount = evidenceAssessments.values.count { it == "supports" }
            val opposingCount = evidenceAssessments.values.count { it == "opposes" }
            val contextCount = evidenceAssessments.values.count { it == "context" }
            if (persian) {
                out.appendLine("ارزیابی دستی کاربر: $supportingCount مؤید، $opposingCount مخالف، $contextCount زمینه‌ای")
            } else {
                out.appendLine("User-assigned review: $supportingCount supporting, $opposingCount opposing, $contextCount context")
            }
            evidenceSources.forEachIndexed { index, source ->
                out.appendLine((index + 1).toString() + ". " + source.title)
                out.appendLine(
                    "   " + source.provider + " • " + source.domain +
                        if (source.publishedAt.isNotBlank()) {
                            (if (persian) " • تاریخ صفحه: " else " • Page date: ") + source.publishedAt
                        } else {
                            ""
                        }
                )
                if (source.snippet.isNotBlank()) {
                    out.appendLine("   " + source.snippet)
                }
                out.appendLine("   " + source.url)
                val assessment = evidenceAssessments[source.url]
                if (assessment != null) {
                    out.appendLine(
                        "   " + when (assessment) {
                            "supports" -> if (persian) "ارزیابی دستی کاربر: مؤید ادعا" else "User assessment: Supports the claim"
                            "opposes" -> if (persian) "ارزیابی دستی کاربر: مخالف ادعا" else "User assessment: Opposes the claim"
                            else -> if (persian) "ارزیابی دستی کاربر: اطلاعات زمینه‌ای" else "User assessment: Context only"
                        }
                    )
                }
            }
            out.appendLine()
            out.appendLine(
                if (persian) {
                    "یادآوری: یافتن یک صفحه در نتایج جست‌وجو، تأییدکننده ادعا نیست. محتوای کامل منبع، تاریخ، نویسنده و شواهد مستقل را بررسی کنید."
                } else {
                    "Reminder: A search result is not proof of a claim. Review the full source, date, author, and independent corroborating evidence."
                }
            )
        }
        return out.toString().trim()
    }

    private fun appendList(out: StringBuilder, title: String, items: List<String>) {
        out.appendLine()
        out.appendLine(title + ":")
        if (items.isEmpty()) {
            out.appendLine("- None found.")
        } else {
            items.forEachIndexed { index, item ->
                out.appendLine((index + 1).toString() + ". " + item)
            }
        }
    }

    private fun appendTextSignals(out: StringBuilder, title: String, items: List<TextSignal>) {
        out.appendLine()
        out.appendLine(title + ":")
        if (items.isEmpty()) {
            out.appendLine("None found.")
        } else {
            items.forEach { item ->
                out.appendLine("- [${item.sentenceIndex}] ${item.sentence}")
                out.appendLine("  Matched terms: " + item.matchedTerms.joinToString(", "))
            }
        }
    }
}
