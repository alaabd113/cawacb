package com.example.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import android.provider.CalendarContract
import android.widget.Toast
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.*
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun NightObservatory(
    state: CosmosUiState, onObserve: (Observation) -> Unit,
    onSave: (Observation) -> Unit, onClose: () -> Unit
) {
    val context = LocalContext.current
    var cityId by rememberSaveable { mutableStateOf(state.selectedCity.id) }
    val city = CityCatalog.cities.first { it.id == cityId }
    var day by rememberSaveable { mutableIntStateOf(0) }
    var expanded by remember { mutableStateOf(false) }
    var library by rememberSaveable { mutableStateOf(false) }
    val now = rememberSaveable { System.currentTimeMillis() }
    val dates = remember(city, now) {
        fun format(pattern: String) = SimpleDateFormat(pattern, Locale.forLanguageTag("ar")).apply {
            timeZone = TimeZone.getTimeZone(city.tzId)
        }
        val weekday = format("EEE")
        val date = format("d MMM")
        (0..6).map {
            val start = Date(NightPlanner.window(city, now, it).first)
            (if (it == 0) "الليلة" else weekday.format(start)) to date.format(start)
        }
    }
    val shape = RoundedCornerShape(20.dp)
    Box(Modifier.fillMaxSize().testTag("night_planner")
        .background(Brush.verticalGradient(listOf(Color(0xFF101F38), ObsidianDeep, ObsidianVoid)))
        .safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 680.dp).fillMaxSize().padding(horizontal = 18.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 62.dp), verticalAlignment = Alignment.CenterVertically) {
                OrbitMark(Modifier.size(34.dp))
                Spacer(Modifier.width(10.dp))
                Text(if (library) "مواعيد الرصد" else "مرصد الليلة", Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge, color = ChampagneBright)
                TextButton(onClick = { library = !library }, modifier = Modifier.testTag("night_saved")) {
                    Text(if (library) "المخطّط" else "المحفوظة  ${state.savedNights.size}", color = AstralCyanSoft)
                }
                ConsoleIcon(Icons.Rounded.Close, "إغلاق المرصد", "night_close", onClose, round = true)
            }
            HorizontalDivider(color = HairlineLight)
            if (library) {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (state.savedNights.isEmpty()) Text("اختر جرماً ووقتاً في المخطّط واضغط على رمز الحفظ.",
                        color = NebulaSlate, style = MaterialTheme.typography.bodyMedium)
                    state.savedNights.forEach { item ->
                        val spec = SolarCatalog.byId.getValue(item.body)
                        Row(Modifier.fillMaxWidth().clip(shape).background(ObsidianElevated).padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            BodyGlyph(spec, Modifier.size(44.dp))
                            Column(Modifier.weight(1f).testTag("saved_${item.key}").clickable { onObserve(item) }.padding(8.dp)) {
                                Text("${spec.nameAr}  ·  ${item.city.nameAr}", color = ChampagneBright)
                                Text(item.localTime, color = AstralCyanSoft, fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp)
                            }
                            IconButton(onClick = {
                                val draft = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
                                    .putExtra(CalendarContract.Events.TITLE, "رصد ${spec.nameAr} · Cosmos IX")
                                    .putExtra(CalendarContract.Events.EVENT_LOCATION, item.city.nameAr)
                                    .putExtra(CalendarContract.Events.EVENT_TIMEZONE, item.city.tzId)
                                    .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, item.epoch)
                                    .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, item.epoch + 10 * 60_000L)
                                try {
                                    context.startActivity(draft)
                                } catch (_: android.content.ActivityNotFoundException) {
                                    Toast.makeText(context, "لا يوجد تطبيق تقويم متاح", Toast.LENGTH_SHORT).show()
                                }
                            }) {
                                Icon(Icons.Rounded.Event, "فتح الموعد في التقويم", tint = AstralCyanSoft)
                            }
                            IconButton(onClick = { onSave(item) }) {
                                Icon(Icons.Rounded.Bookmark, "إزالة الموعد", tint = ChampagneGold)
                            }
                        }
                    }
                }
            } else {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box {
                            TextButton(onClick = { expanded = true }, modifier = Modifier.testTag("night_city")) {
                                Icon(Icons.Rounded.Place, null, Modifier.size(18.dp), tint = ChampagneGold)
                                Text(city.nameAr, Modifier.padding(horizontal = 5.dp), color = StarlightInk)
                                Icon(Icons.Rounded.ExpandMore, "تغيير المدينة", tint = NebulaSlate)
                            }
                            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                CityCatalog.cities.forEach { option ->
                                    DropdownMenuItem(text = { Text(option.nameAr) }, onClick = {
                                        cityId = option.id
                                        expanded = false
                                    }, modifier = Modifier.testTag("night_city_${option.id}"))
                                }
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Text("بتوقيت المدينة المحلي", color = NebulaSlate, style = MaterialTheme.typography.bodySmall)
                    }
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val dayWidth = maxOf((maxWidth - 24.dp) / 7f, 49.dp * LocalDensity.current.fontScale)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            dates.forEachIndexed { i, (weekday, date) ->
                                val active = day == i
                                Column(Modifier.width(dayWidth).heightIn(min = 56.dp).testTag("night_day_$i")
                                    .consoleKey(RoundedCornerShape(14.dp), if (active) Finish.GOLD else Finish.STEEL,
                                        active = active, onClick = { day = i }).padding(vertical = 6.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(weekday, color = if (active) ObsidianDeep else StarlightInk,
                                        style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Text(date, color = if (active) ObsidianDeep else AstralCyanSoft,
                                        style = MaterialTheme.typography.bodySmall, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                    key(city.id, day) {
                        var tracks by remember { mutableStateOf<List<NightTrack>?>(null) }
                        var failed by remember { mutableStateOf(false) }
                        var retry by remember { mutableIntStateOf(0) }
                        LaunchedEffect(retry) {
                            failed = false
                            try {
                                tracks = withContext(Dispatchers.Default) {
                                    NightPlanner.compute(city, NightPlanner.window(city, now, day))
                                        .sortedByDescending { line -> line.bestAfter(now)?.let { line.points[it].altitude } ?: -90.0 }
                                }
                            } catch (e: kotlinx.coroutines.CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                failed = true
                            }
                        }
                        when {
                            failed -> TextButton(onClick = { retry++ }) { Text("تعذّر حساب السماء. أعد المحاولة") }
                            tracks == null -> LinearProgressIndicator(Modifier.fillMaxWidth(), color = AstralCyan)
                            else -> NightChart(city, checkNotNull(tracks), state.savedNights, now, onObserve, onSave)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NightChart(city: CityLocation, tracks: List<NightTrack>, saved: List<Observation>, now: Long,
                       onObserve: (Observation) -> Unit, onSave: (Observation) -> Unit) {
    var target by rememberSaveable { mutableIntStateOf(0) }
    val track = tracks[target]
    val spec = SolarCatalog.byId.getValue(track.body)
    val upcoming = remember(track, now) { track.bestAfter(now) }
    var sample by rememberSaveable(target) { mutableIntStateOf(upcoming ?: track.best ?: track.highest) }
    val point = track.points[sample]
    val item = Observation(city, track.body, point.epoch)
    val chosen = item in saved
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cellWidth = maxOf((maxWidth - 25.dp) / 6f, 52.dp * LocalDensity.current.fontScale)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            tracks.forEachIndexed { i, line ->
                val body = SolarCatalog.byId.getValue(line.body)
                val shape = RoundedCornerShape(16.dp)
                Column(Modifier.width(cellWidth).testTag("night_body_${line.body.name}")
                    .consoleKey(shape, if (target == i) Finish.INSET else Finish.STEEL,
                        body.accentColor, target == i, onClick = { target = i }).padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    BodyGlyph(body, Modifier.size(32.dp))
                    Text(body.nameAr, color = StarlightInk, style = MaterialTheme.typography.labelMedium)
                    Text(remember(line, city, now) {
                        line.bestAfter(now)?.let { AstrophysicsEngine.formatLocalTime(line.points[it].epoch, city.tzId) } ?: "—"
                    },
                        color = NebulaSlate, fontSize = 11.sp, fontFamily = JetBrainsMonoFontFamily)
                }
            }
        }
    }
    LuxuryGlassPanel(modifier = Modifier.fillMaxWidth(), borderColor = HairlineCyan) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("مسار ${spec.nameAr}", Modifier.weight(1f), color = StarlightInk, style = MaterialTheme.typography.titleMedium)
                Text(item.localTime, fontSize = 12.sp, fontFamily = JetBrainsMonoFontFamily, color = ChampagneGold)
            }
            AltitudeChart(track, city, sample) { sample = it }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("الارتفاع  \u200E${point.altitude.roundToInt()}°", color = AstralCyanSoft)
                Text("الشمس  \u200E${point.sunAltitude.roundToInt()}°", color = ChampagneGold)
            }
        }
    }
    DirectionReadout(point)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(when {
            point.epoch < now -> "وقت سابق · محاكاة"
            point.altitude < 0 -> "تحت الأفق"
            point.sunAltitude > -6 -> "السماء مضيئة"
            !point.suitable -> "قريب من الأفق"
            else -> "ارتفاع مناسب بعد الشفق المدني"
        }, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
            color = if (point.suitable) EmeraldStatus else AccretionGlow)
        (upcoming ?: track.best)?.let { best ->
            TextButton(onClick = { sample = best }, modifier = Modifier.testTag("night_best")) {
                Text(if (upcoming != null) "أعلى فرصة قادمة" else "أعلى نقطة ليلاً", color = ChampagneGold)
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.weight(1f).heightIn(min = 52.dp).testTag("night_observe")
            .consoleKey(material = Finish.GOLD, enabled = point.suitable, onClick = { onObserve(item) }),
            contentAlignment = Alignment.Center) {
            Text("افتح السماء في هذا الموعد", color = ObsidianDeep, fontWeight = FontWeight.Bold)
        }
        ConsoleIcon(if (chosen) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
            if (chosen) "إزالة الموعد" else "حفظ الموعد", "night_bookmark", { onSave(item) },
            active = chosen, enabled = point.suitable || chosen, modifier = Modifier.size(52.dp))
    }
    Text("اسحب على المنحنى لتغيير الوقت كل 10 دقائق. يضيء المسار عندما يبلغ ارتفاع الجرم 10° على الأقل وتكون الشمس 6° أو أكثر تحت الأفق. هذا تقدير هندسي لا يشمل الغيوم أو التلوّث الضوئي.",
        style = MaterialTheme.typography.bodySmall, color = NebulaSlate, modifier = Modifier.padding(bottom = 18.dp))
}

@Composable
private fun DirectionReadout(point: NightSample) {
    val azimuth = point.position.azimuthDeg
    val heading = listOf("الشمال", "الشمال الشرقي", "الشرق", "الجنوب الشرقي",
        "الجنوب", "الجنوب الغربي", "الغرب", "الشمال الغربي")[((azimuth + 360.0) / 45).roundToInt() % 8]
    val moon = remember(point.epoch) { AstrophysicsEngine.computeLunarPhase(point.epoch) }
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension * 0.36f
                drawCircle(HairlineGold, r, style = Stroke(1.dp.toPx()))
                for (i in 0..23) rotate(i * 15f) {
                    val length = if (i % 6 == 0) 5.dp else 2.dp
                    drawLine(if (i == 0) ChampagneGold else NebulaSlate,
                        center - Offset(0f, r), center - Offset(0f, r - length.toPx()), 1.dp.toPx())
                }
                rotate(azimuth.toFloat()) {
                    val needle = Path().apply {
                        moveTo(center.x, center.y - r * 0.86f)
                        lineTo(center.x + r * 0.2f, center.y + r * 0.28f)
                        lineTo(center.x, center.y + r * 0.14f)
                        lineTo(center.x - r * 0.2f, center.y + r * 0.28f)
                        close()
                    }
                    drawPath(needle, AstralCyan)
                }
            }
            Text("N", Modifier.align(Alignment.TopCenter).background(ObsidianDeep),
                fontFamily = SpaceGroteskFontFamily, fontSize = 10.sp, lineHeight = 12.sp, color = ChampagneGold)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("$heading  ·  \u200E${azimuth.roundToInt() % 360}°", color = StarlightInk,
                style = MaterialTheme.typography.titleMedium)
            Text("${moon.phaseNameAr}  ·  إضاءة ${moon.illuminationPercent}%",
                style = MaterialTheme.typography.bodySmall, color = NebulaSlate)
        }
    }
}

@Composable
private fun AltitudeChart(track: NightTrack, city: CityLocation, index: Int, select: (Int) -> Unit) {
    val points = track.points
    val last = points.lastIndex
    val twilight = remember(points) {
        Brush.horizontalGradient(points.map {
            ChampagneGold.copy(alpha = 0.14f * ((it.sunAltitude + 18) / 28).coerceIn(0.0, 1.0).toFloat())
        })
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(Modifier.fillMaxWidth()) {
            Box(Modifier.width(28.dp).height(166.dp)) {
                for (degree in listOf(0, 30, 60, 90)) {
                    val y = 166.dp * ((95 - degree) / 115f) - 7.dp
                    Text("$degree°", Modifier.offset(y = y), fontFamily = JetBrainsMonoFontFamily,
                        color = NebulaSlate, fontSize = 10.sp, lineHeight = 14.sp)
                }
            }
            Canvas(Modifier.weight(1f).height(166.dp).testTag("night_curve")
                .pointerInput(track) { detectTapGestures { select((it.x / size.width * last).roundToInt().coerceIn(0, last)) } }
                .pointerInput(track) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        select((change.position.x / size.width * last).roundToInt().coerceIn(0, last))
                    }
                }) {
                fun x(i: Int) = size.width * i / last
                fun y(deg: Double) = size.height * ((95.0 - deg.coerceAtLeast(-15.0)) / 115.0).toFloat()
                fun xy(i: Int) = Offset(x(i), y(points[i].altitude))
                val fill = Path().apply { moveTo(0f, y(-15.0)) }
                drawRect(twilight)
                for (i in 0..last) {
                    fill.lineTo(x(i), y(points[i].altitude))
                }
                fill.lineTo(size.width, y(-15.0)); fill.close()
                drawPath(fill, Brush.verticalGradient(listOf(AstralCyan.copy(alpha = 0.24f), Color.Transparent)))
                for (a in listOf(0.0, 30.0, 60.0, 90.0)) {
                    drawLine(if (a == 0.0) NebulaSlate else HairlineLight, Offset(0f, y(a)), Offset(size.width, y(a)), 1.dp.toPx())
                }
                for (i in 1..last) {
                    if (points[i].altitude < -15 && points[i-1].altitude < -15) continue
                    drawLine(if (points[i].suitable) AstralCyan else NebulaSlate, xy(i-1), xy(i),
                        if (points[i].suitable) 2.6.dp.toPx() else 1.3.dp.toPx(), cap = StrokeCap.Round)
                }
                drawLine(ChampagneGold.copy(alpha = 0.68f), Offset(x(index), 0f), Offset(x(index), size.height), 1.dp.toPx())
                drawCircle(ChampagneGold.copy(alpha = 0.22f), 11.dp.toPx(), xy(index))
                drawCircle(ChampagneGold, 5.dp.toPx(), xy(index))
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth().padding(start = 28.dp).height(19.dp)) {
            val w = maxWidth
            val cell = 40.dp
            for (i in 0..4) {
                val k = i * last / 4
                val left = (w * (k.toFloat() / last) - cell / 2f).coerceIn(0.dp, maxOf(0.dp, w - cell))
                Text(AstrophysicsEngine.formatLocalTime(points[k].epoch, city.tzId),
                    Modifier.offset(x = left).width(cell), textAlign = TextAlign.Center, maxLines = 1,
                    fontSize = 10.sp, fontFamily = JetBrainsMonoFontFamily, color = NebulaSlate)
            }
        }
    }
}
