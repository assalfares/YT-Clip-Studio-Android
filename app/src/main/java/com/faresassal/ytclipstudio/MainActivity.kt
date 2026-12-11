package com.faresassal.ytclipstudio

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Bundle
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

private val BgDark = Color(0xFF0A0E1A)
private val CardDark = Color(0xFF131A2C)
private val BorderDark = Color(0xFF232D47)
private val AccentViolet = Color(0xFF7C3AED)
private val AccentGreen = Color(0xFF10B981)
private val TextPrimary = Color(0xFFF1F5F9)
private val TextMuted = Color(0xFF94A3B8)

class MainActivity : ComponentActivity() {
    private var sharedUrlState = mutableStateOf("")

    private val storagePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
            if (ContextCompat.checkSelfPermission(
                    this, Manifest.permission.WRITE_EXTERNAL_STORAGE
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }
        handleShareIntent(intent)

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = AccentViolet,
                    background = BgDark,
                    surface = CardDark,
                    onPrimary = Color.White,
                    onBackground = TextPrimary,
                    onSurface = TextPrimary
                )
            ) {
                YTClipStudioScreen(
                    incomingUrl = sharedUrlState.value,
                    onIncomingConsumed = { sharedUrlState.value = "" }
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
fun YTClipStudioScreen(
    incomingUrl: String,
    onIncomingConsumed: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var lang by remember { mutableStateOf(AppLang.AR) }
    val tr = remember(lang) { getStrings(lang) }

    var url by remember { mutableStateOf("") }
    var isFetching by remember { mutableStateOf(false) }
    var videoTitle by remember { mutableStateOf("") }
    var videoUploader by remember { mutableStateOf("") }
    var videoDuration by remember { mutableFloatStateOf(0f) }

    var isAudioMp3 by remember { mutableStateOf(false) }
    var selectedRes by remember { mutableStateOf("1080p") }
    var fullVideo by remember { mutableStateOf(true) }
    var clipRange by remember { mutableStateOf(0f..60f) }

    var isDownloading by remember { mutableStateOf(false) }
    var activeProcessId by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf("") }
    var logLine by remember { mutableStateOf("") }
    var isUpdatingEngine by remember { mutableStateOf(false) }

    fun fetchInfo(targetUrl: String) {
        val clean = targetUrl.trim()
        if (!clean.startsWith("http://") && !clean.startsWith("https://")) return
        isFetching = true
        statusText = tr.fetching
        scope.launch {
            try {
                val info = withContext(Dispatchers.IO) {
                    val req = YoutubeDLRequest(clean).apply {
                        addOption("--no-playlist")
                    }
                    YoutubeDL.getInstance().getInfo(req)
                }
                videoTitle = info.title ?: "Video"
                videoUploader = info.uploader ?: ""
                val dur = info.duration.toFloat().coerceAtLeast(0f)
                videoDuration = dur
                if (dur > 0f) {
                    clipRange = 0f..dur
                }
                statusText = tr.ready
            } catch (e: Exception) {
                statusText = "${tr.fetchError}: ${e.localizedMessage ?: ""}"
            } finally {
                isFetching = false
            }
        }
    }

    LaunchedEffect(incomingUrl) {
        if (incomingUrl.isNotBlank()) {
            url = incomingUrl
            onIncomingConsumed()
            fetchInfo(incomingUrl)
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BgDark)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "YT Clip Studio",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = tr.appSubtitle,
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppLang.entries.forEach { item ->
                        val active = item == lang
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) AccentViolet else CardDark)
                                .border(1.dp, if (active) AccentViolet else BorderDark, RoundedCornerShape(8.dp))
                                .clickable { lang = item }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = item.label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) Color.White else TextMuted
                            )
                        }
                    }
                }
            }

            SectionCard {
                OutlinedTextField(
                    value = url,
                    onValueChange = { newVal ->
                        url = newVal
                        if (newVal.trim().startsWith("http") && newVal.trim().length > 12) {
                            fetchInfo(newVal)
                        }
                    },
                    placeholder = { Text(tr.urlHint, color = TextMuted, fontSize = 13.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentViolet,
                        unfocusedBorderColor = BorderDark,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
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
                        Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr.paste, fontSize = 13.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            url = ""
                            videoTitle = ""
                            videoUploader = ""
                            videoDuration = 0f
                            statusText = tr.ready
                        },
                        modifier = Modifier.weight(0.8f)
                    ) {
                        Text(tr.clear, fontSize = 13.sp)
                    }

                    Button(
                        onClick = {
                            if (url.isBlank()) statusText = tr.noUrlError else fetchInfo(url)
                        },
                        enabled = !isFetching,
                        colors = ButtonDefaults.buttonColors(containerColor = AccentViolet),
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Text(if (isFetching) "..." else tr.fetchInfo, fontSize = 13.sp)
                    }
                }

                if (videoTitle.isNotBlank()) {
                    val durText = if (videoDuration > 0f) formatSeconds(videoDuration.toInt()) else "--:--"
                    Text(
                        text = "$videoTitle  •  $videoUploader  •  $durText",
                        color = AccentGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            SectionCard {
                Text(tr.formatTitle, color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PillButton(
                        label = tr.videoMp4,
                        selected = !isAudioMp3,
                        modifier = Modifier.weight(1f),
                        onClick = { isAudioMp3 = false }
                    )
                    PillButton(
                        label = tr.audioMp3,
                        selected = isAudioMp3,
                        modifier = Modifier.weight(1f),
                        onClick = { isAudioMp3 = true }
                    )
                }

                if (!isAudioMp3) {
                    Text(tr.qualityTitle, color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    val resolutions = listOf("360p", "480p", "720p", "1080p", "BEST")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        resolutions.forEach { res ->
                            PillButton(
                                label = if (res == "BEST") tr.best else res,
                                selected = selectedRes == res,
                                modifier = Modifier.weight(1f),
                                onClick = { selectedRes = res }
                            )
                        }
                    }
                }
            }

            val clipLocked = isAudioMp3 || isFetching
            SectionCard(modifier = Modifier.alpha(if (clipLocked) 0.42f else 1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(tr.clipTitle, color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    FilterChip(
                        selected = fullVideo,
                        onClick = { if (!clipLocked) fullVideo = !fullVideo },
                        enabled = !clipLocked,
                        label = { Text(tr.fullVideo, fontSize = 12.sp) }
                    )
                }

                val maxDur = if (videoDuration > 1f) videoDuration else 60f
                RangeSlider(
                    value = clipRange.start.coerceIn(0f, maxDur)..clipRange.endInclusive.coerceIn(0f, maxDur),
                    onValueChange = { range ->
                        if (!clipLocked) {
                            fullVideo = false
                            clipRange = range
                        }
                    },
                    valueRange = 0f..maxDur,
                    enabled = !clipLocked
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${tr.startLabel}: ${formatSeconds(clipRange.start.toInt())}",
                        color = TextPrimary,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "${tr.endLabel}: ${formatSeconds(clipRange.endInclusive.toInt())}",
                        color = TextPrimary,
                        fontSize = 13.sp
                    )
                }
            }

            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val cleanUrl = url.trim()
                            if (cleanUrl.isBlank()) {
                                statusText = tr.noUrlError
                                return@Button
                            }
                            isDownloading = true
                            progress = 0f
                            statusText = if (isAudioMp3) tr.downloadingAudio else tr.downloadingVideo
                            val pid = UUID.randomUUID().toString()
                            activeProcessId = pid

                            scope.launch {
                                try {
                                    val outDir = File(
                                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                                        "YTClipStudio"
                                    ).apply { mkdirs() }

                                    val req = YoutubeDLRequest(cleanUrl).apply {
                                        addOption("--no-playlist")
                                        addOption("--no-mtime")
                                        addOption("-o", "${outDir.absolutePath}/%(title).80s.%(ext)s")
                                        if (isAudioMp3) {
                                            addOption("-x")
                                            addOption("--audio-format", "mp3")
                                            addOption("--audio-quality", "0")
                                        } else {
                                            val fmt = when (selectedRes) {
                                                "BEST" -> "bestvideo[ext=mp4]+bestaudio[ext=m4a]/best[ext=mp4]/best"
                                                else -> {
                                                    val h = selectedRes.removeSuffix("p")
                                                    "bestvideo[height<=$h][ext=mp4]+bestaudio[ext=m4a]/best[height<=$h][ext=mp4]/best"
                                                }
                                            }
                                            addOption("-f", fmt)
                                            addOption("--merge-output-format", "mp4")
                                            if (!fullVideo && clipRange.endInclusive > clipRange.start) {
                                                val s = formatSeconds(clipRange.start.toInt())
                                                val e = formatSeconds(clipRange.endInclusive.toInt())
                                                addOption("--download-sections", "*$s-$e")
                                                addOption("--force-keyframes-at-cuts")
                                            }
                                        }
                                    }

                                    withContext(Dispatchers.IO) {
                                        YoutubeDL.getInstance().execute(req, pid) { p, _, line ->
                                            if (p >= 0f) progress = (p / 100f).coerceIn(0f, 1f)
                                            logLine = line
                                        }
                                        MediaScannerConnection.scanFile(
                                            context,
                                            arrayOf(outDir.absolutePath),
                                            null,
                                            null
                                        )
                                    }
                                    progress = 1f
                                    statusText = "${tr.doneSaved} Download/YTClipStudio"
                                } catch (e: Exception) {
                                    statusText = if (activeProcessId == null) tr.canceled else "Error: ${e.localizedMessage}"
                                } finally {
                                    isDownloading = false
                                    activeProcessId = null
                                }
                            }
                        },
                        enabled = !isDownloading && !isFetching,
                        colors = ButtonDefaults.buttonColors(containerColor = AccentViolet),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(tr.downloadBtn, fontWeight = FontWeight.Bold)
                    }

                    if (isDownloading) {
                        OutlinedButton(
                            onClick = {
                                activeProcessId?.let { pid ->
                                    YoutubeDL.getInstance().destroyProcessById(pid)
                                }
                                activeProcessId = null
                                statusText = tr.canceled
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(tr.cancelBtn, color = Color(0xFFF87171))
                        }
                    }
                }

                if (isDownloading || progress > 0f) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = AccentViolet,
                        trackColor = BorderDark
                    )
                }

                if (statusText.isNotBlank()) {
                    Text(statusText, color = AccentGreen, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
                if (logLine.isNotBlank()) {
                    Text(logLine, color = TextMuted, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
                Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(tr.updateEngine)
            }

            Text(
                text = tr.aboutFooter,
                color = TextMuted,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 12.dp)
            )
        }
    }
}

@Composable
private fun SectionCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardDark)
            .border(1.dp, BorderDark, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
private fun PillButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) AccentViolet else BgDark)
            .border(1.dp, if (selected) AccentViolet else BorderDark, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else TextMuted,
            maxLines = 1
        )
    }
}

private fun formatSeconds(totalSec: Int): String {
    val s = totalSec.coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return "%02d:%02d:%02d".format(h, m, sec)
}
