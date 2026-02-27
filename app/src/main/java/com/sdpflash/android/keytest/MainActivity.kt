package com.sdpflash.android.keytest

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import com.sdpflash.android.keytest.ui.theme.KeyTestTheme

class MainActivity : ComponentActivity() {
    private lateinit var mediaSession: MediaSessionCompat
    private var keyCounts by mutableStateOf(KeyPressCounts())
    private var lastKeyLabel by mutableStateOf("None")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        mediaSession = buildMediaSession()
        setContent {
            KeyTestTheme {
                Scaffold(modifier = Modifier.fillMaxSize(), containerColor = Color.Transparent) { innerPadding ->
                    KeyCounterScreen(
                        counts = keyCounts,
                        lastKeyLabel = lastKeyLabel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        mediaSession.isActive = true
    }

    override fun onStop() {
        mediaSession.isActive = false
        super.onStop()
    }

    override fun onDestroy() {
        mediaSession.release()
        super.onDestroy()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            handleKeyDown(event.keyCode)
        }
        return super.dispatchKeyEvent(event)
    }

    private fun buildMediaSession(): MediaSessionCompat {
        return MediaSessionCompat(this, "KeyTestSession").apply {
            setFlags(
                MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS or
                    MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS
            )
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onMediaButtonEvent(mediaButtonEvent: Intent?): Boolean {
                    val keyEvent = mediaButtonEvent
                        ?.getParcelableExtra<KeyEvent>(Intent.EXTRA_KEY_EVENT)
                    if (keyEvent?.action == KeyEvent.ACTION_DOWN && keyEvent.repeatCount == 0) {
                        handleKeyDown(keyEvent.keyCode)
                    }
                    return true
                }
            })
            setPlaybackState(
                PlaybackStateCompat.Builder()
                    .setActions(
                        PlaybackStateCompat.ACTION_PLAY_PAUSE or
                            PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                            PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                            PlaybackStateCompat.ACTION_STOP
                    )
                    .setState(PlaybackStateCompat.STATE_PAUSED, 0L, 0f)
                    .build()
            )
            isActive = true
        }
    }

    private fun handleKeyDown(keyCode: Int) {
        val label = keyLabelForCode(keyCode) ?: return
        keyCounts = keyCounts.incrementForKey(keyCode)
        lastKeyLabel = label
    }
}

@Composable
private fun KeyCounterScreen(
    counts: KeyPressCounts,
    lastKeyLabel: String,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        KeyCountItem("Volume Up", counts.volumeUp),
        KeyCountItem("Volume Down", counts.volumeDown),
        KeyCountItem("Play/Pause", counts.mediaPlayPause),
        KeyCountItem("Next", counts.mediaNext),
        KeyCountItem("Previous", counts.mediaPrevious),
        KeyCountItem("Stop", counts.mediaStop),
        KeyCountItem("Headset Hook", counts.headsetHook)
    )
    val totalCount = items.sumOf { it.count }
    val glowAlpha by animateFloatAsState(
        targetValue = if (totalCount > 0) 0.18f else 0.08f,
        label = "glow"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF050B10), Color(0xFF0B1D1A), Color(0xFF041013))
                )
            )
    ) {
        ScanlineOverlay(modifier = Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            HeaderSection(glowAlpha = glowAlpha)
            TerminalCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Last Key",
                            color = Color(0xFF86FBD6),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = lastKeyLabel,
                            color = Color(0xFFE8FFF6),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    CountChip(label = "Total", value = totalCount)
                }
            }
            TerminalCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Keypress Counts",
                        color = Color(0xFF86FBD6),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        letterSpacing = 1.2.sp
                    )
                    Divider(color = Color(0xFF1D3A33))
                    items.forEachIndexed { index, item ->
                        MetricRow(item = item)
                        if (index != items.lastIndex) {
                            Divider(color = Color(0xFF132A25), thickness = 0.6.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderSection(glowAlpha: Float) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "KEYPRESS MONITOR",
            color = Color(0xFFE8FFF6),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            fontSize = 24.sp,
            letterSpacing = 3.sp
        )
        Text(
            text = "Foreground session | volume + media buttons",
            color = Color(0xFF6DD2B5),
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            letterSpacing = 1.1.sp
        )
        Box(
            modifier = Modifier
                .height(2.dp)
                .width(120.dp)
                .background(Color(0xFF3CF0C8))
                .alpha(glowAlpha)
        )
    }
}

@Composable
private fun TerminalCard(content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0C1816)),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFF1D3A33), RoundedCornerShape(16.dp))
    ) {
        Box(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
private fun MetricRow(item: KeyCountItem) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = item.label,
            color = Color(0xFFE8FFF6),
            fontFamily = FontFamily.Monospace,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f)
        )
        CountChip(label = "Count", value = item.count)
    }
}

@Composable
private fun CountChip(label: String, value: Int) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xFF112622))
            .border(1.dp, Color(0xFF1D3A33), RoundedCornerShape(999.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = "$label: $value",
            color = Color(0xFF86FBD6),
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun ScanlineOverlay(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val lineSpacing = 6.dp.toPx()
        var y = 0f
        while (y < size.height) {
            drawRect(
                color = Color(0xFF0B1D1A),
                topLeft = androidx.compose.ui.geometry.Offset(0f, y),
                size = androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx()),
                alpha = 0.08f
            )
            y += lineSpacing
        }
    }
}

private fun keyLabelForCode(keyCode: Int): String? {
    return when (keyCode) {
        KeyEvent.KEYCODE_VOLUME_UP -> "Volume Up"
        KeyEvent.KEYCODE_VOLUME_DOWN -> "Volume Down"
        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> "Play/Pause"
        KeyEvent.KEYCODE_MEDIA_NEXT -> "Next"
        KeyEvent.KEYCODE_MEDIA_PREVIOUS -> "Previous"
        KeyEvent.KEYCODE_MEDIA_STOP -> "Stop"
        KeyEvent.KEYCODE_HEADSETHOOK -> "Headset Hook"
        else -> null
    }
}

private data class KeyPressCounts(
    val volumeUp: Int = 0,
    val volumeDown: Int = 0,
    val mediaPlayPause: Int = 0,
    val mediaNext: Int = 0,
    val mediaPrevious: Int = 0,
    val mediaStop: Int = 0,
    val headsetHook: Int = 0
) {
    fun incrementForKey(keyCode: Int): KeyPressCounts {
        return when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> copy(volumeUp = volumeUp + 1)
            KeyEvent.KEYCODE_VOLUME_DOWN -> copy(volumeDown = volumeDown + 1)
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> copy(mediaPlayPause = mediaPlayPause + 1)
            KeyEvent.KEYCODE_MEDIA_NEXT -> copy(mediaNext = mediaNext + 1)
            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> copy(mediaPrevious = mediaPrevious + 1)
            KeyEvent.KEYCODE_MEDIA_STOP -> copy(mediaStop = mediaStop + 1)
            KeyEvent.KEYCODE_HEADSETHOOK -> copy(headsetHook = headsetHook + 1)
            else -> this
        }
    }
}

private data class KeyCountItem(
    val label: String,
    val count: Int
)

@Preview(showBackground = true)
@Composable
private fun KeyCounterPreview() {
    KeyTestTheme {
        KeyCounterScreen(
            counts = KeyPressCounts(volumeUp = 2, volumeDown = 1, mediaPlayPause = 3),
            lastKeyLabel = "Play/Pause"
        )
    }
}