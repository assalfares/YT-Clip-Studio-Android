package com.faresassal.ytclipstudio

import android.Manifest
import android.content.ClipboardManager
import android.content.ContentValues
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.webkit.MimeTypeMap
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.ceil

private val AccentViolet = Color(0xFF7C3AED)
private val AccentGreen = Color(0xFF10B981)
private val AccentRed = Color(0xFFEF4444)

data class AppPalette(
    val bg: Color,
    val card: Color,
    val border: Color,
    val textPrimary: Color,
    val textMuted: Color
)

private fun paletteFor(dark: Boolean) = if (dark) {
    AppPalette(
        bg = Color(0xFF0A0E1A),
        card = Color(0xFF131A2C),
        border = Color(0xFF232D47),
        textPrimary = Color(0xFFF1F5F9),
        textMuted = Color(0xFF94A3B8)
    )
} else {
    AppPalette(
        bg = Color(0xFFF1F5F9),
        card = Color(0xFFFFFFFF),
        border = Color(0xFFCBD5E1),
        textPrimary = Color(0xFF0F172A),
        textMuted = Color(0xFF475569)
    )
}

class MainActivity : ComponentActivity() {
    private var sharedUrlState = mutableStateOf("")

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val perms = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        ) {
            perms.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
        if (perms.isNotEmpty()) permissionLauncher.launch(perms.toTypedArray())

        NotificationHelper.ensureChannel(this)
        handleShareIntent(intent)

        setContent {
            val prefs = remember { getSharedPreferences("ytclip_prefs", Context.MODE_PRIVATE) }
            var darkTheme by remember { mutableStateOf(prefs.getBoolean("dark_theme", true)) }
            val pal = remember(darkTheme) { paletteFor(darkTheme) }

            MaterialTheme(
                colorScheme = if (darkTheme) {
                    darkColorScheme(
                        primary = AccentViolet,
                        background = pal.bg,
                        surface = pal.card,
                        onPrimary = Color.White,
                        onBackground = pal.textPrimary,
                        onSurface = pal.textPrimary
                    )
                } else {
                    lightColorScheme(
                        primary = AccentViolet,
                        background = pal.bg,
                        surface = pal.card,
                        onPrimary = Color.White,
                        onBackground = pal.textPrimary,
                        onSurface = pal.textPrimary
                    )
                }
            ) {
                YTClipStudioApp(
                    incomingUrl = sharedUrlState.value,
                    onIncomingConsumed = { sharedUrlState.value = "" },
                    darkTheme = darkTheme,
                    onToggleTheme = {
                        darkTheme = !darkTheme
                        prefs.edit().putBoolean("dark_theme", darkTheme).apply()
                    },
                    pal = pal
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShareIntent(intent)
    }

    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val text = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
            val match = Regex("https?://\\S+").find(text)?.value
            if (!match.isNullOrBlank()) {
                sharedUrlState.value = match
            }
        }
    }
}

@Composable
fun YTClipStudioApp(
    incomingUrl: String,
    onIncomingConsumed: () -> Unit,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    pal: AppPalette
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("ytclip_prefs", Context.MODE_PRIVATE) }

    var lang by remember {
        val savedCode = prefs.getString("lang", "ar") ?: "ar"
        mutableStateOf(AppLang.entries.firstOrNull { it.code == savedCode } ?: AppLang.AR)
    }
    val tr = remember(lang) { getStrings(lang) }
    var currentTab by remember { mutableIntStateOf(0) }

    // Studio state
    var url by remember { mutableStateOf("") }
    var isFetching by remember { mutableStateOf(false) }
    var videoTitle by remember { mutableStateOf("") }
    var videoUploader by remember { mutableStateOf("") }
    var videoDuration by remember { mutableFloatStateOf(0f) }
    var outputName by remember { mutableStateOf("") }

    var isAudioMp3 by remember { mutableStateOf(false) }
    var selectedRes by remember { mutableStateOf("1080p") }
    var mp3Bitrate by remember { mutableStateOf(prefs.getString("mp3_bitrate", "192") ?: "192") }
    var fullVideo by remember { mutableStateOf(true) }
    var startSec by remember { mutableIntStateOf(0) }
    var endSec by remember { mutableIntStateOf(60) }
    var startText by remember { mutableStateOf("00:00:00") }
    var endText by remember { mutableStateOf("00:01:00") }

    var smartSplitEnabled by remember { mutableStateOf(prefs.getBoolean("smart_split", true)) }
    var splitLimitMbText by remember { mutableStateOf(prefs.getString("split_mb", "45") ?: "45") }

    // Download & Progress state
    var isDownloading by remember { mutableStateOf(false) }
    var activeProcessId by remember { mutableStateOf<String?>(null) }
    var stats by remember { mutableStateOf(DownloadStats()) }
    var statusText by remember { mutableStateOf(tr.ready) }
    var logLine by remember { mutableStateOf("") }
    var lastSavedTarget by remember { mutableStateOf<String?>(null) }
    var isUpdatingEngine by remember { mutableStateOf(false) }
    var availableUpdate by remember { mutableStateOf<Pair<String, String>?>(null) }

    // Queue & History
    val taskQueue = remember { mutableStateListOf<QueueItem>() }
    var historyItems by remember {
        mutableStateOf(historyListFromJson(prefs.getString("history_json", null)))
    }
    var historyQuery by remember { mutableStateOf("") }

    fun saveHistory(newList: List<HistoryItem>) {
        historyItems = newList
        prefs.edit().putString("history_json", historyListToJson(newList)).apply()
    }

    fun syncTimes(s: Int, e: Int) {
        val maxD = if (videoDuration > 1f) videoDuration.toInt() else 86399
        val clampedS = s.coerceIn(0, maxD)
        val clampedE = e.coerceIn(clampedS + 1, maxOf(clampedS + 1, maxD))
        startSec = clampedS
        endSec = clampedE
        startText = formatSeconds(clampedS)
        endText = formatSeconds(clampedE)
    }

    fun fetchInfo(targetUrl: String) {
        val clean = targetUrl.trim()
        if (!clean.startsWith("http://") && !clean.startsWith("https://")) return
        isFetching = true
        statusText = tr.fetching
        scope.launch {
            try {
                val info = withContext(Dispatchers.IO) {
                    val req = YoutubeDLRequest(clean).apply { addOption("--no-playlist") }
                    YoutubeDL.getInstance().getInfo(req)
                }
                val title = info.title ?: "Video"
                videoTitle = title
                videoUploader = info.uploader ?: ""
                outputName = sanitizeFilename(title)
                val dur = info.duration.toFloat().coerceAtLeast(0f)
                videoDuration = dur
                if (dur > 0f) {
                    syncTimes(0, dur.toInt())
                }
                statusText = tr.ready
            } catch (e: Exception) {
                statusText = "${tr.fetchError}: ${e.localizedMessage ?: ""}"
            } finally {
                isFetching = false
            }
        }
    }

    suspend fun runSingleDownload(item: QueueItem): Boolean {
        val workDir = File(context.cacheDir, "ytdl_work_${UUID.randomUUID()}").apply { mkdirs() }
        val mainHandler = Handler(Looper.getMainLooper())
        val pid = UUID.randomUUID().toString()
        activeProcessId = pid
        stats = DownloadStats(progress = 0f, percentText = "0%")
        statusText = if (item.isAudioMp3) tr.downloadingAudio else tr.downloadingVideo
        logLine = "Starting yt-dlp..."
        val notifTitle = item.outputName.ifBlank { item.title.ifBlank { "YT Clip Studio" } }
        NotificationHelper.updateProgress(context, notifTitle, 0, "--", "--", force = true)

        return try {
            val baseTemplate = if (item.outputName.isNotBlank()) {
                sanitizeFilename(item.outputName) + ".%(ext)s"
            } else {
                "%(title).80s.%(ext)s"
            }

            val req = YoutubeDLRequest(item.url).apply {
                addOption("--no-playlist")
                addOption("--no-mtime")
                addOption("--newline")
                addOption("-o", "${workDir.absolutePath}/$baseTemplate")
                if (item.isAudioMp3) {
                    addOption("-x")
                    addOption("--audio-format", "mp3")
                    addOption("--audio-quality", "${item.mp3Bitrate}K")
                } else {
                    val fmt = when (item.resolution) {
                        "BEST" -> "bestvideo[ext=mp4]+bestaudio[ext=m4a]/best[ext=mp4]/best"
                        else -> {
                            val h = item.resolution.removeSuffix("p")
                            "bestvideo[height<=$h][ext=mp4]+bestaudio[ext=m4a]/best[height<=$h][ext=mp4]/best"
                        }
                    }
                    addOption("-f", fmt)
                    addOption("--merge-output-format", "mp4")
                    if (!item.fullVideo && item.endSec > item.startSec) {
                        val s = formatSeconds(item.startSec)
                        val e = formatSeconds(item.endSec)
                        addOption("--download-sections", "*$s-$e")
                        addOption("--force-keyframes-at-cuts")
                    }
                }
            }

            withContext(Dispatchers.IO) {
                YoutubeDL.getInstance().execute(req, pid) { p, _, line ->
                    mainHandler.post {
                        val parsed = parseYtdlpProgress(line, p)
                        if (parsed != null) {
                            stats = parsed
                            NotificationHelper.updateProgress(
                                context,
                                notifTitle,
                                (parsed.progress * 100).toInt(),
                                parsed.speedText,
                                parsed.etaText
                            )
                        } else if (p >= 0f) {
                            val clamped = p.coerceIn(0f, 100f)
                            stats = stats.copy(
                                progress = clamped / 100f,
                                percentText = "%.1f%%".format(Locale.US, clamped)
                            )
                        }
                        if (line.isNotBlank()) logLine = line
                    }
                }
            }

            val downloadedFile = workDir.listFiles()
                ?.filter { it.isFile && !it.name.endsWith(".part") && !it.name.endsWith(".ytdl") }
                ?.maxByOrNull { it.lastModified() }

            if (downloadedFile == null || !downloadedFile.exists()) {
                statusText = "Error: No output file produced"
                NotificationHelper.showDone(context, notifTitle, statusText)
                return false
            }

            var filesToPublish = listOf(downloadedFile)
            var finalMsg = tr.doneSaved
            if (item.smartSplit) {
                val sizeMb = downloadedFile.length() / (1024.0 * 1024.0)
                if (sizeMb > item.splitLimitMb) {
                    statusText = tr.splittingStatus
                    val parts = withContext(Dispatchers.IO) {
                        splitFileLossless(context, downloadedFile, workDir, sizeMb, item.splitLimitMb)
                    }
                    if (parts.size > 1) {
                        filesToPublish = parts
                        finalMsg = String.format(tr.splitDone, parts.size)
                    } else {
                        finalMsg = tr.splitFailed
                    }
                }
            }

            var firstSavedTarget: String? = null
            var firstSavedName = downloadedFile.name
            var firstSavedSizeMb = downloadedFile.length() / (1024.0 * 1024.0)

            withContext(Dispatchers.IO) {
                filesToPublish.forEachIndexed { idx, srcFile ->
                    val savedUriOrPath = saveFileToPublicDownloads(context, srcFile)
                    if (idx == 0 && savedUriOrPath != null) {
                        firstSavedTarget = savedUriOrPath
                        firstSavedName = srcFile.name
                        firstSavedSizeMb = srcFile.length() / (1024.0 * 1024.0)
                    }
                }
                workDir.deleteRecursively()
            }

            stats = stats.copy(progress = 1f, percentText = "100%")
            statusText = finalMsg
            lastSavedTarget = firstSavedTarget

            if (firstSavedTarget != null) {
                val nowStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
                val modeStr = if (item.isAudioMp3) "MP3 ${item.mp3Bitrate}k" else item.resolution
                val entry = HistoryItem(
                    id = UUID.randomUUID().toString(),
                    date = nowStr,
                    filename = firstSavedName,
                    filePath = firstSavedTarget!!,
                    modeLabel = modeStr,
                    sizeMb = firstSavedSizeMb
                )
                saveHistory(listOf(entry) + historyItems)
            }
            NotificationHelper.showDone(context, notifTitle, finalMsg)
            true
        } catch (e: Exception) {
            workDir.deleteRecursively()
            val wasCanceled = activeProcessId == null
            statusText = if (wasCanceled) tr.canceled else "Error: ${e.localizedMessage}"
            logLine = e.message ?: ""
            NotificationHelper.showDone(context, notifTitle, statusText)
            false
        } finally {
            activeProcessId = null
        }
    }

    LaunchedEffect(Unit) {
        launch {
            val upd = withContext(Dispatchers.IO) { checkGitHubAppUpdate("2.0") }
            if (upd != null) availableUpdate = upd
        }
        launch {
            isUpdatingEngine = true
            statusText = tr.updatingEngine
            try {
                val res = withContext(Dispatchers.IO) {
                    YoutubeDL.getInstance().updateYoutubeDL(context, YoutubeDL.UpdateChannel.STABLE)
                }
                if (statusText == tr.updatingEngine) {
                    statusText = if (res == YoutubeDL.UpdateStatus.DONE) tr.engineUpdated else tr.ready
                }
            } catch (_: Exception) {
                if (statusText == tr.updatingEngine) statusText = tr.ready
            } finally {
                isUpdatingEngine = false
            }
        }
    }

    LaunchedEffect(incomingUrl) {
        if (incomingUrl.isNotBlank()) {
            url = incomingUrl
            currentTab = 0
            onIncomingConsumed()
            fetchInfo(incomingUrl)
        }
    }

    availableUpdate?.let { (latestTag, downloadUrl) ->
        AlertDialog(
            onDismissRequest = { availableUpdate = null },
            containerColor = pal.card,
            titleContentColor = pal.textPrimary,
            textContentColor = pal.textMuted,
            title = { Text(tr.updateAvailableTitle, fontWeight = FontWeight.Bold) },
            text = { Text(String.format(tr.updateAvailableBody, latestTag)) },
            confirmButton = {
                Button(
                    onClick = {
                        availableUpdate = null
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(downloadUrl)))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentViolet)
                ) { Text(tr.downloadUpdateBtn) }
            },
            dismissButton = {
                TextButton(onClick = { availableUpdate = null }) {
                    Text(tr.laterBtn, color = pal.textMuted)
                }
            }
        )
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Scaffold(
            containerColor = pal.bg,
            bottomBar = {
                NavigationBar(containerColor = pal.card) {
                    NavigationBarItem(
                        selected = currentTab == 0,
                        onClick = { currentTab = 0 },
                        icon = { Icon(Icons.Default.Download, contentDescription = null) },
                        label = { Text(tr.tabStudio, fontSize = 11.sp) }
                    )
                    NavigationBarItem(
                        selected = currentTab == 1,
                        onClick = { currentTab = 1 },
                        icon = { Icon(Icons.Default.QueueMusic, contentDescription = null) },
                        label = { Text("${tr.tabQueue} (${taskQueue.size})", fontSize = 11.sp) }
                    )
                    NavigationBarItem(
                        selected = currentTab == 2,
                        onClick = { currentTab = 2 },
                        icon = { Icon(Icons.Default.History, contentDescription = null) },
                        label = { Text(tr.tabHistory, fontSize = 11.sp) }
                    )
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("YT Clip Studio", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = pal.textPrimary)
                        Text(tr.appSubtitle, fontSize = 11.sp, color = pal.textMuted)
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onToggleTheme, modifier = Modifier.size(34.dp)) {
                            Icon(
                                if (darkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = null,
                                tint = pal.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        AppLang.entries.forEach { item ->
                            val active = item == lang
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (active) AccentViolet else pal.card)
                                    .border(1.dp, if (active) AccentViolet else pal.border, RoundedCornerShape(8.dp))
                                    .clickable {
                                        lang = item
                                        prefs.edit().putString("lang", item.code).apply()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    item.label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) Color.White else pal.textMuted
                                )
                            }
                        }
                    }
                }

                when (currentTab) {
                    0 -> {
                        // URL Card
                        SectionCard(pal) {
                            OutlinedTextField(
                                value = url,
                                onValueChange = { newVal ->
                                    url = newVal
                                    if (newVal.trim().startsWith("http") && newVal.trim().length > 12) {
                                        fetchInfo(newVal)
                                    }
                                },
                                placeholder = { Text(tr.urlHint, color = pal.textMuted, fontSize = 12.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        val clip = cm.primaryClip?.getItemAt(0)?.text?.toString()?.trim().orEmpty()
                                        if (clip.isNotBlank()) {
                                            url = clip
                                            fetchInfo(clip)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.ContentPaste, null, Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(tr.paste, fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = {
                                        url = ""
                                        videoTitle = ""
                                        videoUploader = ""
                                        videoDuration = 0f
                                        outputName = ""
                                        statusText = tr.ready
                                    },
                                    modifier = Modifier.weight(0.8f)
                                ) { Text(tr.clear, fontSize = 12.sp) }
                                Button(
                                    onClick = { if (url.isBlank()) statusText = tr.noUrlError else fetchInfo(url) },
                                    enabled = !isFetching,
                                    colors = ButtonDefaults.buttonColors(containerColor = AccentViolet),
                                    modifier = Modifier.weight(1f)
                                ) { Text(if (isFetching) "..." else tr.fetchInfo, fontSize = 12.sp) }
                            }

                            if (videoTitle.isNotBlank()) {
                                val durText = if (videoDuration > 0f) formatSeconds(videoDuration.toInt()) else "--:--"
                                Text(
                                    "$videoTitle  •  $videoUploader  •  $durText",
                                    color = AccentGreen,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedTextField(
                                value = outputName,
                                onValueChange = { outputName = it },
                                label = { Text(tr.filenameLabel, fontSize = 11.sp) },
                                placeholder = { Text(tr.filenameHint, fontSize = 12.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Format & Resolution / Bitrate Card
                        SectionCard(pal) {
                            Text(tr.formatTitle, color = pal.textMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PillButton(tr.videoMp4, !isAudioMp3, pal, Modifier.weight(1f)) { isAudioMp3 = false }
                                PillButton(tr.audioMp3, isAudioMp3, pal, Modifier.weight(1f)) { isAudioMp3 = true }
                            }

                            if (!isAudioMp3) {
                                Text(tr.qualityTitle, color = pal.textMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("360p", "480p", "720p", "1080p", "BEST").forEach { res ->
                                        PillButton(if (res == "BEST") tr.best else res, selectedRes == res, pal, Modifier.weight(1f)) {
                                            selectedRes = res
                                        }
                                    }
                                }
                            } else {
                                Text(tr.bitrateTitle, color = pal.textMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("128", "192", "320").forEach { br ->
                                        PillButton("${br}k", mp3Bitrate == br, pal, Modifier.weight(1f)) {
                                            mp3Bitrate = br
                                            prefs.edit().putString("mp3_bitrate", br).apply()
                                        }
                                    }
                                }
                            }
                        }

                        // Clipping Card (Locked during Fetching or Audio MP3)
                        val clipLocked = isAudioMp3 || isFetching
                        SectionCard(pal, modifier = Modifier.alpha(if (clipLocked) 0.42f else 1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tr.clipTitle, color = pal.textMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (!fullVideo && !isAudioMp3 && endSec > startSec) {
                                        Text(
                                            "${tr.clipLenLabel}: ${formatSeconds(endSec - startSec)}",
                                            color = AccentViolet,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    FilterChip(
                                        selected = fullVideo,
                                        onClick = { if (!clipLocked) fullVideo = !fullVideo },
                                        enabled = !clipLocked,
                                        label = { Text(tr.fullVideo, fontSize = 11.sp) }
                                    )
                                }
                            }

                            val maxDur = if (videoDuration > 1f) videoDuration else 60f
                            RangeSlider(
                                value = startSec.toFloat().coerceIn(0f, maxDur)..endSec.toFloat().coerceIn(0f, maxDur),
                                onValueChange = { r ->
                                    if (!clipLocked) {
                                        fullVideo = false
                                        syncTimes(r.start.toInt(), r.endInclusive.toInt())
                                    }
                                },
                                valueRange = 0f..maxDur,
                                enabled = !clipLocked
                            )

                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedTextField(
                                        value = startText,
                                        onValueChange = { txt ->
                                            startText = txt
                                            parseTimeToSeconds(txt)?.let { s ->
                                                fullVideo = false
                                                startSec = s
                                            }
                                        },
                                        enabled = !clipLocked,
                                        singleLine = true,
                                        label = { Text(tr.startLabel, fontSize = 10.sp) }
                                    )
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        OutlinedButton(
                                            onClick = { fullVideo = false; syncTimes(startSec - 5, endSec) },
                                            enabled = !clipLocked,
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(0.dp)
                                        ) { Text("-5s", fontSize = 11.sp) }
                                        OutlinedButton(
                                            onClick = { fullVideo = false; syncTimes(startSec + 5, endSec) },
                                            enabled = !clipLocked,
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(0.dp)
                                        ) { Text("+5s", fontSize = 11.sp) }
                                    }
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedTextField(
                                        value = endText,
                                        onValueChange = { txt ->
                                            endText = txt
                                            parseTimeToSeconds(txt)?.let { e ->
                                                fullVideo = false
                                                endSec = e
                                            }
                                        },
                                        enabled = !clipLocked,
                                        singleLine = true,
                                        label = { Text(tr.endLabel, fontSize = 10.sp) }
                                    )
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        OutlinedButton(
                                            onClick = { fullVideo = false; syncTimes(startSec, endSec - 5) },
                                            enabled = !clipLocked,
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(0.dp)
                                        ) { Text("-5s", fontSize = 11.sp) }
                                        OutlinedButton(
                                            onClick = { fullVideo = false; syncTimes(startSec, endSec + 5) },
                                            enabled = !clipLocked,
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(0.dp)
                                        ) { Text("+5s", fontSize = 11.sp) }
                                    }
                                }
                            }
                        }

                        // Smart Split Card
                        SectionCard(pal) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Checkbox(
                                        checked = smartSplitEnabled,
                                        onCheckedChange = {
                                            smartSplitEnabled = it
                                            prefs.edit().putBoolean("smart_split", it).apply()
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = AccentViolet)
                                    )
                                    Text(tr.smartSplitLabel, color = pal.textPrimary, fontSize = 13.sp)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedTextField(
                                        value = splitLimitMbText,
                                        onValueChange = { v ->
                                            if (v.all { it.isDigit() } && v.length <= 4) {
                                                splitLimitMbText = v
                                                prefs.edit().putString("split_mb", v).apply()
                                            }
                                        },
                                        singleLine = true,
                                        enabled = smartSplitEnabled,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.width(72.dp)
                                    )
                                    Text(tr.mbUnit, color = pal.textMuted, fontSize = 12.sp)
                                }
                            }
                        }

                        // Action Buttons + Detailed Download Progress Card (ALWAYS VISIBLE)
                        SectionCard(pal) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val cleanUrl = url.trim()
                                        if (cleanUrl.isBlank()) {
                                            statusText = tr.noUrlError
                                            return@Button
                                        }
                                        if (!isAudioMp3 && !fullVideo) {
                                            val ps = parseTimeToSeconds(startText)
                                            val pe = parseTimeToSeconds(endText)
                                            if (ps == null || pe == null || pe <= ps) {
                                                statusText = tr.badTimeError
                                                return@Button
                                            }
                                            startSec = ps
                                            endSec = pe
                                        }
                                        val item = QueueItem(
                                            id = UUID.randomUUID().toString(),
                                            url = cleanUrl,
                                            title = videoTitle.ifBlank { cleanUrl },
                                            isAudioMp3 = isAudioMp3,
                                            resolution = selectedRes,
                                            mp3Bitrate = mp3Bitrate,
                                            fullVideo = fullVideo,
                                            startSec = startSec,
                                            endSec = endSec,
                                            outputName = outputName.trim(),
                                            smartSplit = smartSplitEnabled,
                                            splitLimitMb = splitLimitMbText.toDoubleOrNull()?.takeIf { it > 0 } ?: 45.0
                                        )
                                        isDownloading = true
                                        scope.launch {
                                            runSingleDownload(item)
                                            isDownloading = false
                                        }
                                    },
                                    enabled = !isDownloading && !isFetching && !isUpdatingEngine,
                                    colors = ButtonDefaults.buttonColors(containerColor = AccentViolet),
                                    modifier = Modifier.weight(1.2f).height(48.dp)
                                ) {
                                    Icon(Icons.Default.Download, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(tr.downloadBtn, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }

                                OutlinedButton(
                                    onClick = {
                                        val cleanUrl = url.trim()
                                        if (cleanUrl.isBlank()) {
                                            statusText = tr.noUrlError
                                            return@OutlinedButton
                                        }
                                        taskQueue.add(
                                            QueueItem(
                                                id = UUID.randomUUID().toString(),
                                                url = cleanUrl,
                                                title = videoTitle.ifBlank { cleanUrl },
                                                isAudioMp3 = isAudioMp3,
                                                resolution = selectedRes,
                                                mp3Bitrate = mp3Bitrate,
                                                fullVideo = fullVideo,
                                                startSec = startSec,
                                                endSec = endSec,
                                                outputName = outputName.trim(),
                                                smartSplit = smartSplitEnabled,
                                                splitLimitMb = splitLimitMbText.toDoubleOrNull()?.takeIf { it > 0 } ?: 45.0
                                            )
                                        )
                                        statusText = tr.addedToQueue
                                    },
                                    enabled = !isFetching,
                                    modifier = Modifier.weight(0.9f).height(48.dp)
                                ) { Text(tr.addQueueBtn, fontSize = 12.sp) }
                            }

                            if (isDownloading) {
                                OutlinedButton(
                                    onClick = {
                                        activeProcessId?.let { YoutubeDL.getInstance().destroyProcessById(it) }
                                        activeProcessId = null
                                        statusText = tr.canceled
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(tr.cancelBtn, color = AccentRed) }
                            }

                            HorizontalDivider(color = pal.border)

                            // Always-visible Progress & Speed Telemetry Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (isDownloading) AccentViolet else AccentGreen)
                                    )
                                    Text(tr.progressTitle, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = pal.textPrimary)
                                }
                                Text(
                                    stats.percentText,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AccentViolet
                                )
                            }

                            LinearProgressIndicator(
                                progress = { stats.progress },
                                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
                                color = AccentViolet,
                                trackColor = pal.border
                            )

                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                MetricChip(tr.speedLabel, stats.speedText, pal, Modifier.weight(1f))
                                Spacer(Modifier.width(6.dp))
                                MetricChip(tr.etaLabel, stats.etaText, pal, Modifier.weight(1f))
                                Spacer(Modifier.width(6.dp))
                                MetricChip(tr.sizeLabel, stats.sizeText, pal, Modifier.weight(1f))
                            }

                            if (statusText.isNotBlank()) {
                                Text(statusText, color = AccentGreen, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                            if (logLine.isNotBlank()) {
                                Text(logLine, color = pal.textMuted, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }

                            lastSavedTarget?.let { target ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { openMediaTarget(context, target) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.PlayArrow, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(tr.openBtn, fontSize = 12.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { shareMediaTarget(context, target) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Share, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(tr.shareBtn, fontSize = 12.sp)
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                isUpdatingEngine = true
                                statusText = tr.updatingEngine
                                scope.launch {
                                    try {
                                        val res = withContext(Dispatchers.IO) {
                                            YoutubeDL.getInstance().updateYoutubeDL(context, YoutubeDL.UpdateChannel.STABLE)
                                        }
                                        statusText = if (res == YoutubeDL.UpdateStatus.DONE) tr.engineUpdated else tr.engineUpToDate
                                    } catch (e: Exception) {
                                        statusText = "Update error: ${e.localizedMessage}"
                                    } finally {
                                        isUpdatingEngine = false
                                    }
                                }
                            },
                            enabled = !isUpdatingEngine && !isDownloading,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.SystemUpdate, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr.updateEngine, fontSize = 12.sp)
                        }
                    }

                    1 -> {
                        // Queue Tab
                        SectionCard(pal) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        if (taskQueue.isEmpty() || isDownloading) return@Button
                                        isDownloading = true
                                        scope.launch {
                                            while (taskQueue.isNotEmpty()) {
                                                val next = taskQueue.removeAt(0)
                                                val ok = runSingleDownload(next)
                                                if (!ok && activeProcessId == null) break
                                            }
                                            isDownloading = false
                                        }
                                    },
                                    enabled = taskQueue.isNotEmpty() && !isDownloading && !isUpdatingEngine,
                                    colors = ButtonDefaults.buttonColors(containerColor = AccentViolet),
                                    modifier = Modifier.weight(1f)
                                ) { Text(tr.startQueueBtn, fontSize = 12.sp) }

                                OutlinedButton(
                                    onClick = { taskQueue.clear() },
                                    enabled = taskQueue.isNotEmpty() && !isDownloading
                                ) { Text(tr.clearQueueBtn, fontSize = 12.sp) }
                            }

                            if (taskQueue.isEmpty()) {
                                Text(tr.emptyQueue, color = pal.textMuted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 12.dp))
                            } else {
                                taskQueue.forEachIndexed { idx, item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(pal.bg)
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                "${idx + 1}. ${item.title}",
                                                color = pal.textPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val tag = if (item.isAudioMp3) "MP3 ${item.mp3Bitrate}k" else item.resolution
                                            val clip = if (item.fullVideo || item.isAudioMp3) tr.fullVideo else "${formatSeconds(item.startSec)}-${formatSeconds(item.endSec)}"
                                            Text("$tag  •  $clip", color = pal.textMuted, fontSize = 11.sp)
                                        }
                                        IconButton(onClick = { taskQueue.removeAt(idx) }) {
                                            Icon(Icons.Default.Delete, null, tint = AccentRed, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        // History Tab
                        SectionCard(pal) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = historyQuery,
                                    onValueChange = { historyQuery = it },
                                    placeholder = { Text(tr.searchHistoryHint, fontSize = 12.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(onClick = { saveHistory(emptyList()) }) {
                                    Text(tr.clearHistoryBtn, fontSize = 11.sp, color = AccentRed)
                                }
                            }

                            val filtered = historyItems.filter {
                                historyQuery.isBlank() || it.filename.contains(historyQuery, ignoreCase = true)
                            }
                            if (filtered.isEmpty()) {
                                Text(tr.emptyHistory, color = pal.textMuted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 12.dp))
                            } else {
                                filtered.forEach { entry ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(pal.bg)
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(entry.filename, color = pal.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${entry.date}  •  ${entry.modeLabel}  •  %.1f MB".format(Locale.US, entry.sizeMb),
                                            color = pal.textMuted,
                                            fontSize = 11.sp
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TextButton(onClick = { openMediaTarget(context, entry.filePath) }) {
                                                Text(tr.openBtn, fontSize = 12.sp)
                                            }
                                            TextButton(onClick = { shareMediaTarget(context, entry.filePath) }) {
                                                Text(tr.shareBtn, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    tr.aboutFooter,
                    color = pal.textMuted,
                    fontSize = 11.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun MetricChip(label: String, value: String, pal: AppPalette, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(pal.bg)
            .border(1.dp, pal.border, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, fontSize = 10.sp, color = pal.textMuted)
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = pal.textPrimary, maxLines = 1)
    }
}

@Composable
private fun SectionCard(
    pal: AppPalette,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(pal.card)
            .border(1.dp, pal.border, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
private fun PillButton(
    label: String,
    selected: Boolean,
    pal: AppPalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) AccentViolet else pal.bg)
            .border(1.dp, if (selected) AccentViolet else pal.border, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 6.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else pal.textMuted,
            maxLines = 1
        )
    }
}

private fun saveFileToPublicDownloads(context: Context, sourceFile: File): String? {
    return try {
        val ext = sourceFile.extension.lowercase(Locale.US)
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, sourceFile.name)
                put(MediaStore.Downloads.MIME_TYPE, mime)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/YTClipStudio")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { inp -> inp.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri.toString()
        } else {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "YTClipStudio"
            ).apply { mkdirs() }
            val dest = File(dir, sourceFile.name)
            sourceFile.copyTo(dest, overwrite = true)
            MediaScannerConnection.scanFile(context, arrayOf(dest.absolutePath), null, null)
            dest.absolutePath
        }
    } catch (_: Exception) {
        null
    }
}

private fun resolveTargetUri(context: Context, target: String): Pair<Uri, String>? {
    return try {
        if (target.startsWith("content://")) {
            val uri = Uri.parse(target)
            val mime = context.contentResolver.getType(uri) ?: "*/*"
            uri to mime
        } else {
            val file = File(target)
            if (!file.exists()) return null
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val ext = file.extension.lowercase(Locale.US)
            val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
            uri to mime
        }
    } catch (_: Exception) {
        null
    }
}

private fun openMediaTarget(context: Context, target: String) {
    runCatching {
        val (uri, mime) = resolveTargetUri(context, target) ?: return
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }
}

private fun shareMediaTarget(context: Context, target: String) {
    runCatching {
        val (uri, mime) = resolveTargetUri(context, target) ?: return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "YT Clip Studio"))
    }
}

private fun findFfmpegBinary(context: Context): File? {
    val candidates = listOf(
        File(context.applicationInfo.nativeLibraryDir, "libffmpeg.so"),
        File(context.noBackupFilesDir, "youtubedl-android/ffmpeg/usr/bin/ffmpeg"),
        File(context.filesDir, "youtubedl-android/ffmpeg/usr/bin/ffmpeg")
    )
    return candidates.firstOrNull { it.exists() && it.canExecute() }
        ?: candidates.firstOrNull { it.exists() }
}

private fun splitFileLossless(
    context: Context,
    inputFile: File,
    outDir: File,
    sizeMb: Double,
    limitMb: Double
): List<File> {
    val ffmpegBin = findFfmpegBinary(context) ?: return emptyList()
    val durSec = try {
        val retriever = MediaMetadataRetriever()
        retriever.setDataSource(inputFile.absolutePath)
        val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        retriever.release()
        ms / 1000.0
    } catch (_: Exception) {
        0.0
    }
    if (durSec <= 1.0) return emptyList()

    val numParts = ceil(sizeMb / limitMb).toInt().coerceAtLeast(2)
    val partDur = (durSec / numParts).coerceAtLeast(1.0)
    val baseName = inputFile.nameWithoutExtension
    val ext = inputFile.extension.ifBlank { "mp4" }
    val pattern = File(outDir, "${baseName}_part%03d.$ext").absolutePath

    val pb = ProcessBuilder(
        ffmpegBin.absolutePath,
        "-y",
        "-i", inputFile.absolutePath,
        "-c", "copy",
        "-map", "0",
        "-f", "segment",
        "-segment_time", "%.2f".format(Locale.US, partDur),
        "-reset_timestamps", "1",
        pattern
    )
    val libPaths = listOf(
        context.applicationInfo.nativeLibraryDir,
        File(context.noBackupFilesDir, "youtubedl-android/ffmpeg/usr/lib").absolutePath,
        File(context.filesDir, "youtubedl-android/ffmpeg/usr/lib").absolutePath
    ).joinToString(":")
    pb.environment()["LD_LIBRARY_PATH"] = libPaths
    pb.redirectErrorStream(true)

    val proc = pb.start()
    proc.inputStream.bufferedReader().readText()
    if (proc.waitFor() != 0) return emptyList()

    val parts = outDir.listFiles { f ->
        f.isFile && f.name.startsWith("${baseName}_part") && f.name.endsWith(".$ext")
    }?.sortedBy { it.name }.orEmpty()

    if (parts.size > 1) inputFile.delete()
    return parts
}

private fun checkGitHubAppUpdate(currentVersion: String): Pair<String, String>? {
    return try {
        val conn = (URL("https://api.github.com/repos/assalfares/YT-Clip-Studio-Android/releases/latest")
            .openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6000
            readTimeout = 6000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "YT-Clip-Studio-Android")
        }
        if (conn.responseCode != 200) return null
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        val json = JSONObject(body)
        val tag = json.optString("tag_name", "").trim()
        if (tag.isBlank() || !isNewerVersion(tag, currentVersion)) return null

        val assets = json.optJSONArray("assets")
        var apkUrl = ""
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val item = assets.optJSONObject(i) ?: continue
                val dl = item.optString("browser_download_url", "")
                if (dl.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = dl
                    break
                }
            }
        }
        val targetUrl = apkUrl.ifBlank { json.optString("html_url", "") }
        if (targetUrl.isBlank()) null else (tag to targetUrl)
    } catch (_: Exception) {
        null
    }
}

private fun isNewerVersion(remote: String, local: String): Boolean {
    val rParts = remote.removePrefix("v").removePrefix("V").split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
    val lParts = local.removePrefix("v").removePrefix("V").split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
    val len = maxOf(rParts.size, lParts.size)
    for (i in 0 until len) {
        val r = rParts.getOrElse(i) { 0 }
        val l = lParts.getOrElse(i) { 0 }
        if (r > l) return true
        if (r < l) return false
    }
    return false
}
