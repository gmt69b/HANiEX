package com.yenaly.han1meviewer.extensions

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.ResponseBody.Companion.asResponseBody
import okio.Buffer
import okio.ForwardingSource
import okio.buffer

/** Tap layouts from Mihon, as a 3x3 grid read row by row: P = back, N = forward, M = menu. */
internal val TAP_LAYOUTS = listOf(
    "L shape" to "PPPPMNNNN",
    "Kindle" to "MMMPNNPNN",
    "Edge" to "NMNNMNNPN",
    "Left / right" to "PMNPMNPMN",
    "Off" to "MMMMMMMMM",
)
private val INVERTS = listOf("None", "Horizontal", "Vertical", "Both")
private val BACKGROUNDS = listOf("Black" to Color.Black, "Gray" to Color(0xFF202125), "White" to Color.White)

internal class ReaderPrefs(context: Context) {
    private val store = context.getSharedPreferences("extension_reader", Context.MODE_PRIVATE)

    private fun int(key: String, default: Int) = object {
        val state = mutableIntStateOf(store.getInt(key, default))
    }.state

    private val tapState = int("tap", 0)
    private val invertState = int("invert", 0)
    private val paddingState = int("padding", 0)
    private val backgroundState = int("background", 0)
    private val flags = mutableStateMapOf<String, Boolean>()

    var tap: Int
        get() = tapState.intValue.coerceIn(TAP_LAYOUTS.indices)
        set(value) = save("tap", tapState, value)
    var invert: Int
        get() = invertState.intValue
        set(value) = save("invert", invertState, value)
    var padding: Int
        get() = paddingState.intValue
        set(value) = save("padding", paddingState, value)
    var background: Int
        get() = backgroundState.intValue
        set(value) = save("background", backgroundState, value)
    val backgroundColor get() = BACKGROUNDS.getOrElse(background) { BACKGROUNDS[0] }.second

    fun flag(key: String, default: Boolean) = flags[key] ?: store.getBoolean(key, default)
    fun setFlag(key: String, value: Boolean) {
        flags[key] = value
        store.edit().putBoolean(key, value).apply()
    }

    private fun save(key: String, state: MutableIntState, value: Int) {
        state.intValue = value
        store.edit().putInt(key, value).apply()
    }

    /** What a tap in the given cell does. */
    fun action(column: Int, row: Int, rtl: Boolean): Char {
        val x = if ((invert == 1 || invert == 3) != rtl) 2 - column else column
        val y = if (invert >= 2) 2 - row else row
        return TAP_LAYOUTS[tap].second[y * 3 + x]
    }
}

@Composable
internal fun TapZonePreview(prefs: ReaderPrefs, rtl: Boolean) {
    Column(Modifier.fillMaxSize()) {
        repeat(3) { row ->
            Row(Modifier.weight(1f)) {
                repeat(3) { column ->
                    val action = prefs.action(column, row, rtl)
                    val color = when (action) {
                        'P' -> Color(0xFFFF9800)
                        'N' -> Color(0xFF4CAF50)
                        else -> Color.Transparent
                    }
                    Box(
                        Modifier.weight(1f).fillMaxHeight().background(color.copy(alpha = color.alpha * 0.45f)),
                        Alignment.Center,
                    ) {
                        if (action != 'M') Text(if (action == 'P') "Back" else "Next", color = Color.White)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReaderSettings(prefs: ReaderPrefs) {
    @Composable
    fun choice(title: String, names: List<String>, selected: Int, pick: (Int) -> Unit) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            names.forEachIndexed { index, name ->
                FilterChip(selected = index == selected, onClick = { pick(index) }, label = { Text(name) })
            }
        }
    }

    @Composable
    fun toggle(title: String, key: String, default: Boolean) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f))
            Switch(checked = prefs.flag(key, default), onCheckedChange = { prefs.setFlag(key, it) })
        }
    }

    Column {
        Text("Webtoon reader", style = MaterialTheme.typography.titleMedium)
        choice("Tap zones", TAP_LAYOUTS.map { it.first }, prefs.tap) { prefs.tap = it }
        choice("Invert tap zones", INVERTS, prefs.invert) { prefs.invert = it }
        choice("Background", BACKGROUNDS.map { it.first }, prefs.background) { prefs.background = it }
        Text("Side padding: ${prefs.padding}%", style = MaterialTheme.typography.titleSmall)
        @Suppress("DEPRECATION")
        Slider(
            value = prefs.padding.toFloat(),
            onValueChange = { prefs.padding = it.roundToInt() },
            valueRange = 0f..25f,
        )
        toggle("Double tap to zoom", "doubleTap", true)
        toggle("Allow zooming out", "zoomOut", true)
        toggle("Show page number", "pageNumber", true)
        toggle("Keep screen on", "keepOn", true)
        toggle("Volume keys scroll", "volume", false)
    }
}

/** Download progress (0..1) of the images being loaded, by address. */
internal object PageProgress {
    private val values = ConcurrentHashMap<String, MutableFloatState>()

    fun of(url: String): MutableFloatState =
        values.getOrPut(url.toHttpUrlOrNull()?.toString() ?: url) { mutableFloatStateOf(0f) }

    val interceptor = Interceptor { chain ->
        val response = chain.proceed(chain.request())
        val body = response.body
        val total = body.contentLength()
        if (total <= 0L) return@Interceptor response
        val state = of(chain.request().url.toString())
        val counted = object : ForwardingSource(body.source()) {
            var done = 0L
            override fun read(sink: Buffer, byteCount: Long): Long {
                val count = super.read(sink, byteCount)
                if (count > 0) {
                    done += count
                    state.floatValue = done.toFloat() / total
                }
                return count
            }
        }
        response.newBuilder().body(counted.buffer().asResponseBody(body.contentType(), total)).build()
    }
}
