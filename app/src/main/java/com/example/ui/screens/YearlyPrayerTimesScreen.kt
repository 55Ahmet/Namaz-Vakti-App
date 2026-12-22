package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PrayerDay
import com.example.data.PrayerTimeUtils
import com.example.data.TurkishCalendarData
import com.example.ui.theme.JetBrainsMono
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val BayramHighlightBg = Color(0xFFC96200)
private val BayramHighlightText = Color(0xFFFFFFFF)
private val ReligiousDayHighlightBg = Color(0xFF4A3D8F)
private val ReligiousDayHighlightText = Color(0xFFFFFFFF)
private val MonthBannerColor = Color(0xFF0E6BA8)

private sealed class YearlyRow {
    data class MonthHeader(val monthNumber: Int, val label: String) : YearlyRow()
    data class DayEntry(
        val day: PrayerDay,
        val compactDate: String,
        val hijriCompact: String,
        val isBayramHighlighted: Boolean,
        val isOtherReligiousHighlighted: Boolean,
        val isToday: Boolean,
        val religiousTitle: String?,
        val rowIndexInMonth: Int
    ) : YearlyRow()
}

@Composable
fun YearlyPrayerTimesScreen(
    cityName: String,
    districtName: String,
    selectedYear: Int,
    yearlyDays: List<PrayerDay>,
    isLoading: Boolean,
    errorMessage: String?,
    statusMessage: String?,
    onChangeYear: (Int) -> Unit,
    onRefreshYear: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val supportedYears = TurkishCalendarData.supportedYears
    val yearIndex = supportedYears.indexOf(selectedYear).coerceAtLeast(0)
    val todayIso = remember { PrayerTimeUtils.todayIso() }
    val currentCalendar = remember { Calendar.getInstance() }
    val currentYear = currentCalendar.get(Calendar.YEAR)
    val currentMonth = currentCalendar.get(Calendar.MONTH) + 1

    val highlightedMap = remember(selectedYear) {
        TurkishCalendarData.highlightedDatesForYear(selectedYear)
    }
    val allReligiousMap = remember(selectedYear) {
        TurkishCalendarData.allReligiousDatesMap(selectedYear)
    }

    val rows = remember(yearlyDays, selectedYear, todayIso) {
        buildYearlyRows(
            days = yearlyDays,
            year = selectedYear,
            todayIso = todayIso,
            highlightedMap = highlightedMap,
            allReligiousMap = allReligiousMap.mapValues { it.value.title }
        )
    }

    val listState = rememberLazyListState()
    val horizontalScrollState = rememberScrollState()

    LaunchedEffect(selectedYear, rows.size) {
        if (rows.isNotEmpty() && selectedYear == currentYear) {
            val targetIdx = rows.indexOfFirst {
                it is YearlyRow.MonthHeader && it.monthNumber == currentMonth
            }
            if (targetIdx >= 0) {
                listState.scrollToItem(targetIdx)
            }
        } else if (rows.isNotEmpty()) {
            listState.scrollToItem(0)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Top bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("yearly_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Geri"
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Yıllık Namaz Vakitleri",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$cityName · $districtName",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onRefreshYear,
                enabled = !isLoading,
                modifier = Modifier.testTag("yearly_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Yıllık vakitleri yenile"
                )
            }
        }

        // Compact Year Selector & Legend
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onChangeYear(supportedYears[yearIndex - 1]) },
                        enabled = yearIndex > 0 && !isLoading,
                        modifier = Modifier.testTag("yearly_prev_year")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Önceki yıl",
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = selectedYear.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = { onChangeYear(supportedYears[yearIndex + 1]) },
                        enabled = yearIndex < supportedYears.lastIndex && !isLoading,
                        modifier = Modifier.testTag("yearly_next_year")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Sonraki yıl",
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LegendChip(color = BayramHighlightBg, label = "Bayram")
                LegendChip(color = ReligiousDayHighlightBg, label = "Kandil")
                LegendChip(color = MaterialTheme.colorScheme.primary, label = "Bugün")
            }
        }

        if (isLoading) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            )
        }

        if (!statusMessage.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        if (rows.isEmpty() && !isLoading) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = errorMessage ?: "$selectedYear yılı için kayıtlı namaz vakti bulunamadı.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onRefreshYear,
                        modifier = Modifier.testTag("yearly_retry_button")
                    ) {
                        Text("Tekrar Dene")
                    }
                }
            }
        } else {
            // Horizontally scrollable table containing sticky header + vertically scrollable rows
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 6.dp)
                    .horizontalScroll(horizontalScrollState)
            ) {
                // Sticky column header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .width(TABLE_TOTAL_WIDTH)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 8.dp, vertical = 7.dp)
                ) {
                    HeaderCell("Tarih", WIDTH_DATE, TextAlign.Start)
                    HeaderCell("İmsak", WIDTH_TIME, TextAlign.Center)
                    HeaderCell("Güneş", WIDTH_TIME, TextAlign.Center)
                    HeaderCell("Öğle", WIDTH_TIME, TextAlign.Center)
                    HeaderCell("İkindi", WIDTH_TIME, TextAlign.Center)
                    HeaderCell("Akşam", WIDTH_TIME, TextAlign.Center)
                    HeaderCell("Yatsı", WIDTH_TIME, TextAlign.Center)
                    HeaderCell("Hicri", WIDTH_HIJRI, TextAlign.Start)
                    Text(
                        text = "Dini Gün",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Start,
                        maxLines = 1,
                        modifier = Modifier
                            .width(WIDTH_RELIGIOUS)
                            .padding(start = 6.dp)
                    )
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                    modifier = Modifier.width(TABLE_TOTAL_WIDTH)
                )

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .width(TABLE_TOTAL_WIDTH)
                        .weight(1f)
                ) {
                    itemsIndexed(
                        items = rows,
                        key = { index, item ->
                            when (item) {
                                is YearlyRow.MonthHeader -> "m_${item.monthNumber}_$index"
                                is YearlyRow.DayEntry -> "d_${item.day.isoDate}"
                            }
                        }
                    ) { _, row ->
                        when (row) {
                            is YearlyRow.MonthHeader -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MonthBannerColor)
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = row.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            is YearlyRow.DayEntry -> {
                                val isReligious = row.isBayramHighlighted || row.isOtherReligiousHighlighted
                                val bgColor = when {
                                    row.isBayramHighlighted -> BayramHighlightBg
                                    row.isOtherReligiousHighlighted -> ReligiousDayHighlightBg
                                    row.isToday -> MaterialTheme.colorScheme.primaryContainer
                                    row.rowIndexInMonth % 2 == 1 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                    else -> MaterialTheme.colorScheme.surface
                                }
                                val fgColor = when {
                                    row.isBayramHighlighted -> BayramHighlightText
                                    row.isOtherReligiousHighlighted -> ReligiousDayHighlightText
                                    row.isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                                val weight = if (isReligious || row.isToday) {
                                    FontWeight.SemiBold
                                } else {
                                    FontWeight.Normal
                                }

                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(bgColor)
                                    ) {
                                        if (row.isToday && isReligious) {
                                            Box(
                                                modifier = Modifier
                                                    .width(4.dp)
                                                    .matchParentSize()
                                                    .background(MaterialTheme.colorScheme.primary)
                                                    .align(Alignment.CenterStart)
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = row.compactDate,
                                                fontFamily = JetBrainsMono,
                                                fontSize = 11.sp,
                                                fontWeight = weight,
                                                color = fgColor,
                                                maxLines = 1,
                                                modifier = Modifier.width(WIDTH_DATE)
                                            )
                                            TimeCell(row.day.imsak, fgColor, weight)
                                            TimeCell(row.day.gunes, fgColor, weight)
                                            TimeCell(row.day.ogle, fgColor, weight)
                                            TimeCell(row.day.ikindi, fgColor, weight)
                                            TimeCell(row.day.aksam, fgColor, weight)
                                            TimeCell(row.day.yatsi, fgColor, weight)
                                            Text(
                                                text = row.hijriCompact,
                                                fontFamily = JetBrainsMono,
                                                fontSize = 11.sp,
                                                fontWeight = weight,
                                                color = fgColor.copy(alpha = if (isReligious) 0.92f else 0.85f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.width(WIDTH_HIJRI)
                                            )
                                            Text(
                                                text = row.religiousTitle.orEmpty(),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontSize = 11.sp,
                                                fontWeight = if (isReligious) FontWeight.Bold else FontWeight.Normal,
                                                color = fgColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .width(WIDTH_RELIGIOUS)
                                                    .padding(start = 6.dp)
                                            )
                                        }
                                    }
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                                    )
                                }
                            }
                        }
                    }

                    item(key = "bottom_spacer") {
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendChip(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HeaderCell(text: String, width: androidx.compose.ui.unit.Dp, align: TextAlign) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = align,
        maxLines = 1,
        modifier = Modifier.width(width)
    )
}

@Composable
private fun TimeCell(text: String, color: Color, weight: FontWeight) {
    Text(
        text = text,
        fontFamily = JetBrainsMono,
        fontSize = 11.sp,
        fontWeight = weight,
        color = color,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = Modifier.width(WIDTH_TIME)
    )
}

private val WIDTH_DATE = 84.dp
private val WIDTH_TIME = 46.dp
private val WIDTH_HIJRI = 122.dp
private val WIDTH_RELIGIOUS = 166.dp
private val TABLE_TOTAL_WIDTH = WIDTH_DATE + WIDTH_TIME * 6 + WIDTH_HIJRI + WIDTH_RELIGIOUS + 16.dp

private fun buildYearlyRows(
    days: List<PrayerDay>,
    year: Int,
    todayIso: String,
    highlightedMap: Map<String, String>,
    allReligiousMap: Map<String, String>
): List<YearlyRow> {
    if (days.isEmpty()) return emptyList()
    val result = mutableListOf<YearlyRow>()
    val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    val monthNames = arrayOf(
        "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
        "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"
    )
    val monthShort = arrayOf(
        "Oca", "Şub", "Mar", "Nis", "May", "Haz",
        "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara"
    )

    val grouped = days.groupBy { d ->
        d.isoDate.substringOrNull(5, 7)?.toIntOrNull() ?: 1
    }.toSortedMap()

    grouped.forEach { (monthNum, monthDays) ->
        val safeIdx = (monthNum - 1).coerceIn(0, 11)
        result.add(YearlyRow.MonthHeader(monthNum, "${monthNames[safeIdx]} - $year"))

        monthDays.sortedBy { it.isoDate }.forEachIndexed { idx, day ->
            val cal = Calendar.getInstance()
            val parsed = runCatching { isoFmt.parse(day.isoDate) }.getOrNull()
            if (parsed != null) cal.time = parsed

            val dom = cal.get(Calendar.DAY_OF_MONTH)
            val dowShort = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> "PZT"
                Calendar.TUESDAY -> "SAL"
                Calendar.WEDNESDAY -> "ÇAR"
                Calendar.THURSDAY -> "PER"
                Calendar.FRIDAY -> "CUM"
                Calendar.SATURDAY -> "CMT"
                Calendar.SUNDAY -> "PZR"
                else -> ""
            }
            val compactDate = "$dom ${monthShort[safeIdx]}-$dowShort"
            val hijriBase = day.hicriKisa.trim()
            val religiousTitle = allReligiousMap[day.isoDate]
            val isBayram = day.isoDate in highlightedMap
            val isOtherReligious = !isBayram && religiousTitle != null

            result.add(
                YearlyRow.DayEntry(
                    day = day,
                    compactDate = compactDate,
                    hijriCompact = hijriBase,
                    isBayramHighlighted = isBayram,
                    isOtherReligiousHighlighted = isOtherReligious,
                    isToday = day.isoDate == todayIso,
                    religiousTitle = religiousTitle,
                    rowIndexInMonth = idx
                )
            )
        }
    }
    return result
}

private fun String.substringOrNull(start: Int, end: Int): String? {
    return if (length >= end) substring(start, end) else null
}
