package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Brightness5
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.NextPrayerInfo
import com.example.data.PrayerAlertConfig
import com.example.data.PrayerDay
import com.example.data.PrayerSoundMode
import com.example.data.PrayerTimeUtils
import com.example.data.PrayerType
import com.example.ui.NamazUiState
import com.example.ui.theme.HeroDeepEnd
import com.example.ui.theme.HeroDeepStart
import com.example.ui.theme.HeroGold
import com.example.ui.theme.HeroMint
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    uiState: NamazUiState,
    onOpenLocationPicker: () -> Unit,
    onRequestGps: () -> Unit,
    onRefresh: () -> Unit,
    onOpenPrayerAlertSettings: (PrayerType, String) -> Unit,
    modifier: Modifier = Modifier
) {
    // Live foreground-only 1-second ticker (zero background battery usage)
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            val delayMs = 1000L - (nowMillis % 1000L)
            delay(delayMs.coerceIn(250L, 1000L))
        }
    }

    val today = uiState.today
    val tomorrow = uiState.tomorrow
    val nextPrayer: NextPrayerInfo? = remember(today, tomorrow, nowMillis) {
        today?.let { PrayerTimeUtils.computeNextPrayer(it, tomorrow, nowMillis) }
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
        ) {
            // Top bar: Location Selector + GPS + Refresh
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenLocationPicker)
                            .testTag("location_selector_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = uiState.settings.cityName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = uiState.settings.districtName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.select_location_cd),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    IconButton(
                        onClick = onRequestGps,
                        enabled = !uiState.isDetectingGps,
                        modifier = Modifier.testTag("gps_button")
                    ) {
                        if (uiState.isDetectingGps) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = stringResource(R.string.gps_detect_cd),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    IconButton(
                        onClick = onRefresh,
                        enabled = !uiState.isRefreshing,
                        modifier = Modifier.testTag("refresh_button")
                    ) {
                        if (uiState.isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.refresh_cd),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Atmospheric Hero Countdown Card
            item {
                HeroCountdownCard(
                    today = today,
                    nextPrayer = nextPrayer,
                    nowMillis = nowMillis,
                    isOffline = uiState.isOfflineFallback,
                    sourceLabel = today?.source ?: uiState.settings.lastSource
                )
            }

            // Empty / Loading / Error state if no cached prayer times yet
            if (today == null) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            if (uiState.isRefreshing) {
                                CircularProgressIndicator()
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = stringResource(R.string.widget_loading),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.CloudOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = uiState.errorMessage ?: "Vakit verisi henüz yüklenemedi.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = onRefresh,
                                    modifier = Modifier.testTag("retry_fetch_button")
                                ) {
                                    Text("Tekrar Dene")
                                }
                            }
                        }
                    }
                }
            } else {
                // Section header
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Column {
                            Text(
                                text = "Günün Vakitleri",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Uyarı ve hatırlatıcı için vakte dokunun",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (today.kibleSaati.isNotBlank()) {
                            Text(
                                text = "Kıble Saati ${today.kibleSaati}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                // All 6 clickable prayer time rows with independent alert badges
                items(today.allEntries(), key = { it.first.name }) { (type, time) ->
                    val isNext = nextPrayer?.type == type && !(nextPrayer.isTomorrow && type == PrayerType.IMSAK)
                    val isCurrent = nextPrayer?.currentPrayer == type
                    val alertConfig = uiState.settings.alertFor(type)
                    PrayerTimeRow(
                        type = type,
                        timeText = time,
                        isNext = isNext,
                        isCurrent = isCurrent,
                        alertConfig = alertConfig,
                        onClick = { onOpenPrayerAlertSettings(type, time) }
                    )
                }

                // Next day preview mini strip
                if (tomorrow != null) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = "Yarın · İmsak",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = tomorrow.imsak,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun HeroCountdownCard(
    today: PrayerDay?,
    nextPrayer: NextPrayerInfo?,
    nowMillis: Long,
    isOffline: Boolean,
    sourceLabel: String
) {
    val remainingMs = nextPrayer?.let { (it.targetMillis - nowMillis).coerceAtLeast(0L) } ?: 0L
    val countdownText = if (nextPrayer != null) {
        PrayerTimeUtils.formatCountdown(remainingMs)
    } else {
        "--:--:--"
    }

    val dateLine = today?.miladiUzun?.takeIf { it.isNotBlank() }
        ?: PrayerTimeUtils.formatTurkishDateLong(PrayerTimeUtils.todayIso(nowMillis))
    val hijriLine = today?.hicriKisa.orEmpty()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(listOf(HeroDeepStart, HeroDeepEnd))
            )
    ) {
        Image(
            painter = painterResource(R.drawable.img_hero_twilight),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color(0xCC041B15),
                        0.65f to Color(0x6606231C),
                        1f to Color(0x33041410)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = if (isOffline) Icons.Rounded.CloudOff else Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = if (isOffline) HeroGold else HeroMint,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isOffline) stringResource(R.string.offline_badge) else sourceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }

                if (hijriLine.isNotBlank()) {
                    Text(
                        text = hijriLine,
                        style = MaterialTheme.typography.labelMedium,
                        color = HeroGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = if (nextPrayer != null) {
                    "${stringResource(R.string.next_prayer_label)} · ${nextPrayer.type.turkishName} (${nextPrayer.timeText})"
                } else {
                    stringResource(R.string.next_prayer_label)
                },
                style = MaterialTheme.typography.labelLarge,
                color = HeroMint
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = countdownText,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                fontSize = 42.sp,
                letterSpacing = (-1).sp,
                color = Color.White,
                modifier = Modifier.testTag("hero_countdown_text")
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = dateLine,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(16.dp))

            LinearProgressIndicator(
                progress = { nextPrayer?.progressFraction ?: 0f },
                color = HeroGold,
                trackColor = Color.White.copy(alpha = 0.18f),
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50.dp))
            )
        }
    }
}

@Composable
private fun PrayerTimeRow(
    type: PrayerType,
    timeText: String,
    isNext: Boolean,
    isCurrent: Boolean,
    alertConfig: PrayerAlertConfig,
    onClick: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = when {
            isNext -> MaterialTheme.colorScheme.primaryContainer
            isCurrent -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            else -> MaterialTheme.colorScheme.surface
        },
        animationSpec = spring(),
        label = "prayer_row_bg"
    )
    val borderStroke = when {
        isNext -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }
    val contentColor = if (isNext) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val iconTint = when {
        isNext -> MaterialTheme.colorScheme.primary
        isCurrent -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val effectiveExact = alertConfig.enabled
    val effectivePre = alertConfig.preEnabled
    val hasMute = alertConfig.autoMuteEnabled || (type == PrayerType.OGLE && alertConfig.fridayMuteEnabled)

    val alertIcon = when {
        !effectiveExact && !effectivePre && !hasMute -> Icons.Rounded.NotificationsOff
        !effectiveExact && effectivePre -> Icons.Rounded.Alarm
        hasMute && !effectiveExact && !effectivePre -> Icons.Rounded.NotificationsNone
        alertConfig.soundMode == PrayerSoundMode.VIBRATE -> Icons.Rounded.Vibration
        else -> Icons.Rounded.NotificationsActive
    }

    val alertIconTint = when {
        !effectiveExact && !effectivePre && !hasMute ->
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        !effectiveExact -> MaterialTheme.colorScheme.secondary
        isNext -> MaterialTheme.colorScheme.primary
        alertConfig.soundMode == PrayerSoundMode.VIBRATE -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.primary
    }

    val subtitleText = buildString {
        if (isNext) append("Sıradaki vakit")
        else if (isCurrent) append("Şu anki vakit")

        val parts = mutableListOf<String>()
        if (effectiveExact) parts.add(alertConfig.soundMode.turkishLabel)
        if (effectivePre) parts.add("${alertConfig.reminderMinutesBefore} dk önce")
        if (hasMute) {
            if (type == PrayerType.OGLE && alertConfig.fridayMuteEnabled) {
                parts.add(
                    if (alertConfig.fridayMuteMode == com.example.data.AutoMuteMode.VIBRATE) "Cuma titreşim"
                    else "Cuma sessiz"
                )
            } else {
                parts.add("Oto sessiz")
            }
        }
        val alertDesc = if (parts.isEmpty()) "Uyarı kapalı" else parts.joinToString(" · ")
        if (isNotEmpty()) append(" · ")
        append(alertDesc)
    }

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(18.dp),
        border = borderStroke,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("prayer_row_${type.name.lowercase()}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        if (isNext) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    )
            ) {
                Icon(
                    imageVector = prayerIcon(type),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = type.turkishName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.SemiBold,
                    color = contentColor
                )
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isNext) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Compact reminder pill if pre-prayer alert is active
            if (effectivePre) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.padding(end = 6.dp)
                ) {
                    Text(
                        text = "-${alertConfig.reminderMinutesBefore}dk",
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            Text(
                text = timeText,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = contentColor
            )

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = alertIcon,
                contentDescription = "${type.turkishName} uyarı ayarı",
                tint = alertIconTint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private fun prayerIcon(type: PrayerType): ImageVector = when (type) {
    PrayerType.IMSAK -> Icons.Rounded.NightsStay
    PrayerType.GUNES -> Icons.Rounded.WbTwilight
    PrayerType.OGLE -> Icons.Rounded.WbSunny
    PrayerType.IKINDI -> Icons.Rounded.Brightness5
    PrayerType.AKSAM -> Icons.Rounded.WbTwilight
    PrayerType.YATSI -> Icons.Rounded.Bedtime
}
