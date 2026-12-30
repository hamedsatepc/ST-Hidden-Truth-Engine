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
    val bg = if (dark) Color(0xFF0A1020) else Color(0xFFF2F6FC)
    val fg = if (dark) Color(0xFFEAF1FF) else Color(0xFF17233A)
    val muted = if (dark) Color(0xFF9BAAC5) else Color(0xFF64748B)
    val glass = if (dark) Color(0xFF17243ACC) else Color(0xFFFFFFFFCC)

    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.linearGradient(
                    listOf(bg, if (dark) Color(0xFF172C48) else Color(0xFFDCEBFA))
                )
            )
        ) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ST / INTELLIGENCE", color = Color(0xFF62D6C8), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("Hidden Truth Engine", color = fg, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                        Text("Analyze text. Examine claims. Find signals.", color = muted, fontSize = 13.sp)
                    }
                    TextButton(onClick = { dark = !dark }) {
                        Text(if (dark) "LIGHT" else "DARK", color = fg)
                    }
                }
                Surface(
                    color = glass,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(24.dp))
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("TEXT INPUT", color = Color(0xFF62D6C8), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = text,
                            onValueChange = { if (it.length <= 30000) text = it },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 190.dp),
                            placeholder = { Text("Paste the text you want to investigate…") },
                            minLines = 7
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${text.length} / 30,000 characters", color = muted, fontSize = 11.sp)
                            Spacer(Modifier.weight(1f))
                            Button(onClick = { /* Analysis engine integration is the next milestone. */ }, enabled = text.isNotBlank()) {
                                Text("Analyze")
                            }
                        }
                    }
                }
                Surface(color = glass, shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ANALYSIS STATUS", color = fg, fontWeight = FontWeight.SemiBold)
                        Text("The native Android shell is ready for engine integration.", color = muted, fontSize = 13.sp)
                        Text("No claim is treated as fact without evidence.", color = Color(0xFF62D6C8), fontSize = 12.sp)
                    }
                }
                Text("ST HIDDEN TRUTH ENGINE  •  EARLY BUILD", color = muted, fontSize = 10.sp)
            }
        }
    }
}
