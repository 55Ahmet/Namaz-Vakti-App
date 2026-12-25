package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PrayerDay
import com.example.data.PrayerTimeUtils
import com.example.data.WidgetThemeMode
import com.example.ui.NamazUiState
import com.example.ui.theme.JetBrainsMono
import com.example.widget.NamazWidgetUpdater
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun WidgetStudioScreen(
    uiState: NamazUiState,
    onSelectWidgetTheme: (WidgetThemeMode) -> Unit,
    onChangeWidgetTransparency: (Int) -> Unit,
    onToggleWidgetAutoNight: (Boolean) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings = uiState.settings
    val today = uiState.today
    val next = remember(today, uiState.tomorrow) {
        today?.let { PrayerTimeUtils.computeNextPrayer(it, uiState.tomorrow) }
    }
    val clockText = remember(today, uiState.tomorrow) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    }
    var sliderTransparency by remember(settings.widgetTransparencyPercent) {
        mutableFloatStateOf(settings.widgetTransparencyPercent.toFloat())
    }
    val liveTransparency = sliderTransparency.roundToInt().coerceIn(0, 100)

    val previewTheme = remember(settings.widgetTheme, settings.widgetAutoNightTheme, today) {
        if (!settings.widgetAutoNightTheme || !PrayerTimeUtils.isNightPeriod(today)) {
            settings.widgetTheme
        } else {
            when (settings.widgetTheme) {
                WidgetThemeMode.LIGHT -> WidgetThemeMode.DARK
                WidgetThemeMode.DARK -> WidgetThemeMode.BLACK
                else -> settings.widgetTheme
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .widthIn(max = 600.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Widgets,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Ana Ekran Widget'ları",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        // Live wallpaper backdrop simulating home screen with 2x1 and 4x1 previews
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
        ) {
            Image(
                painter = painterResource(R.drawable.img_hero_twilight),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = "Canlı Önizleme · ${previewTheme.turkishLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )

                // 2x1 Preview
                CompactWidgetPreview(
                    theme = previewTheme,
                    transparencyPercent = liveTransparency,
                    districtName = settings.districtName,
                    nextName = next?.type?.turkishName ?: "Akşam",
                    nextTime = next?.timeText ?: "18:42",
                    countdown = next?.let {
                        PrayerTimeUtils.formatCountdown(
                            (it.targetMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                        )
                    } ?: "02:14:35"
                )

                // 4x1 Preview
                WideWidgetPreview(
                    theme = previewTheme,
                    transparencyPercent = liveTransparency,
                    locationLabel = "${settings.cityName} · ${settings.districtName}",
                    clockText = clockText,
                    today = today,
                    nextName = next?.type?.turkishName ?: "Akşam",
                    countdown = next?.let {
                        PrayerTimeUtils.formatCountdown(
                            (it.targetMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                        )
                    } ?: "02:14:35"
                )

                // 4x2 Preview
                LargeWidgetPreview(
                    theme = previewTheme,
                    transparencyPercent = liveTransparency,
                    locationLabel = "${settings.cityName} · ${settings.districtName}",
                    dateLabel = PrayerTimeUtils.formatWidgetGregorianDate(),
                    clockText = clockText,
                    today = today,
                    nextName = next?.type?.turkishName ?: "Akşam",
                    nextTime = next?.timeText ?: "18:42",
                    countdown = next?.let {
                        PrayerTimeUtils.formatCountdown(
                            (it.targetMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                        )
                    } ?: "02:14:35"
                )
            }
        }

        // Add to Home Screen Pin Buttons (2x1, 4x1, 4x2)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = {
                    val pinned = NamazWidgetUpdater.requestPinWidget(
                        context,
                        NamazWidgetUpdater.WidgetSizeType.COMPACT_2X1
                    )
                    if (!pinned) {
                        onShowMessage("Ana ekranda boş bir alana basılı tutup Widget'lar menüsünden 'Namaz Vakti 2x1' seçebilirsiniz.")
                    }
                },
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("pin_widget_2x1_button")
            ) {
                Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("2x1", maxLines = 1)
            }

            OutlinedButton(
                onClick = {
                    val pinned = NamazWidgetUpdater.requestPinWidget(
                        context,
                        NamazWidgetUpdater.WidgetSizeType.WIDE_4X1
                    )
                    if (!pinned) {
                        onShowMessage("Ana ekranda boş bir alana basılı tutup Widget'lar menüsünden 'Namaz Vakti 4x1' seçebilirsiniz.")
                    }
                },
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("pin_widget_4x1_button")
            ) {
                Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("4x1", maxLines = 1)
            }

            OutlinedButton(
                onClick = {
                    val pinned = NamazWidgetUpdater.requestPinWidget(
                        context,
                        NamazWidgetUpdater.WidgetSizeType.LARGE_4X2
                    )
                    if (!pinned) {
                        onShowMessage("Ana ekranda boş bir alana basılı tutup Widget'lar menüsünden 'Namaz Vakti 4x2' seçebilirsiniz.")
                    }
                },
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("pin_widget_4x2_button")
            ) {
                Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("4x2", maxLines = 1)
            }
        }

        // Widget Theme Picker
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.widget_theme_section),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    WidgetThemeMode.entries.forEach { mode ->
                        val selected = settings.widgetTheme == mode
                        Surface(
                            selected = selected,
                            onClick = { onSelectWidgetTheme(mode) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.secondaryContainer
                            else Color.Transparent,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("widget_theme_${mode.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = mode.turkishLabel,
                                    maxLines = 1,
                                    softWrap = false,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Transparency Slider
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Opacity,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.widget_transparency_title),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "%$liveTransparency",
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Slider(
                    value = sliderTransparency,
                    onValueChange = { sliderTransparency = it },
                    onValueChangeFinished = {
                        onChangeWidgetTransparency(sliderTransparency.roundToInt().coerceIn(0, 100))
                    },
                    valueRange = 0f..100f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("widget_transparency_slider")
                )
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${stringResource(R.string.widget_transparency_opaque)} (%0)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${stringResource(R.string.widget_transparency_clear)} (%100)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.auto_night_title),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = stringResource(R.string.auto_night_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.widgetAutoNightTheme,
                        onCheckedChange = onToggleWidgetAutoNight,
                        modifier = Modifier.testTag("widget_auto_night_switch")
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.widget_preview_hint),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Low-battery & resize info card
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = Icons.Rounded.BatterySaver,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "2x1, 4x1 ve 4x2 widget'ların tümü yatay ve dikey yeniden boyutlandırılabilir. Boyuta göre içerik otomatik uyarlanır ve geri sayım düşük pil tüketimli yerel sistem kronometresi ile çalışır. Telefon yeniden başlatıldığında otomatik güncellenir.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

private data class PreviewPalette(
    val bg: Color,
    val border: Color,
    val primary: Color,
    val secondary: Color,
    val accent: Color,
    val countdown: Color,
    val pill: Color
)

private fun previewPalette(theme: WidgetThemeMode): PreviewPalette = when (theme) {
    WidgetThemeMode.LIGHT -> PreviewPalette(
        bg = Color(0xFFF6F9F7),
        border = Color(0xFFCFDCD7),
        primary = Color(0xFF11211C),
        secondary = Color(0xFF546B64),
        accent = Color(0xFF0B5D4B),
        countdown = Color(0xFF9A7420),
        pill = Color(0x1F0B5D4B)
    )
    WidgetThemeMode.DARK -> PreviewPalette(
        bg = Color(0xFF0F1A17),
        border = Color(0x405ED3B2),
        primary = Color(0xFFF4F8F6),
        secondary = Color(0xFFA4BCB4),
        accent = Color(0xFF5ED3B2),
        countdown = Color(0xFFE8C973),
        pill = Color(0x385ED3B2)
    )
    WidgetThemeMode.BLACK -> PreviewPalette(
        bg = Color(0xFF000000),
        border = Color(0xFF2E3835),
        primary = Color(0xFFFFFFFF),
        secondary = Color(0xFF9CB0A9),
        accent = Color(0xFF5ED3B2),
        countdown = Color(0xFFE8C973),
        pill = Color(0x385ED3B2)
    )
    WidgetThemeMode.TRANSPARENT -> PreviewPalette(
        bg = Color(0xFF000000),
        border = Color(0x80FFFFFF),
        primary = Color(0xFFFFFFFF),
        secondary = Color(0xFFE2ECE8),
        accent = Color(0xFF7CEAD0),
        countdown = Color(0xFFFFE08A),
        pill = Color(0x405ED3B2)
    )
}

@Composable
private fun CompactWidgetPreview(
    theme: WidgetThemeMode,
    transparencyPercent: Int,
    districtName: String,
    nextName: String,
    nextTime: String,
    countdown: String
) {
    val p = previewPalette(theme)
    val bgAlpha = ((100 - transparencyPercent.coerceIn(0, 100)) / 100f)
    Surface(
        color = p.bg.copy(alpha = p.bg.alpha * bgAlpha),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, p.border.copy(alpha = p.border.alpha * bgAlpha)),
        modifier = Modifier.fillMaxWidth(0.68f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(districtName, color = p.secondary, fontSize = 11.5.sp, maxLines = 1)
                Text(nextName, color = p.accent, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                Text(
                    nextTime,
                    color = p.primary,
                    fontFamily = JetBrainsMono,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(38.dp)
                    .background(p.border)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text("Kalan", color = p.secondary, fontSize = 11.5.sp)
                Text(
                    countdown,
                    color = p.countdown,
                    fontFamily = JetBrainsMono,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun WideWidgetPreview(
    theme: WidgetThemeMode,
    transparencyPercent: Int,
    locationLabel: String,
    clockText: String,
    today: PrayerDay?,
    nextName: String,
    countdown: String
) {
    val p = previewPalette(theme)
    val bgAlpha = ((100 - transparencyPercent.coerceIn(0, 100)) / 100f)
    val items = today?.allEntries() ?: listOf(
        com.example.data.PrayerType.IMSAK to "06:42",
        com.example.data.PrayerType.GUNES to "08:16",
        com.example.data.PrayerType.OGLE to "13:07",
        com.example.data.PrayerType.IKINDI to "15:24",
        com.example.data.PrayerType.AKSAM to "17:45",
        com.example.data.PrayerType.YATSI to "19:11"
    )
    Surface(
        color = p.bg.copy(alpha = p.bg.alpha * bgAlpha),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, p.border.copy(alpha = p.border.alpha * bgAlpha)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    locationLabel,
                    color = p.primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    clockText,
                    color = p.primary,
                    fontFamily = JetBrainsMono,
                    fontSize = 17.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        nextName,
                        color = p.accent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        countdown,
                        color = p.countdown,
                        fontFamily = JetBrainsMono,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                items.forEach { (type, time) ->
                    val isNext = type.turkishName == nextName
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isNext) p.pill else Color.Transparent)
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            type.turkishName,
                            color = if (isNext) p.accent else p.secondary,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                        Text(
                            time,
                            color = if (isNext) p.countdown else p.primary,
                            fontFamily = JetBrainsMono,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LargeWidgetPreview(
    theme: WidgetThemeMode,
    transparencyPercent: Int,
    locationLabel: String,
    dateLabel: String,
    clockText: String,
    today: PrayerDay?,
    nextName: String,
    nextTime: String,
    countdown: String
) {
    val p = previewPalette(theme)
    val bgAlpha = ((100 - transparencyPercent.coerceIn(0, 100)) / 100f)
    val items = today?.allEntries() ?: listOf(
        com.example.data.PrayerType.IMSAK to "06:42",
        com.example.data.PrayerType.GUNES to "08:16",
        com.example.data.PrayerType.OGLE to "13:07",
        com.example.data.PrayerType.IKINDI to "15:24",
        com.example.data.PrayerType.AKSAM to "17:45",
        com.example.data.PrayerType.YATSI to "19:11"
    )
    Surface(
        color = p.bg.copy(alpha = p.bg.alpha * bgAlpha),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, p.border.copy(alpha = p.border.alpha * bgAlpha)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        locationLabel,
                        color = p.primary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        dateLabel,
                        color = p.secondary,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    clockText,
                    color = p.primary,
                    fontFamily = JetBrainsMono,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "$nextName · $nextTime",
                        color = p.accent,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        countdown,
                        color = p.countdown,
                        fontFamily = JetBrainsMono,
                        fontSize = 20.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            items.chunked(3).forEachIndexed { rowIdx, rowItems ->
                if (rowIdx > 0) Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rowItems.forEach { (type, time) ->
                        val isNext = type.turkishName == nextName
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isNext) p.pill else Color.Transparent)
                                .padding(vertical = 5.dp)
                        ) {
                            Text(
                                type.turkishName,
                                color = if (isNext) p.accent else p.secondary,
                                fontSize = 14.sp,
                                maxLines = 1
                            )
                            Text(
                                time,
                                color = if (isNext) p.countdown else p.primary,
                                fontFamily = JetBrainsMono,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
