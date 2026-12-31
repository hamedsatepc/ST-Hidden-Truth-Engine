package com.hamedsate.sthiddentruth

/**
 * A review-oriented graph connecting extracted statements and retrieved sources.
 * Relationships are descriptive signals, never automated truth verdicts.
 */
data class InvestigationGraphNode(
    val id: String,
    val type: String,
    val label: String,
    val detail: String = ""
)

data class InvestigationGraphEdge(
    val fromNodeId: String,
    val toNodeId: String,
    val relation: String,
    val score: Double? = null,
    val sharedTerms: List<String> = emptyList(),
    val userAssigned: Boolean = false
)

data class InvestigationGraph(
    val nodes: List<InvestigationGraphNode>,
    val edges: List<InvestigationGraphEdge>
)

object InvestigationGraphBuilder {
    fun build(
        report: AnalysisReport,
        evidenceQuery: String = "",
        evidenceSources: List<EvidenceSource> = emptyList(),
        evidenceAssessments: Map<String, String> = emptyMap()
    ): InvestigationGraph {
        val nodes = linkedMapOf<String, InvestigationGraphNode>()
        val edges = mutableListOf<InvestigationGraphEdge>()
        val statementIds = linkedMapOf<String, String>()

        fun statementNode(statement: String): String {
            val normalized = statement.trim()
            return statementIds.getOrPut(normalized) {
                val id = "statement_${statementIds.size + 1}"
                nodes[id] = InvestigationGraphNode(
                    id = id,
                    type = "statement",
                    label = normalized
                )
                id
            }
        }

        report.potentialClaims.distinct().forEach { statementNode(it) }

        report.contradictionCandidates.forEach { candidate ->
            val first = statementNode(candidate.first)
            val second = statementNode(candidate.second)
            edges += InvestigationGraphEdge(
                fromNodeId = first,
                toNodeId = second,
                relation = "possible_contradiction",
                score = candidate.similarity,
                sharedTerms = candidate.sharedTerms
            )
        }

        report.similarSentenceCandidates.forEach { candidate ->
            val first = statementNode(candidate.first)
            val second = statementNode(candidate.second)
            edges += InvestigationGraphEdge(
                fromNodeId = first,
                toNodeId = second,
                relation = "near_duplicate",
                score = candidate.similarity,
                sharedTerms = candidate.sharedTerms
            )
        }

        val query = evidenceQuery.trim()
        if (query.isNotEmpty() && evidenceSources.isNotEmpty()) {
            val queryId = statementNode(query)
            evidenceSources.forEachIndexed { index, source ->
                val sourceId = "source_${index + 1}"
                nodes[sourceId] = InvestigationGraphNode(
                    id = sourceId,
                    type = "source",
                    label = source.title,
                    detail = listOf(source.provider, source.domain, source.url)
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
                )
                val assessment = evidenceAssessments[source.url]
                val relation = when (assessment) {
                    "supports" -> "user_assessed_supports"
                    "opposes" -> "user_assessed_opposes"
                    "context" -> "user_assessed_context"
                    else -> "unassessed"
                }
                edges += InvestigationGraphEdge(
                    fromNodeId = queryId,
                    toNodeId = sourceId,
                    relation = relation,
                    userAssigned = assessment == "supports" || assessment == "opposes" || assessment == "context"
                )
            }
        }

        return InvestigationGraph(
            nodes = nodes.values.toList(),
            edges = edges.distinct()
        )
    }
}
