package com.example.ui.components

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.Chapter
import com.example.domain.Voyage
import com.example.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun VoyageControls(voyage: Voyage, toggle: () -> Unit, seek: (Int) -> Unit, close: () -> Unit,
                   capture: () -> Unit, saving: Boolean) {
    var time by remember(voyage) { mutableLongStateOf(voyage.position(SystemClock.elapsedRealtime())) }
    LaunchedEffect(voyage) {
        while (voyage.playing && time < Voyage.duration) {
            delay(33)
            time = voyage.position(SystemClock.elapsedRealtime())
        }
    }
    val current = Voyage.chapter(time)
    val finished = time == Voyage.duration
    val phase = Voyage.phase(time)
    BoxWithConstraints(Modifier.fillMaxSize().testTag("voyage_player")) {
        val short = maxHeight < 500.dp
        val cut = when {
            !voyage.playing -> 0f
            current.ordinal > 0 && phase < 0.043f -> 1f - phase / 0.043f
            current != Chapter.KERR && phase > 0.957f -> (phase - 0.957f) / 0.043f
            else -> 0f
        }
        Box(Modifier.fillMaxSize().background(ObsidianVoid.copy(alpha = cut.coerceIn(0f, 1f))))
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically) {
            IconButton(close, Modifier.testTag("voyage_exit").background(ObsidianGlass, CircleShape)) {
                Icon(Icons.Rounded.Close, "العودة للاستكشاف", tint = StarlightInk)
            }
            Spacer(Modifier.width(12.dp))
            Text("COSMOS  IX    /    0${current.ordinal + 1}", color = ChampagneGold,
                fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            IconButton(capture, Modifier.background(ObsidianGlass, CircleShape), enabled = !saving) {
                Icon(Icons.Rounded.CameraAlt, "حفظ اللقطة", tint = ChampagneGold)
            }
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, ObsidianVoid.copy(alpha = 0.93f))))
            .navigationBarsPadding().padding(horizontal = 22.dp, vertical = if (short) 4.dp else 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text(current.title, color = ChampagneBright, style = MaterialTheme.typography.titleLarge)
            if (!short || !voyage.playing) Text(current.caption, style = MaterialTheme.typography.bodyMedium,
                color = StarlightInk, modifier = Modifier.padding(vertical = 6.dp))
            Row(Modifier.widthIn(max = 520.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Chapter.entries.forEach { chapter ->
                    val fill = when {
                        chapter.ordinal < current.ordinal -> 1f
                        chapter == current -> phase
                        else -> 0f
                    }
                    Box(Modifier.weight(1f).height(32.dp).testTag("voyage_chapter_${chapter.ordinal}")
                        .clickable(onClickLabel = chapter.title) { seek(chapter.ordinal) }, contentAlignment = Alignment.Center) {
                        Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(4.dp)).background(HairlineLight)) {
                            Box(Modifier.fillMaxWidth(fill).fillMaxHeight().background(ChampagneGold))
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                IconButton({ seek(current.ordinal - 1) }, enabled = current.ordinal != 0) {
                    Icon(Icons.Rounded.SkipNext, "المحطة السابقة", tint = if (current.ordinal == 0) NebulaSlate else StarlightInk)
                }
                FilledIconButton(toggle, Modifier.size(52.dp).testTag("voyage_play"),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = ChampagneGold)) {
                    Icon(when {
                        finished -> Icons.Rounded.Replay
                        voyage.playing -> Icons.Rounded.Pause
                        else -> Icons.Rounded.PlayArrow
                    }, if (finished) "إعادة الرحلة" else if (voyage.playing) "إيقاف" else "متابعة", tint = ObsidianVoid)
                }
                IconButton({ seek(current.ordinal + 1) }, enabled = current != Chapter.KERR) {
                    Icon(Icons.Rounded.SkipPrevious, "المحطة التالية", tint = if (current == Chapter.KERR) NebulaSlate else StarlightInk)
                }
            }
        }
    }
}
