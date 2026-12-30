package com.hamedsate.sthiddentruth

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { STTruthApp() }
    }
}

@Composable
private fun STTruthApp() {
    var text by remember { mutableStateOf("") }
    var dark by remember { mutableStateOf(true) }
    var report by remember { mutableStateOf<AnalysisReport?>(null) }
    val bg = if (dark) Color(0xFF0A1020) else Color(0xFFF2F6FC)
    val fg = if (dark) Color(0xFFEAF1FF) else Color(0xFF17233A)
    val muted = if (dark) Color(0xFF9BAAC5) else Color(0xFF64748B)
    val glass = if (dark) Color(0xCC17243A) else Color(0xCCFFFFFF)
    val accent = Color(0xFF62D6C8)

    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.linearGradient(listOf(bg, if (dark) Color(0xFF172C48) else Color(0xFFDCEBFA)))
            )
        ) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ST / INTELLIGENCE", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("Hidden Truth Engine", color = fg, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                        Text("Offline text investigation", color = muted, fontSize = 13.sp)
                    }
                    TextButton(onClick = { dark = !dark }) {
                        Text(if (dark) "LIGHT" else "DARK", color = fg)
                    }
                }

                Surface(
                    color = glass,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(24.dp))
                ) {
                    Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("TEXT INPUT", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = text,
                            onValueChange = {
                                if (it.length <= 30000) {
                                    text = it
                                    report = null
                                }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 190.dp),
                            placeholder = { Text("Paste the text you want to investigate…") },
                            minLines = 7
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${text.length} / 30,000", color = muted, fontSize = 11.sp)
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { text = ""; report = null }, enabled = text.isNotEmpty()) {
                                Text("Clear", color = muted)
                            }
                            Button(
                                onClick = { report = TruthAnalyzer.analyze(text) },
                                enabled = text.isNotBlank()
                            ) { Text("Analyze") }
                        }
                    }
                }

                report?.let { result ->
                    Text("ANALYSIS REPORT", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricCard("Words", result.wordCount.toString(), glass, fg, muted, Modifier.weight(1f))
                        MetricCard("Sentences", result.sentenceCount.toString(), glass, fg, muted, Modifier.weight(1f))
                        MetricCard("Claims", result.potentialClaims.size.toString(), glass, fg, muted, Modifier.weight(1f))
                    }
                    ResultSection("Potential claims", result.potentialClaims, glass, fg, muted)
                    ResultSection("Uncertainty signals", result.uncertaintyMarkers, glass, fg, muted)
                    Surface(color = glass, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Repeated concepts", color = fg, fontWeight = FontWeight.SemiBold)
                            if (result.repeatedConcepts.isEmpty()) {
                                Text("No repeated concepts detected.", color = muted, fontSize = 13.sp)
                            } else {
                                result.repeatedConcepts.forEach { (term, count) ->
                                    Row {
                                        Text(term, color = fg, modifier = Modifier.weight(1f), fontSize = 13.sp)
                                        Text("× $count", color = accent, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }
                    Surface(color = glass, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Possible contradictions", color = fg, fontWeight = FontWeight.SemiBold)
                            if (result.contradictionCandidates.isEmpty()) {
                                Text("No likely lexical contradiction pairs found.", color = muted, fontSize = 13.sp)
                            } else {
                                result.contradictionCandidates.forEachIndexed { index, candidate ->
                                    Text("Candidate ${index + 1}", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text(candidate.first, color = fg, fontSize = 13.sp)
                                    Text("↔", color = muted)
                                    Text(candidate.second, color = fg, fontSize = 13.sp)
                                    Text("Shared terms: ${candidate.overlap}", color = muted, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                    Text(
                        "These are automated text signals, not verified facts. Contradiction candidates require human review.",
                        color = muted, fontSize = 11.sp
                    )
                } ?: run {
                    Surface(color = glass, shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("READY FOR ANALYSIS", color = fg, fontWeight = FontWeight.SemiBold)
                            Text("Your text is processed on this device. No account or network connection is required for this analysis.", color = muted, fontSize = 13.sp)
                        }
                    }
                }

                Text("ST HIDDEN TRUTH ENGINE • OFFLINE MVP", color = muted, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    background: Color,
    foreground: Color,
    muted: Color,
    modifier: Modifier = Modifier
) {
    Surface(color = background, shape = RoundedCornerShape(16.dp), modifier = modifier) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, color = foreground, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Text(label, color = muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun ResultSection(
    title: String,
    items: List<String>,
    background: Color,
    foreground: Color,
    muted: Color
) {
    Surface(color = background, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = foreground, fontWeight = FontWeight.SemiBold)
            if (items.isEmpty()) {
                Text("Nothing detected in this text.", color = muted, fontSize = 13.sp)
            } else {
                items.forEachIndexed { index, item ->
                    Text("${index + 1}. $item", color = foreground, fontSize = 13.sp)
                }
            }
        }
    }
}
