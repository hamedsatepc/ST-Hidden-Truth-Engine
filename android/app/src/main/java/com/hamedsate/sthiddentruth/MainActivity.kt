package com.hamedsate.sthiddentruth

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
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
    val investigationStore = remember { InvestigationStore(context) }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var historyRecords by remember { mutableStateOf(emptyList<InvestigationRecord>()) }

    var text by rememberSaveable { mutableStateOf("") }
    var dark by remember { mutableStateOf(preferences.getBoolean("dark_theme", true)) }
    var persianUi by remember { mutableStateOf(preferences.getBoolean("persian_ui", true)) }
    fun label(fa: String, en: String) = if (persianUi) fa else en

    var report by remember { mutableStateOf<AnalysisReport?>(null) }
    var isAnalyzing by remember { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var useBrave by remember { mutableStateOf(preferences.getBoolean("use_brave_search", false)) }
    var hasBraveKey by remember { mutableStateOf(runCatching { EncryptedSecretStore.hasSecret(context) }.getOrDefault(false)) }
    var braveKeyDraft by remember { mutableStateOf("") }
    var evidenceQuery by rememberSaveable { mutableStateOf("") }
    var manualSearchDraft by rememberSaveable { mutableStateOf("") }
    var evidenceSources by remember { mutableStateOf<List<EvidenceSource>>(emptyList()) }
    var evidenceAssessments by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var evidenceError by remember { mutableStateOf<String?>(null) }
    var isSearchingEvidence by remember { mutableStateOf(false) }
    var evidenceSearchGeneration by remember { mutableStateOf(0) }
    var pendingJsonExport by remember { mutableStateOf<String?>(null) }
    val jsonExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val json = pendingJsonExport
        pendingJsonExport = null
        if (uri != null && json != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(json) }
                            ?: error("Unable to open the selected destination.")
                    }
                }
                Toast.makeText(
                    context,
                    if (saved.isSuccess) label("گزارش JSON ذخیره شد", "JSON report saved")
                    else label("ذخیره JSON ناموفق بود", "Could not save JSON report"),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    fun clearEvidenceResults() {
        evidenceSearchGeneration += 1
        isSearchingEvidence = false
        evidenceQuery = ""
        evidenceSources = emptyList()
        evidenceAssessments = emptyMap()
        evidenceError = null
    }

    fun searchForClaim(claim: String) {
        val useBraveSnapshot = useBrave
        val trimmed = claim.trim()
        val query = if (useBraveSnapshot) {
            BraveSearchClient.normalizeQuery(trimmed)
        } else {
            trimmed.take(300)
        }
        if (query.isBlank() || isSearchingEvidence) return

        evidenceSearchGeneration += 1
        val requestGeneration = evidenceSearchGeneration
        evidenceQuery = query
        evidenceSources = emptyList()
        evidenceAssessments = emptyMap()
        evidenceError = null
        val queryLanguage = if (query.any { it in '\u0600'..'\u06FF' }) "fa" else "en"
        scope.launch {
            if (requestGeneration == evidenceSearchGeneration) {
                isSearchingEvidence = true
            }
            try {
                val results = withContext(Dispatchers.IO) {
                    if (useBraveSnapshot) {
                        val secret = EncryptedSecretStore.read(context).orEmpty()
                        BraveSearchClient.search(query, secret, queryLanguage)
                    } else {
                        WikipediaSearchClient.search(query, queryLanguage)
                    }
                }
                if (requestGeneration == evidenceSearchGeneration) {
                    evidenceSources = results
                    if (results.isEmpty()) {
                        evidenceError = label(
                            "منبعی پیدا نشد. عبارت جست‌وجو را کوتاه‌تر یا دقیق‌تر کن.",
                            "No sources found. Try a shorter or more specific query."
                        )
                    }
                }
            } catch (error: Exception) {
                if (requestGeneration == evidenceSearchGeneration) {
                    evidenceError = when {
                        error.message?.contains("API key", true) == true ->
                            label("کلید API معتبر نیست یا در تنظیمات ثبت نشده است.", "The API key is missing or invalid.")
                        error.message?.contains("quota", true) == true ||
                            error.message?.contains("rate limit", true) == true ->
                            label("سهمیه جست‌وجو تمام شده یا محدودیت درخواست فعال است.", "Search quota or rate limit was reached.")
                        else -> label("جست‌وجو ناموفق بود. اتصال اینترنت و تنظیمات سرویس را بررسی کن.", "Search failed. Check your internet connection and provider settings.")
                    }
                }
            } finally {
                if (requestGeneration == evidenceSearchGeneration) {
                    isSearchingEvidence = false
                }
            }
        }
    }

    fun openEvidence(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Toast.makeText(
                context,
                label("مرورگری برای باز کردن پیوند پیدا نشد.", "No browser is available to open this link."),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun saveSettings() {
        try {
            if (braveKeyDraft.isNotBlank()) {
                EncryptedSecretStore.save(context, braveKeyDraft)
                hasBraveKey = true
                braveKeyDraft = ""
            }
            if (useBrave && !hasBraveKey) {
                Toast.makeText(
                    context,
                    label("برای Brave ابتدا کلید API را وارد کن.", "Enter a Brave API key first."),
                    Toast.LENGTH_LONG
                ).show()
                return
            }
            preferences.edit().putBoolean("use_brave_search", useBrave).apply()
            showSettings = false
        } catch (_: Exception) {
            Toast.makeText(
                context,
                label("ذخیره تنظیمات امن انجام نشد.", "Secure settings could not be saved."),
                Toast.LENGTH_LONG
            ).show()
        }
    }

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
                                label("تحلیل آفلاین و بررسی شواهد آنلاین", "Offline analysis and online evidence research"),
                                color = muted,
                                fontSize = 12.sp
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = {
                                        persianUi = !persianUi
                                        preferences.edit().putBoolean("persian_ui", persianUi).apply()
                                    }
                                ) { Text(if (persianUi) "EN" else "FA", color = foreground) }
                                TextButton(onClick = {
                                    historyRecords = runCatching { investigationStore.list() }.getOrDefault(emptyList())
                                    showHistory = true
                                }) {
                                    Text(label("پرونده‌ها", "CASES"), color = foreground, fontSize = 11.sp)
                                }
                                TextButton(onClick = { showSettings = true }) {
                                    Text(label("تنظیمات", "SETTINGS"), color = foreground, fontSize = 11.sp)
                                }
                            }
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
                                    label("موتور تحلیل ترکیبی", "HYBRID ANALYSIS ENGINE"),
                                    color = accent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.1.sp
                                )
                                Text(
                                    label("تحلیل محلی؛ جست‌وجوی منابع با انتخاب خودت", "Local analysis; source search only when requested"),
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
                                    "HYBRID",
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
                                    clearEvidenceResults()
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
                                        clearEvidenceResults()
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
                                    clearEvidenceResults()
                                },
                                enabled = !isAnalyzing
                            ) { Text(label("نمونه", "Sample"), color = foreground, fontSize = 12.sp) }
                            TextButton(
                                onClick = {
                                    text = ""
                                    report = null
                                    clearEvidenceResults()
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
                                    clearEvidenceResults()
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
                                "تحلیل اولیه روی دستگاه انجام می‌شود. فقط همان ادعا یا عبارت دستی که خودت برای جست‌وجو انتخاب و ارسال می‌کنی به سرویس بیرونی فرستاده می‌شود.",
                                "Initial analysis stays on this device. Only the claim or custom phrase you explicitly submit is sent to the search provider."
                            ),
                            color = muted,
                            fontSize = 11.sp
                        )
                    }

                    val result = report
                    if (result != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = {
                                    val saved = runCatching { investigationStore.save(text) }
                                    saved.onSuccess {
                                        historyRecords = runCatching { investigationStore.list() }.getOrDefault(emptyList())
                                        Toast.makeText(context, label("پرونده به‌صورت محلی ذخیره شد", "Investigation saved locally"), Toast.LENGTH_SHORT).show()
                                    }.onFailure {
                                        Toast.makeText(context, label("ذخیره پرونده ناموفق بود", "Could not save investigation"), Toast.LENGTH_LONG).show()
                                    }
                                },
                                enabled = text.isNotBlank()
                            ) { Text(label("ذخیره پرونده", "Save case"), color = foreground, fontSize = 12.sp) }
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
                                    val formatted = ReportFormatter.toPlainText(result, persianUi, evidenceSources, evidenceAssessments, evidenceQuery)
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
                                    val formatted = ReportFormatter.toPlainText(result, persianUi, evidenceSources, evidenceAssessments, evidenceQuery)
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
                            TextButton(
                                onClick = {
                                    pendingJsonExport = ReportJsonFormatter.toJson(
                                        result,
                                        evidenceSources,
                                        evidenceAssessments,
                                        evidenceQuery
                                    )
                                    jsonExportLauncher.launch("st-investigation-report.json")
                                }
                            ) { Text("JSON", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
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

                        ClaimListCard(
                            title = label("ادعاهای احتمالی؛ برای هرکدام منبع پیدا کن", "Potential claims — search each one"),
                            items = result.potentialClaims,
                            background = glass,
                            foreground = foreground,
                            muted = muted,
                            isFa = persianUi,
                            isSearching = isSearchingEvidence,
                            customQuery = manualSearchDraft,
                            onCustomQueryChange = { manualSearchDraft = it.take(600) },
                            onSearch = ::searchForClaim
                        )

                        if (evidenceQuery.isNotBlank()) {
                            EvidenceSearchCard(
                                query = evidenceQuery,
                                sources = evidenceSources,
                                assessments = evidenceAssessments,
                                onAssess = { url, assessment ->
                                    evidenceAssessments = if (assessment == null) {
                                        evidenceAssessments - url
                                    } else {
                                        evidenceAssessments + (url to assessment)
                                    }
                                },
                                error = evidenceError,
                                isLoading = isSearchingEvidence,
                                background = glass,
                                foreground = foreground,
                                muted = muted,
                                isFa = persianUi,
                                onOpen = ::openEvidence,
                                onClear = ::clearEvidenceResults
                            )
                        }

                        InvestigationGraphCard(
                            graph = InvestigationGraphBuilder.build(
                                report = result,
                                evidenceQuery = evidenceQuery,
                                evidenceSources = evidenceSources,
                                evidenceAssessments = evidenceAssessments
                            ),
                            background = glass,
                            foreground = foreground,
                            muted = muted,
                            accent = accent,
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
                        "ST HIDDEN TRUTH ENGINE • 1.2.0 • HYBRID",
                        color = muted,
                        fontSize = 10.sp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (showHistory) {
                AlertDialog(
                    onDismissRequest = { showHistory = false },
                    title = { Text(label("پرونده‌های ذخیره‌شده", "Saved investigations")) },
                    text = {
                        if (historyRecords.isEmpty()) {
                            Text(label("هنوز پرونده‌ای ذخیره نشده است.", "No investigations have been saved yet."))
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                historyRecords.forEach { record ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.padding(10.dp)) {
                                            Text(record.title, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                java.text.DateFormat.getDateTimeInstance().format(java.util.Date(record.createdAt)),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontSize = 11.sp
                                            )
                                            Text(
                                                record.inputText.take(180).replace("\\n", " ") + if (record.inputText.length > 180) "…" else "",
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontSize = 12.sp
                                            )
                                            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                                TextButton(onClick = {
                                                    scope.launch {
                                                        text = record.inputText
                                                        report = withContext(Dispatchers.Default) { TruthAnalyzer.analyze(record.inputText) }
                                                        clearEvidenceResults()
                                                        showHistory = false
                                                    }
                                                }) { Text(label("بازکردن", "Open")) }
                                                TextButton(onClick = {
                                                    runCatching { investigationStore.delete(record.id) }
                                                    historyRecords = runCatching { investigationStore.list() }.getOrDefault(emptyList())
                                                }) { Text(label("حذف", "Delete"), color = MaterialTheme.colorScheme.error) }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showHistory = false }) { Text(label("بستن", "Close")) }
                    }
                )
            }

            if (showSettings) {
                SettingsDialog(
                    isFa = persianUi,
                    useBrave = useBrave,
                    onUseBraveChange = { useBrave = it },
                    apiKeyDraft = braveKeyDraft,
                    onApiKeyDraftChange = { braveKeyDraft = it },
                    hasSavedKey = hasBraveKey,
                    onSave = ::saveSettings,
                    onClearKey = {
                        EncryptedSecretStore.clear(context)
                        hasBraveKey = false
                        braveKeyDraft = ""
                        useBrave = false
                        preferences.edit().putBoolean("use_brave_search", false).apply()
                    },
                    onOpenDocs = {
                        openEvidence("https://api-dashboard.search.brave.com/documentation/quickstart")
                    },
                    onDismiss = { showSettings = false }
                )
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
private fun ClaimListCard(
    title: String,
    items: List<String>,
    background: Color,
    foreground: Color,
    muted: Color,
    isFa: Boolean,
    isSearching: Boolean,
    customQuery: String,
    onCustomQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit
) {
    GlassCard(background) {
        Text(title, color = foreground, fontWeight = FontWeight.SemiBold)
        if (items.isEmpty()) {
            Text(
                if (isFa) "ادعای مشخصی با قواعد فعلی استخراج نشد. برای جست‌وجوی وب، متن را دقیق‌تر کن تا ادعای مشخصی شناسایی شود."
                else "No claims matched the current rules. Refine the text so a specific claim can be selected for source search.",
                color = muted,
                fontSize = 13.sp
            )
        } else {
            items.forEachIndexed { index, claim ->
                HorizontalDivider(color = muted.copy(alpha = 0.16f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Text((index + 1).toString() + ".", color = muted, fontSize = 12.sp)
                    Spacer(Modifier.width(7.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(claim, color = foreground, fontSize = 13.sp)
                        TextButton(
                            onClick = { onSearch(claim) },
                            enabled = !isSearching,
                            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp)
                        ) {
                            Text(
                                if (isFa) "جست‌وجوی منابع برای این ادعا"
                                else "Search sources for this claim",
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = muted.copy(alpha = 0.16f))
        Text(
            if (isFa) "جست‌وجوی دستی عبارت دلخواه" else "Search a custom phrase",
            color = foreground,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp
        )
        OutlinedTextField(
            value = customQuery,
            onValueChange = onCustomQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = false,
            minLines = 1,
            maxLines = 3,
            placeholder = {
                Text(
                    if (isFa) "فقط عبارت یا سؤال موردنظر را وارد کن…"
                    else "Enter only the phrase or question you want to search…"
                )
            }
        )
        Button(
            onClick = { onSearch(customQuery) },
            enabled = !isSearching && customQuery.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(if (isFa) "جست‌وجوی عبارت" else "Search phrase")
        }
    }
}

@Composable
private fun EvidenceSearchCard(
    query: String,
    sources: List<EvidenceSource>,
    assessments: Map<String, String>,
    onAssess: (String, String?) -> Unit,
    error: String?,
    isLoading: Boolean,
    background: Color,
    foreground: Color,
    muted: Color,
    isFa: Boolean,
    onOpen: (String) -> Unit,
    onClear: () -> Unit
) {
    GlassCard(background) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (isFa) "منابع پیدا‌شده" else "RETRIEVED SOURCES",
                color = foreground,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onClear) {
                Text(if (isFa) "پاک‌کردن" else "Clear", color = muted, fontSize = 11.sp)
            }
        }
        Text(
            (if (isFa) "عبارت جست‌وجو: " else "Search query: ") + query,
            color = muted,
            fontSize = 11.sp
        )
        Text(
            if (isFa) "نتایج زیر سرنخ و منبع برای مطالعه‌اند؛ وجود نتیجه یا رتبه آن، صحت ادعا را ثابت نمی‌کند."
            else "Results are leads and references for review; their presence or ranking does not prove a claim.",
            color = muted,
            fontSize = 11.sp
        )
        val supportingCount = assessments.values.count { it == "supports" }
        val opposingCount = assessments.values.count { it == "opposes" }
        val contextCount = assessments.values.count { it == "context" }
        Text(
            if (isFa) {
                "ارزیابی دستی شما: $supportingCount مؤید • $opposingCount مخالف • $contextCount زمینه‌ای"
            } else {
                "Your manual review: $supportingCount supporting • $opposingCount opposing • $contextCount context"
            },
            color = MaterialTheme.colorScheme.primary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
        if (isLoading) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text(if (isFa) "در حال جست‌وجوی منابع…" else "Searching sources…", color = muted, fontSize = 12.sp)
            }
        }
        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
        }
        sources.forEachIndexed { index, source ->
            HorizontalDivider(color = muted.copy(alpha = 0.18f))
            Text(
                (index + 1).toString() + ". " + source.title,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
            Text(
                source.provider + " • " + source.domain + if (source.publishedAt.isNotBlank()) " • " + source.publishedAt else "",
                color = muted,
                fontSize = 10.sp
            )
            if (source.snippet.isNotBlank()) {
                Text(source.snippet, color = foreground, fontSize = 12.sp)
            }
            TextButton(
                onClick = { onOpen(source.url) },
                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp)
            ) {
                Text(if (isFa) "بازکردن منبع ↗" else "Open source ↗", fontSize = 11.sp)
            }
            Text(
                if (isFa) "ارزیابی دستی منبع (پس از مطالعه)"
                else "Your assessment (after reading the source)",
                color = muted,
                fontSize = 10.sp
            )
            val selectedAssessment = assessments[source.url]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                listOf("supports", "opposes", "context").forEach { assessment ->
                    TextButton(
                        onClick = {
                            onAssess(
                                source.url,
                                if (selectedAssessment == assessment) null else assessment
                            )
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                    ) {
                        Text(
                            when (assessment) {
                                "supports" -> if (isFa) "مؤید" else "Supports"
                                "opposes" -> if (isFa) "مخالف" else "Opposes"
                                else -> if (isFa) "زمینه‌ای" else "Context"
                            },
                            color = if (selectedAssessment == assessment) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                muted
                            },
                            fontSize = 10.sp,
                            fontWeight = if (selectedAssessment == assessment) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsDialog(
    isFa: Boolean,
    useBrave: Boolean,
    onUseBraveChange: (Boolean) -> Unit,
    apiKeyDraft: String,
    onApiKeyDraftChange: (String) -> Unit,
    hasSavedKey: Boolean,
    onSave: () -> Unit,
    onClearKey: () -> Unit,
    onOpenDocs: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isFa) "تنظیمات موتور جست‌وجو" else "Search engine settings")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    if (isFa) "روش پیدا کردن شواهد بیرونی" else "External evidence provider",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = !useBrave, onClick = { onUseBraveChange(false) })
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (isFa) "ویکی‌پدیا" else "Wikipedia", fontWeight = FontWeight.Medium)
                        Text(
                            if (isFa) "رایگان و بدون کلید؛ پوشش محدودتر"
                            else "Free and keyless; narrower coverage",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = useBrave, onClick = { onUseBraveChange(true) })
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Brave Search API", fontWeight = FontWeight.Medium)
                        Text(
                            if (isFa) "جست‌وجوی وب گسترده‌تر؛ نیازمند کلید API"
                            else "Broader web search; requires an API key",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    }
                }
                if (useBrave) {
                    OutlinedTextField(
                        value = apiKeyDraft,
                        onValueChange = onApiKeyDraftChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text(if (isFa) "کلید API جدید" else "New API key") },
                        placeholder = {
                            Text(if (isFa) "کلید را اینجا جای‌گذاری کن" else "Paste your key here")
                        },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )
                    Text(
                        if (hasSavedKey) {
                            if (isFa) "یک کلید رمزگذاری‌شده روی این دستگاه ذخیره شده است."
                            else "An encrypted key is already stored on this device."
                        } else {
                            if (isFa) "هنوز کلیدی ذخیره نشده است."
                            else "No API key is stored yet."
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                    TextButton(onClick = onOpenDocs) {
                        Text(if (isFa) "راهنمای دریافت کلید Brave" else "Brave API key guide")
                    }
                }
                Text(
                    if (isFa) "کلید با Android Keystore رمزگذاری می‌شود. هنگام جست‌وجوی آنلاین فقط ادعا یا عبارت دلخواهی که خودت ارسال می‌کنی به سرویس انتخابی می‌رود، نه کل سند. هزینه و محدودیت سرویس تابع حساب ارائه‌دهنده است."
                    else "The key is encrypted with Android Keystore at rest. Online searches send only the claim or custom phrase you submit, never the entire document. Provider fees and quotas depend on your account.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )
                Text(
                    if (isFa) "از کلید شخصی خودت استفاده کن؛ کلید سازمانی یا پرامتیاز را وارد نکن. روی دستگاه روت‌شده یا آلوده، هیچ برنامه موبایلی نمی‌تواند محرمانگی کلید را به‌طور کامل تضمین کند."
                    else "Use your own personal key, not a shared or privileged organization key. On a rooted or compromised device, no mobile app can guarantee complete key secrecy.",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 11.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onSave) {
                Text(if (isFa) "ذخیره" else "Save")
            }
        },
        dismissButton = {
            Row {
                if (hasSavedKey) {
                    TextButton(onClick = onClearKey) {
                        Text(if (isFa) "حذف کلید" else "Remove key")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(if (isFa) "بستن" else "Close")
                }
            }
        }
    )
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


@Composable
private fun InvestigationGraphCard(
    graph: InvestigationGraph,
    background: Color,
    foreground: Color,
    muted: Color,
    accent: Color,
    isFa: Boolean
) {
    val nodesById = graph.nodes.associateBy { it.id }
    GlassCard(background) {
        Text(
            if (isFa) "گراف ارتباط شواهد" else "EVIDENCE RELATIONSHIP GRAPH",
            color = foreground,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            if (isFa) {
                "${graph.nodes.size} گره • ${graph.edges.size} ارتباط"
            } else {
                "${graph.nodes.size} nodes • ${graph.edges.size} relationships"
            },
            color = accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        if (graph.edges.isEmpty()) {
            Text(
                if (isFa) {
                    "هنوز ارتباطی برای نمایش وجود ندارد. برای دیدن ارتباط منابع، یک ادعا را جست‌وجو و منابع را به‌صورت دستی ارزیابی کن."
                } else {
                    "No relationships are available yet. Search for a claim and manually assess sources to connect them."
                },
                color = muted,
                fontSize = 12.sp
            )
        } else {
            graph.edges.forEachIndexed { index, edge ->
                val from = nodesById[edge.fromNodeId]
                val to = nodesById[edge.toNodeId]
                if (from != null && to != null) {
                    if (index > 0) HorizontalDivider(color = muted.copy(alpha = 0.18f))
                    Text(
                        when (edge.relation) {
                            "possible_contradiction" -> if (isFa) "نامزد تناقض واژگانی" else "POSSIBLE LEXICAL CONTRADICTION"
                            "near_duplicate" -> if (isFa) "جمله‌های بسیار مشابه" else "NEAR-DUPLICATE SENTENCES"
                            "user_assessed_supports" -> if (isFa) "برچسب دستی کاربر: مؤید" else "USER-MARKED: SUPPORTS"
                            "user_assessed_opposes" -> if (isFa) "برچسب دستی کاربر: مخالف" else "USER-MARKED: OPPOSES"
                            "user_assessed_context" -> if (isFa) "برچسب دستی کاربر: زمینه‌ای" else "USER-MARKED: CONTEXT"
                            else -> if (isFa) "منبع هنوز ارزیابی نشده" else "SOURCE NOT YET ASSESSED"
                        },
                        color = accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    GraphNodeSurface(from, background, foreground, muted, isFa)
                    Text("↓", color = muted, fontSize = 16.sp)
                    GraphNodeSurface(to, background, foreground, muted, isFa)
                    if (edge.sharedTerms.isNotEmpty()) {
                        Text(
                            (if (isFa) "واژه‌های مشترک: " else "Shared terms: ") +
                                edge.sharedTerms.joinToString(if (isFa) "، " else ", "),
                            color = muted,
                            fontSize = 10.sp
                        )
                    }
                    if (edge.score != null) {
                        Text(
                            (if (isFa) "شباهت واژگانی: " else "Lexical similarity: ") +
                                (edge.score * 100).toInt() + "%",
                            color = muted,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
        Text(
            if (isFa) {
                "این گراف فقط ارتباط‌های واژگانی و برچسب‌های دستی را نشان می‌دهد؛ هیچ رابطه‌ای به‌معنای اثبات صحت یا نادرستی ادعا نیست."
            } else {
                "This graph shows lexical review candidates and user-assigned labels only; no relationship proves or disproves a claim."
            },
            color = muted,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun GraphNodeSurface(
    node: InvestigationGraphNode,
    background: Color,
    foreground: Color,
    muted: Color,
    isFa: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = foreground.copy(alpha = 0.035f),
        border = androidx.compose.foundation.BorderStroke(1.dp, muted.copy(alpha = 0.18f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                if (node.type == "source") {
                    if (isFa) "منبع" else "SOURCE"
                } else {
                    if (isFa) "متن / ادعا" else "STATEMENT"
                },
                color = muted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
            Text(node.label, color = foreground, fontSize = 12.sp)
            if (node.detail.isNotBlank()) {
                Text(node.detail, color = muted, fontSize = 9.sp)
            }
        }
    }
}
