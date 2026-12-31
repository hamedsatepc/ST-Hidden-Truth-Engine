package com.hamedsate.sthiddentruth

import org.json.JSONArray
import org.json.JSONObject

/**
 * Stable, versioned JSON representation of an analysis report.
 * Export has no dedicated raw-input field. Extracted sentence excerpts can still reproduce input text.
 */
object ReportJsonFormatter {
    fun toJson(
        report: AnalysisReport,
        evidenceSources: List<EvidenceSource> = emptyList(),
        evidenceAssessments: Map<String, String> = emptyMap(),
        evidenceQuery: String = "",
        generatedAt: Long = System.currentTimeMillis()
    ): String {
        val root = JSONObject()
        root.put("schemaVersion", "1.0")
        root.put("product", "ST Hidden Truth Engine")
        root.put("generatedAt", generatedAt)
        root.put(
            "privacyNotice",
            "There is no dedicated full-input field. Extracted sentence-level signals and evidence queries may reproduce part or all of a short input; review this file before sharing."
        )

        val metrics = JSONObject()
            .put("wordCount", report.wordCount)
            .put("sentenceCount", report.sentenceCount)
            .put("paragraphCount", report.paragraphCount)
            .put("averageWordsPerSentence", report.averageWordsPerSentence)
        root.put("metrics", metrics)
        root.put("potentialClaims", strings(report.potentialClaims))
        root.put("uncertaintyMarkers", strings(report.uncertaintyMarkers))
        root.put("repeatedConcepts", JSONArray().apply {
            report.repeatedConcepts.forEach { (term, count) ->
                put(JSONObject().put("term", term).put("count", count))
            }
        })
        root.put("absoluteLanguageSignals", textSignals(report.absoluteLanguageSignals))
        root.put("causalSignals", textSignals(report.causalSignals))
        root.put("attributionSignals", textSignals(report.attributionSignals))
        root.put("numericStatements", JSONArray().apply {
            report.numericStatements.forEach { item ->
                put(JSONObject()
                    .put("sentenceIndex", item.sentenceIndex)
                    .put("sentence", item.sentence)
                    .put("numbers", strings(item.numbers)))
            }
        })
        root.put("contradictionCandidates", JSONArray().apply {
            report.contradictionCandidates.forEach { item ->
                put(JSONObject()
                    .put("first", item.first)
                    .put("second", item.second)
                    .put("overlap", item.overlap)
                    .put("sharedTerms", strings(item.sharedTerms))
                    .put("similarity", item.similarity))
            }
        })
        root.put("similarSentenceCandidates", JSONArray().apply {
            report.similarSentenceCandidates.forEach { item ->
                put(JSONObject()
                    .put("firstIndex", item.firstIndex)
                    .put("secondIndex", item.secondIndex)
                    .put("first", item.first)
                    .put("second", item.second)
                    .put("sharedTerms", strings(item.sharedTerms))
                    .put("similarity", item.similarity))
            }
        })

        root.put("evidence", JSONObject()
            .put("query", evidenceQuery)
            .put("assessmentNotice", "Assessments are user-assigned labels, not automated truth verdicts.")
            .put("sources", JSONArray().apply {
                evidenceSources.forEach { source ->
                    put(JSONObject()
                        .put("title", source.title)
                        .put("url", source.url)
                        .put("snippet", source.snippet)
                        .put("domain", source.domain)
                        .put("publishedAt", source.publishedAt)
                        .put("provider", source.provider)
                        .put("userAssessment", evidenceAssessments[source.url] ?: JSONObject.NULL))
                }
            })
        )
        val graph = InvestigationGraphBuilder.build(
            report = report,
            evidenceQuery = evidenceQuery,
            evidenceSources = evidenceSources,
            evidenceAssessments = evidenceAssessments
        )
        root.put("investigationGraph", JSONObject()
            .put("nodes", JSONArray().apply {
                graph.nodes.forEach { node ->
                    put(JSONObject()
                        .put("id", node.id)
                        .put("type", node.type)
                        .put("label", node.label)
                        .put("detail", node.detail))
                }
            })
            .put("edges", JSONArray().apply {
                graph.edges.forEach { edge ->
                    put(JSONObject()
                        .put("fromNodeId", edge.fromNodeId)
                        .put("toNodeId", edge.toNodeId)
                        .put("relation", edge.relation)
                        .put("score", edge.score ?: JSONObject.NULL)
                        .put("sharedTerms", strings(edge.sharedTerms))
                        .put("userAssigned", edge.userAssigned))
                }
            })
            .put("limitations", JSONArray()
                .put("Contradiction and similarity links are lexical review candidates, not verified relationships.")
                .put("Source support, opposition, and context labels are assigned by the user.")
            )
        )
        root.put(
            "limitations",
            JSONArray()
                .put("This report does not verify claims or establish factual truth.")
                .put("Signals are heuristic and require human review and independent sources.")
                .put("Retrieved search results are research leads, not proof.")
        )
        return root.toString(2)
    }

    private fun strings(items: List<String>) = JSONArray().apply {
        items.forEach { put(it) }
    }

    private fun textSignals(items: List<TextSignal>) = JSONArray().apply {
        items.forEach { item ->
            put(JSONObject()
                .put("sentenceIndex", item.sentenceIndex)
                .put("sentence", item.sentence)
                .put("matchedTerms", strings(item.matchedTerms)))
        }
    }
}
