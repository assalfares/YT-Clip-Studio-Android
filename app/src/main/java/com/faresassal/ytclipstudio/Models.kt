package com.faresassal.ytclipstudio

import org.json.JSONArray
import org.json.JSONObject

data class QueueItem(
    val id: String,
    val url: String,
    val title: String,
    val isAudioMp3: Boolean,
    val resolution: String,
    val mp3Bitrate: String,
    val fullVideo: Boolean,
    val startSec: Int,
    val endSec: Int,
    val outputName: String,
    val smartSplit: Boolean,
    val splitLimitMb: Double
)

data class HistoryItem(
    val id: String,
    val date: String,
    val filename: String,
    val filePath: String,
    val modeLabel: String,
    val sizeMb: Double
)

data class DownloadStats(
    val progress: Float = 0f,
    val percentText: String = "0%",
    val speedText: String = "--",
    val etaText: String = "--",
    val sizeText: String = "--"
)

fun parseYtdlpProgress(line: String, fallbackPercent: Float): DownloadStats? {
    val pctMatch = Regex("(\\d+(?:\\.\\d+)?)%").find(line)
    val speedMatch = Regex("at\\s+(\\S+/s)").find(line)
    val etaMatch = Regex("ETA\\s+(\\S+)").find(line)
    val sizeMatch = Regex("of\\s+~?(\\S+)").find(line)

    val pctVal = pctMatch?.groupValues?.get(1)?.toFloatOrNull() ?: fallbackPercent
    if (pctMatch == null && speedMatch == null && etaMatch == null) return null

    val clamped = pctVal.coerceIn(0f, 100f)
    return DownloadStats(
        progress = clamped / 100f,
        percentText = "%.1f%%".format(java.util.Locale.US, clamped),
        speedText = speedMatch?.groupValues?.get(1) ?: "--",
        etaText = etaMatch?.groupValues?.get(1) ?: "--",
        sizeText = sizeMatch?.groupValues?.get(1) ?: "--"
    )
}

fun formatSeconds(totalSec: Int): String {
    val s = totalSec.coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return "%02d:%02d:%02d".format(h, m, sec)
}

fun parseTimeToSeconds(text: String): Int? {
    val parts = text.trim().split(":")
    if (parts.size != 3) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    val s = parts[2].toIntOrNull() ?: return null
    if (h < 0 || m !in 0..59 || s !in 0..59) return null
    return h * 3600 + m * 60 + s
}

fun sanitizeFilename(name: String): String {
    val cleaned = name.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim()
    return cleaned.ifBlank { "yt_clip" }.take(80)
}

fun historyListToJson(items: List<HistoryItem>): String {
    val arr = JSONArray()
    items.take(100).forEach { item ->
        arr.put(
            JSONObject().apply {
                put("id", item.id)
                put("date", item.date)
                put("filename", item.filename)
                put("filePath", item.filePath)
                put("modeLabel", item.modeLabel)
                put("sizeMb", item.sizeMb)
            }
        )
    }
    return arr.toString()
}

fun historyListFromJson(raw: String?): List<HistoryItem> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    HistoryItem(
                        id = o.optString("id"),
                        date = o.optString("date"),
                        filename = o.optString("filename"),
                        filePath = o.optString("filePath"),
                        modeLabel = o.optString("modeLabel"),
                        sizeMb = o.optDouble("sizeMb", 0.0)
                    )
                )
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}
