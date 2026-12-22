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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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

@Composable
fun WidgetStudioScreen(
    uiState: NamazUiState,
    onSelectWidgetTheme: (WidgetThemeMode) -> Unit,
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
                    locationLabel = "${settings.cityName} · ${settings.districtName}",
                    today = today,
                    nextName = next?.type?.turkishName ?: "Akşam",
                    countdown = next?.let {
                        PrayerTimeUtils.formatCountdown(
                            (it.targetMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                        )
                    } ?: "02:14:35"
                )
            }
        }

        // Add to Home Screen Pin Buttons
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = {
                    val pinned = NamazWidgetUpdater.requestPinWidget(context, wide = false)
                    if (!pinned) {
                        onShowMessage("Ana ekranda boş bir alana basılı tutup Widget'lar menüsünden 'Namaz Vakti 2x1' seçebilirsiniz.")
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("pin_widget_2x1_button")
            ) {
                Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("2x1 Ekle")
            }

            OutlinedButton(
                onClick = {
                    val pinned = NamazWidgetUpdater.requestPinWidget(context, wide = true)
                    if (!pinned) {
                        onShowMessage("Ana ekranda boş bir alana basılı tutup Widget'lar menüsünden 'Namaz Vakti 4x1' seçebilirsiniz.")
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("pin_widget_4x1_button")
            ) {
                Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("4x1 Ekle")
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    WidgetThemeMode.entries.forEach { mode ->
                        val selected = settings.widgetTheme == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectWidgetTheme(mode) },
                            label = {
                                Text(
                                    text = mode.turkishLabel,
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("widget_theme_${mode.name.lowercase()}")
                        )
                    }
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
                    text = "Her iki widget da yatay ve dikey yeniden boyutlandırılabilir. Boyuta göre içerik otomatik uyarlanır ve geri sayım düşük pil tüketimli yerel sistem kronometresi ile çalışır. Telefon yeniden başlatıldığında otomatik güncellenir.",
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
        bg = Color(0xF4F6F9F7),
        border = Color(0xFFCFDCD7),
        primary = Color(0xFF11211C),
        secondary = Color(0xFF546B64),
        accent = Color(0xFF0B5D4B),
        countdown = Color(0xFF9A7420),
        pill = Color(0x1F0B5D4B)
    )
    WidgetThemeMode.DARK -> PreviewPalette(
        bg = Color(0xEA0F1A17),
        border = Color(0x335ED3B2),
        primary = Color(0xFFF4F8F6),
        secondary = Color(0xFFA4BCB4),
        accent = Color(0xFF5ED3B2),
        countdown = Color(0xFFE8C973),
        pill = Color(0x385ED3B2)
    )
    WidgetThemeMode.BLACK -> PreviewPalette(
        bg = Color(0xF5000000),
        border = Color(0xFF2E3835),
        primary = Color(0xFFFFFFFF),
        secondary = Color(0xFF9CB0A9),
        accent = Color(0xFF5ED3B2),
        countdown = Color(0xFFE8C973),
        pill = Color(0x385ED3B2)
    )
    WidgetThemeMode.TRANSPARENT -> PreviewPalette(
        bg = Color(0x30000000),
        border = Color(0x40FFFFFF),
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
    districtName: String,
    nextName: String,
    nextTime: String,
    countdown: String
) {
    val p = previewPalette(theme)
    Surface(
        color = p.bg,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, p.border),
        modifier = Modifier.fillMaxWidth(0.68f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(districtName, color = p.secondary, fontSize = 10.sp, maxLines = 1)
                Text(nextName, color = p.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(
                    nextTime,
                    color = p.primary,
                    fontFamily = JetBrainsMono,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(34.dp)
                    .background(p.border)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text("Kalan", color = p.secondary, fontSize = 10.sp)
                Text(
                    countdown,
                    color = p.countdown,
                    fontFamily = JetBrainsMono,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun WideWidgetPreview(
    theme: WidgetThemeMode,
    locationLabel: String,
    today: PrayerDay?,
    nextName: String,
    countdown: String
) {
    val p = previewPalette(theme)
    val items = today?.allEntries() ?: listOf(
        com.example.data.PrayerType.IMSAK to "06:42",
        com.example.data.PrayerType.GUNES to "08:16",
        com.example.data.PrayerType.OGLE to "13:07",
        com.example.data.PrayerType.IKINDI to "15:24",
        com.example.data.PrayerType.AKSAM to "17:45",
        com.example.data.PrayerType.YATSI to "19:11"
    )
    Surface(
        color = p.bg,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, p.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    locationLabel,
                    color = p.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    nextName,
                    color = p.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    countdown,
                    color = p.countdown,
                    fontFamily = JetBrainsMono,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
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
                            fontSize = 9.sp,
                            maxLines = 1
                        )
                        Text(
                            time,
                            color = if (isNext) p.countdown else p.primary,
                            fontFamily = JetBrainsMono,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
