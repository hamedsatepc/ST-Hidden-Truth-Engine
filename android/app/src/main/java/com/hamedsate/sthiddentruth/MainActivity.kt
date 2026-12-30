package com.hamedsate.sthiddentruth

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_INPUT_LENGTH = 30_000
private const val PREFERENCES_NAME = "st_hidden_truth_preferences"
private const val SAMPLE_TEXT =
    "تهران پایتخت ایران است. تهران پایتخت ایران نیست. شاید ادعای دوم نیازمند بررسی دقیق‌تری باشد."

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { STTruthApp() }
    }
}

@Composable
private fun STTruthApp() {
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    }
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var text by rememberSaveable { mutableStateOf("") }
    var dark by remember { mutableStateOf(preferences.getBoolean("dark_theme", true)) }
    var persianUi by remember { mutableStateOf(preferences.getBoolean("persian_ui", true)) }
    var report by remember { mutableStateOf<AnalysisReport?>(null) }
    var isAnalyzing by remember { mutableStateOf(false) }

    val background = if (dark) Color(0xFF08111F) else Color(0xFFF2F6FC)
    val foreground = if (dark) Color(0xFFEAF1FF) else Color(0xFF17233A)
    val muted = if (dark) Color(0xFF9BAAC5) else Color(0xFF64748B)
    val glass = if (dark) Color(0xCC17243A) else Color(0xEFFFFFFF)
    val accent = Color(0xFF62D6C8)
    val scheme = if (dark) {
        darkColorScheme(
            primary = accent,
            secondary = Color(0xFF8DAAFF),
            background = background,
            surface = glass,
            onBackground = foreground,
            onSurface = foreground
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF087F78),
            secondary = Color(0xFF4667B2),
            background = background,
            surface = glass,
            onBackground = foreground,
            onSurface = foreground
        )
    }

    val isFa = persianUi
    fun label(fa: String, en: String) = if (isFa) fa else en

    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (persianUi) LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                background,
                                if (dark) Color(0xFF172C48) else Color(0xFFDCEBFA)
                            )
                        )
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .imePadding()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "ST / INTELLIGENCE",
                                color = accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.6.sp
                            )
                            Text(
                                "Hidden Truth Engine",
                                color = foreground,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                label("موتور بررسی متن آفلاین", "Offline text investigation"),
                                color = muted,
                                fontSize = 12.sp
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            TextButton(
                                onClick = {
                                    persianUi = !persianUi
                                    preferences.edit().putBoolean("persian_ui", persianUi).apply()
                                }
                            ) { Text(if (persianUi) "EN" else "FA", color = foreground) }
                            TextButton(
                                onClick = {
                                    dark = !dark
                                    preferences.edit().putBoolean("dark_theme", dark).apply()
                                }
                            ) { Text(label(if (dark) "حالت روشن" else "حالت تیره", if (dark) "LIGHT MODE" else "DARK MODE"), color = foreground, fontSize = 11.sp) }
                        }
                    }

                    GlassCard(glass) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    label("موتور تحلیل آفلاین", "ON-DEVICE ANALYSIS"),
                                    color = accent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.1.sp
                                )
                                Text(
                                    label("خصوصی، محلی و بدون نیاز به حساب", "Private, local and account-free"),
                                    color = foreground,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Surface(
                                color = accent.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    "OFFLINE",
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    GlassCard(glass) {
                        Text(
                            label("متن مورد بررسی", "TEXT TO INVESTIGATE"),
                            color = accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.0.sp
                        )
                        OutlinedTextField(
                            value = text,
                            onValueChange = { updated ->
                                if (updated.length <= MAX_INPUT_LENGTH) {
                                    text = updated
                                    report = null
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 190.dp),
                            placeholder = {
                                Text(
                                    label(
                                        "متن فارسی یا انگلیسی را اینجا وارد یا جای‌گذاری کنید…",
                                        "Paste or type Persian or English text here…"
                                    )
                                )
                            },
                            minLines = 7,
                            maxLines = 12,
                            enabled = !isAnalyzing
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text.length.toString() + " / " + MAX_INPUT_LENGTH,
                                color = muted,
                                fontSize = 11.sp
                            )
                            Spacer(Modifier.weight(1f))
                            TextButton(
                                onClick = {
                                    val pasted = clipboard.getText()?.text.orEmpty()
                                    if (pasted.isBlank()) {
                                        Toast.makeText(
                                            context,
                                            label("کلیپ‌بورد خالی است", "Clipboard is empty"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        text = pasted.take(MAX_INPUT_LENGTH)
                                        report = null
                                        if (pasted.length > MAX_INPUT_LENGTH) {
                                            Toast.makeText(
                                                context,
                                                label("متن به سقف ۳۰ هزار نویسه محدود شد", "Text was trimmed to 30,000 characters"),
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                },
                                enabled = !isAnalyzing
                            ) { Text(label("چسباندن", "Paste"), color = foreground, fontSize = 12.sp) }
                            TextButton(
                                onClick = {
                                    text = SAMPLE_TEXT
                                    report = null
                                },
                                enabled = !isAnalyzing
                            ) { Text(label("نمونه", "Sample"), color = foreground, fontSize = 12.sp) }
                            TextButton(
                                onClick = {
                                    text = ""
                                    report = null
                                },
                                enabled = text.isNotEmpty() && !isAnalyzing
                            ) { Text(label("پاک‌کردن", "Clear"), color = muted, fontSize = 12.sp) }
                        }
                        Button(
                            onClick = {
                                val inputSnapshot = text
                                scope.launch {
                                    isAnalyzing = true
                                    report = null
                                    try {
                                        report = withContext(Dispatchers.Default) {
                                            TruthAnalyzer.analyze(inputSnapshot)
                                        }
                                    } catch (_: Exception) {
                                        Toast.makeText(
                                            context,
                                            label("تحلیل انجام نشد؛ دوباره تلاش کنید", "Analysis failed; please retry"),
                                            Toast.LENGTH_LONG
                                        ).show()
                                    } finally {
                                        isAnalyzing = false
                                    }
                                }
                            },
                            enabled = text.isNotBlank() && !isAnalyzing,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (isAnalyzing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(label("در حال تحلیل…", "Analyzing…"))
                            } else {
                                Text(label("تحلیل متن", "Analyze text"), fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(
                            label(
                                "متن واردشده فقط روی همین دستگاه پردازش می‌شود و به سرور ارسال نمی‌شود.",
                                "Input is processed on this device and is not sent to a server."
                            ),
                            color = muted,
                            fontSize = 11.sp
                        )
                    }

                    val result = report
                    if (result != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    label("گزارش تحلیل", "ANALYSIS REPORT"),
                                    color = accent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp
                                )
                                Text(
                                    label("نشانه‌های استخراج‌شده از متن", "Signals extracted from the text"),
                                    color = muted,
                                    fontSize = 12.sp
                                )
                            }
                            TextButton(
                                onClick = {
                                    val formatted = ReportFormatter.toPlainText(result, persianUi)
                                    clipboard.setText(AnnotatedString(formatted))
                                    Toast.makeText(
                                        context,
                                        label("گزارش کپی شد", "Report copied"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            ) { Text(label("کپی گزارش", "Copy report"), color = foreground, fontSize = 12.sp) }
                            TextButton(
                                onClick = {
                                    val formatted = ReportFormatter.toPlainText(result, persianUi)
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "ST Hidden Truth Engine report")
                                        putExtra(Intent.EXTRA_TEXT, formatted)
                                    }
                                    try {
                                        context.startActivity(
                                            Intent.createChooser(
                                                sendIntent,
                                                label("اشتراک‌گذاری گزارش", "Share report")
                                            )
                                        )
                                    } catch (_: Exception) {
                                        Toast.makeText(
                                            context,
                                            label("امکان اشتراک‌گذاری وجود ندارد", "Sharing is unavailable"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            ) { Text(label("اشتراک", "Share"), color = foreground, fontSize = 12.sp) }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            MetricCard(
                                label("واژه‌ها", "Words"),
                                result.wordCount.toString(),
                                glass,
                                foreground,
                                muted,
                                Modifier.weight(1f)
                            )
                            MetricCard(
                                label("جمله‌ها", "Sentences"),
                                result.sentenceCount.toString(),
                                glass,
                                foreground,
                                muted,
                                Modifier.weight(1f)
                            )
                            MetricCard(
                                label("ادعاها", "Claims"),
                                result.potentialClaims.size.toString(),
                                glass,
                                foreground,
                                muted,
                                Modifier.weight(1f)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            MetricCard(
                                label("پاراگراف‌ها", "Paragraphs"),
                                result.paragraphCount.toString(),
                                glass,
                                foreground,
                                muted,
                                Modifier.weight(1f)
                            )
                            MetricCard(
                                label("میانگین واژه/جمله", "Avg. words/sentence"),
                                String.format(java.util.Locale.ROOT, "%.1f", result.averageWordsPerSentence),
                                glass,
                                foreground,
                                muted,
                                Modifier.weight(1f)
                            )
                        }

                        ResultListCard(
                            label("ادعاهای احتمالی", "Potential claims"),
                            result.potentialClaims,
                            glass,
                            foreground,
                            muted,
                            emptyFa = "ادعای مشخصی با قواعد فعلی پیدا نشد.",
                            emptyEn = "No claims matched the current heuristics.",
                            isFa = persianUi
                        )

                        ResultListCard(
                            label("نشانه‌های عدم‌قطعیت", "Uncertainty signals"),
                            result.uncertaintyMarkers,
                            glass,
                            foreground,
                            muted,
                            emptyFa = "نشانه عدم‌قطعیت شناخته‌شده‌ای پیدا نشد.",
                            emptyEn = "No recognized uncertainty markers were found.",
                            isFa = persianUi
                        )

                        GlassCard(glass) {
                            Text(
                                label("مفاهیم پرتکرار", "REPEATED CONCEPTS"),
                                color = foreground,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (result.repeatedConcepts.isEmpty()) {
                                Text(label("مفهوم پرتکراری پیدا نشد.", "No repeated concepts found."), color = muted, fontSize = 13.sp)
                            } else {
                                result.repeatedConcepts.forEach { (term, count) ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(term, color = foreground, modifier = Modifier.weight(1f), fontSize = 13.sp)
                                        Text("× " + count, color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Text(
                                label(
                                    "تکرار واژه به‌تنهایی به معنی ارتباط یا اهمیت معنایی نیست.",
                                    "Word frequency alone does not establish a meaningful relationship."
                                ),
                                color = muted,
                                fontSize = 11.sp
                            )
                        }

                        TextSignalCard(
                            label("زبان مطلق و قطعی", "ABSOLUTE-LANGUAGE SIGNALS"),
                            result.absoluteLanguageSignals,
                            glass,
                            foreground,
                            muted,
                            persianUi
                        )

                        TextSignalCard(
                            label("عبارت‌های علت‌ومعلولی", "CAUSAL-LANGUAGE SIGNALS"),
                            result.causalSignals,
                            glass,
                            foreground,
                            muted,
                            persianUi
                        )

                        TextSignalCard(
                            label("ارجاع به منابع و گزارش‌ها", "SOURCE-ATTRIBUTION SIGNALS"),
                            result.attributionSignals,
                            glass,
                            foreground,
                            muted,
                            persianUi
                        )

                        NumericStatementCard(
                            label("جمله‌های دارای عدد", "NUMERIC STATEMENTS"),
                            result.numericStatements,
                            glass,
                            foreground,
                            muted,
                            persianUi
                        )

                        SimilarSentencesCard(
                            label("جمله‌های بسیار مشابه", "NEAR-DUPLICATE SENTENCES"),
                            result.similarSentenceCandidates,
                            glass,
                            foreground,
                            muted,
                            persianUi
                        )

                        GlassCard(glass) {
                            Text(
                                label("جفت‌های نیازمند بررسی", "POSSIBLE CONTRADICTIONS"),
                                color = foreground,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (result.contradictionCandidates.isEmpty()) {
                                Text(
                                    label(
                                        "جفتی با هم‌پوشانی واژگانی و قطبیت متفاوت پیدا نشد.",
                                        "No statement pairs with sufficient lexical overlap and opposite polarity were found."
                                    ),
                                    color = muted,
                                    fontSize = 13.sp
                                )
                            } else {
                                result.contradictionCandidates.forEachIndexed { index, candidate ->
                                    HorizontalDivider(color = muted.copy(alpha = 0.2f))
                                    Text(
                                        label("نامزد " + (index + 1), "Candidate " + (index + 1)),
                                        color = accent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(candidate.first, color = foreground, fontSize = 13.sp)
                                    Text("↔", color = muted)
                                    Text(candidate.second, color = foreground, fontSize = 13.sp)
                                    Text(
                                        label(
                                            "واژه‌های مشترک: " + candidate.sharedTerms.joinToString("، "),
                                            "Shared terms: " + candidate.sharedTerms.joinToString(", ")
                                        ),
                                        color = muted,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        label(
                                            "هم‌پوشانی: " + (candidate.similarity * 100).toInt() + "٪",
                                            "Overlap: " + (candidate.similarity * 100).toInt() + "%"
                                        ),
                                        color = muted,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        label("سطح اطمینان: پایین (نیازمند بازبینی)", "Confidence: low (review required)"),
                                        color = muted,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        GlassCard(glass) {
                            Text(
                                label("محدودیت‌های تحلیل", "ANALYSIS LIMITATIONS"),
                                color = foreground,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                label(
                                    "این ابزار ادعاها را با منابع مستقل بررسی نمی‌کند. عبارت قطعی اثبات فریب نیست؛ عبارت علت‌ومعلولی رابطه علّی را ثابت نمی‌کند؛ اشاره به منبع اعتبار آن را تأیید نمی‌کند و اعداد نیز با داده بیرونی اعتبارسنجی نمی‌شوند. جفت‌های پیشنهادی و جمله‌های مشابه فقط بر اساس قواعد واژگانی استخراج می‌شوند و ممکن است خطا داشته باشند.",
                                    "The engine does not verify claims against independent sources. Absolute wording does not prove deception; causal wording does not prove causation; source mentions do not establish source reliability; and extracted numbers are not validated. Candidate pairs and near-duplicates are rule-based lexical signals and can be wrong."
                                ),
                                color = muted,
                                fontSize = 12.sp
                            )
                        }
                    } else {
                        GlassCard(glass) {
                            Text(
                                label("آماده بررسی", "READY TO INVESTIGATE"),
                                color = foreground,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                label(
                                    "یک متن وارد کن تا موتور، ادعاهای احتمالی، نشانه‌های عدم‌قطعیت، واژه‌های پرتکرار و جفت‌های مشکوک را استخراج کند.",
                                    "Enter text to extract potential claims, uncertainty signals, repeated terms and statement pairs worth reviewing."
                                ),
                                color = muted,
                                fontSize = 13.sp
                            )
                        }
                    }

                    Text(
                        "ST HIDDEN TRUTH ENGINE • 0.4.0 • OFFLINE",
                        color = muted,
                        fontSize = 10.sp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassCard(
    background: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = background,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.13f), RoundedCornerShape(22.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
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
    Surface(color = background, shape = RoundedCornerShape(17.dp), modifier = modifier) {
        Column(
            Modifier.padding(horizontal = 11.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(value, color = foreground, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(label, color = muted, fontSize = 10.sp, maxLines = 1)
        }
    }
}

@Composable
private fun TextSignalCard(
    title: String,
    items: List<TextSignal>,
    background: Color,
    foreground: Color,
    muted: Color,
    isFa: Boolean
) {
    GlassCard(background) {
        Text(title, color = foreground, fontWeight = FontWeight.SemiBold)
        if (items.isEmpty()) {
            Text(
                if (isFa) "نشانه‌ای از این نوع پیدا نشد." else "No signals of this type were found.",
                color = muted,
                fontSize = 13.sp
            )
        } else {
            items.forEach { item ->
                HorizontalDivider(color = muted.copy(alpha = 0.18f))
                Text(
                    if (isFa) "جمله ${item.sentenceIndex}" else "Sentence ${item.sentenceIndex}",
                    color = muted,
                    fontSize = 10.sp
                )
                Text(item.sentence, color = foreground, fontSize = 13.sp)
                Text(
                    (if (isFa) "عبارت‌های شناسایی‌شده: " else "Matched terms: ") +
                        item.matchedTerms.joinToString(if (isFa) "، " else ", "),
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun NumericStatementCard(
    title: String,
    items: List<NumericStatement>,
    background: Color,
    foreground: Color,
    muted: Color,
    isFa: Boolean
) {
    GlassCard(background) {
        Text(title, color = foreground, fontWeight = FontWeight.SemiBold)
        if (items.isEmpty()) {
            Text(
                if (isFa) "جمله دارای عددی پیدا نشد." else "No numeric statements were found.",
                color = muted,
                fontSize = 13.sp
            )
        } else {
            items.forEach { item ->
                HorizontalDivider(color = muted.copy(alpha = 0.18f))
                Text(
                    if (isFa) "جمله ${item.sentenceIndex}" else "Sentence ${item.sentenceIndex}",
                    color = muted,
                    fontSize = 10.sp
                )
                Text(item.sentence, color = foreground, fontSize = 13.sp)
                Text(
                    (if (isFa) "مقادیر: " else "Values: ") +
                        item.numbers.joinToString(if (isFa) "، " else ", "),
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun SimilarSentencesCard(
    title: String,
    items: List<SentenceSimilarityCandidate>,
    background: Color,
    foreground: Color,
    muted: Color,
    isFa: Boolean
) {
    GlassCard(background) {
        Text(title, color = foreground, fontWeight = FontWeight.SemiBold)
        if (items.isEmpty()) {
            Text(
                if (isFa) "جمله بسیار مشابهی پیدا نشد." else "No near-duplicate sentences were found.",
                color = muted,
                fontSize = 13.sp
            )
        } else {
            items.forEach { item ->
                HorizontalDivider(color = muted.copy(alpha = 0.18f))
                Text(
                    if (isFa) "جمله‌های ${item.firstIndex} و ${item.secondIndex}" else "Sentences ${item.firstIndex} and ${item.secondIndex}",
                    color = muted,
                    fontSize = 10.sp
                )
                Text(item.first, color = foreground, fontSize = 13.sp)
                Text("↔", color = muted)
                Text(item.second, color = foreground, fontSize = 13.sp)
                Text(
                    (if (isFa) "واژه‌های مشترک: " else "Shared terms: ") +
                        item.sharedTerms.joinToString(if (isFa) "، " else ", "),
                    color = muted,
                    fontSize = 11.sp
                )
                Text(
                    (if (isFa) "شباهت واژگانی: " else "Lexical similarity: ") +
                        (item.similarity * 100).toInt() + "%",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun ResultListCard(
    title: String,
    items: List<String>,
    background: Color,
    foreground: Color,
    muted: Color,
    emptyFa: String,
    emptyEn: String,
    isFa: Boolean
) {
    GlassCard(background) {
        Text(title, color = foreground, fontWeight = FontWeight.SemiBold)
        if (items.isEmpty()) {
            Text(if (isFa) emptyFa else emptyEn, color = muted, fontSize = 13.sp)
        } else {
            items.forEachIndexed { index, item ->
                Row(verticalAlignment = Alignment.Top) {
                    Text((index + 1).toString() + ".", color = muted, fontSize = 12.sp)
                    Spacer(Modifier.width(7.dp))
                    Text(item, color = foreground, fontSize = 13.sp, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
