package com.hamedsate.sthiddentruth

/**
 * Produces a plain-text summary for copying or sharing.
 * The original input is intentionally not appended to the report.
 */
object ReportFormatter {
    fun toPlainText(report: AnalysisReport, persian: Boolean = false): String {
        val out = StringBuilder()
        if (persian) {
            out.appendLine("گزارش موتور ST Hidden Truth Engine")
            out.appendLine("واژه‌ها: " + report.wordCount)
            out.appendLine("جمله‌ها: " + report.sentenceCount)
            out.appendLine("ادعاهای احتمالی: " + report.potentialClaims.size)
            appendList(out, "ادعاهای احتمالی", report.potentialClaims)
            appendList(out, "نشانه‌های عدم‌قطعیت", report.uncertaintyMarkers)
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
                out.appendLine("   هم‌پوشانی: " + (candidate.similarity * 100).toInt() + "٪")
            }
            out.appendLine()
            out.appendLine("محدودیت: این گزارش صحت ادعاها را تأیید نمی‌کند. نتایج، نشانه‌های متنی مقدماتی هستند و به بررسی انسانی نیاز دارند.")
        } else {
            out.appendLine("ST Hidden Truth Engine — Analysis Report")
            out.appendLine("Words: " + report.wordCount)
            out.appendLine("Sentences: " + report.sentenceCount)
            out.appendLine("Potential claims: " + report.potentialClaims.size)
            appendList(out, "Potential claims", report.potentialClaims)
            appendList(out, "Uncertainty signals", report.uncertaintyMarkers)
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
                out.appendLine("   Overlap: " + (candidate.similarity * 100).toInt() + "%")
            }
            out.appendLine()
            out.appendLine("Limitation: This report does not verify claims. Results are preliminary text signals and require human review.")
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
}
