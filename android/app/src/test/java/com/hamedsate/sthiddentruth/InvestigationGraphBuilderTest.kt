package com.hamedsate.sthiddentruth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InvestigationGraphBuilderTest {
    @Test
    fun connectsPossibleContradictionsWithoutCallingThemFacts() {
        val report = TruthAnalyzer.analyze(
            "The system is active. The system is not active."
        )

        val graph = InvestigationGraphBuilder.build(report)

        assertTrue(graph.nodes.any { it.label == "The system is active." })
        assertTrue(graph.nodes.any { it.label == "The system is not active." })
        assertTrue(graph.edges.any { it.relation == "possible_contradiction" })
        assertTrue(graph.edges.all { edge ->
            graph.nodes.any { it.id == edge.fromNodeId } &&
                graph.nodes.any { it.id == edge.toNodeId }
        })
    }

    @Test
    fun distinguishesUserAssessmentsFromUnassessedSources() {
        val report = TruthAnalyzer.analyze("The city has 20 parks.")
        val supporting = EvidenceSource(
            title = "City report",
            url = "https://example.org/city",
            snippet = "A city source excerpt",
            domain = "example.org",
            publishedAt = "",
            provider = "Wikipedia"
        )
        val unassessed = EvidenceSource(
            title = "Reference page",
            url = "https://example.net/reference",
            snippet = "A reference excerpt",
            domain = "example.net",
            publishedAt = "",
            provider = "Brave"
        )

        val graph = InvestigationGraphBuilder.build(
            report = report,
            evidenceQuery = "The city has 20 parks.",
            evidenceSources = listOf(supporting, unassessed),
            evidenceAssessments = mapOf(supporting.url to "supports")
        )

        val supportingEdge = graph.edges.single { it.toNodeId == "source_1" }
        val unassessedEdge = graph.edges.single { it.toNodeId == "source_2" }

        assertEquals("user_assessed_supports", supportingEdge.relation)
        assertTrue(supportingEdge.userAssigned)
        assertEquals("unassessed", unassessedEdge.relation)
        assertFalse(unassessedEdge.userAssigned)
    }
}
