package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.data.AutoMuteMode
import com.example.data.PrayerAlertConfig
import com.example.data.PrayerSoundMode
import com.example.data.PrayerType
import com.example.data.WeekDays
import com.example.notifications.AutoMuteController
import com.example.notifications.PrayerAudioHelper
import com.example.notifications.PrayerNotificationHelper
import com.example.ui.theme.JetBrainsMono
import kotlin.math.roundToInt

@Composable
fun PrayerAlertSettingsScreen(
    prayerType: PrayerType,
    prayerTimeText: String,
    initialConfig: PrayerAlertConfig,
    onUpdateConfig: (PrayerAlertConfig) -> Unit,
    onTestAlert: (PrayerAlertConfig) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var config by remember(prayerType) { mutableStateOf(initialConfig) }
    var hasPolicyAccess by remember { mutableStateOf(AutoMuteController.hasPolicyAccess(context)) }

    // Text states so users can backspace and type freely
    var preMinText by remember(prayerType) { mutableStateOf(initialConfig.reminderMinutesBefore.toString()) }
    var muteStartText by remember(prayerType) { mutableStateOf(initialConfig.autoMuteStartMinutesBefore.toString()) }
    var muteEndText by remember(prayerType) { mutableStateOf(initialConfig.autoMuteEndMinutesAfter.toString()) }
    var fridayStartText by remember(prayerType) { mutableStateOf(initialConfig.fridayMuteStartMinutesBefore.toString()) }
    var fridayEndText by remember(prayerType) { mutableStateOf(initialConfig.fridayMuteEndMinutesAfter.toString()) }

    fun update(newConfig: PrayerAlertConfig) {
        config = newConfig
        onUpdateConfig(newConfig)
    }

    // Re-check DND policy permission when user returns from system settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPolicyAccess = AutoMuteController.hasPolicyAccess(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            PrayerAudioHelper.stopCurrent()
        }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    fun ensureNotifPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !PrayerNotificationHelper.hasNotificationPermission(context)
        ) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Zero-permission SAF audio pickers for Vaktinde & Vakit Öncesi
    val exactAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val displayName = queryDisplayName(context, uri) ?: "Özel Ses Dosyası"
            update(
                config.copy(
                    soundMode = PrayerSoundMode.AUDIO_FILE,
                    audioUri = uri.toString(),
                    audioFileName = displayName
                )
            )
        }
    }

    val preAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val displayName = queryDisplayName(context, uri) ?: "Özel Ses Dosyası"
            update(
                config.copy(
                    preSoundMode = PrayerSoundMode.AUDIO_FILE,
                    preAudioUri = uri.toString(),
                    preAudioFileName = displayName
                )
            )
        }
    }

    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                IconButton(
                    onClick = {
                        PrayerAudioHelper.stopCurrent()
                        onBack()
                    },
                    modifier = Modifier.testTag("alert_settings_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Geri",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Uyarım Ayarları",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        ensureNotifPermission()
                        onTestAlert(config)
                    },
                    modifier = Modifier.testTag("alert_settings_test_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = "Bildirimi test et",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 36.dp)
            ) {
                // Centered prayer name header (İMSAK, GÜNEŞ, ÖĞLE, ...)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 14.dp)
                ) {
                    Text(
                        text = prayerType.uppercaseTurkish(),
                        style = MaterialTheme.typography.headlineMedium,
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = prayerTimeText,
                        fontFamily = JetBrainsMono,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Master checkbox: Sessizde iken sesli uyarım aktif
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { update(config.copy(overrideSilentMode = !config.overrideSilentMode)) }
                        .padding(vertical = 4.dp)
                        .testTag("override_silent_checkbox")
                ) {
                    Checkbox(
                        checked = config.overrideSilentMode,
                        onCheckedChange = { update(config.copy(overrideSilentMode = it)) },
                        colors = CheckboxDefaults.colors(
                            checkedColor = MaterialTheme.colorScheme.primary,
                            checkmarkColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Sessizde iken sesli uyarım aktif",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // ───────────────────────────────────────────────────────────────
                // Section 1: Vaktinde Uyarım
                // ───────────────────────────────────────────────────────────────
                SwitchHeaderRow(
                    title = "Vaktinde Uyarım",
                    checked = config.enabled,
                    testTag = "switch_exact_alert",
                    onCheckedChange = { checked ->
                        if (checked) ensureNotifPermission()
                        update(config.copy(enabled = checked))
                    }
                )

                AnimatedVisibility(
                    visible = config.enabled,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(modifier = Modifier.padding(top = 8.dp, bottom = 10.dp)) {
                        AlertSoundRadioGroup(
                            selected = config.soundMode,
                            tagPrefix = "exact",
                            onSelect = { mode ->
                                update(config.copy(soundMode = mode))
                                PrayerAudioHelper.playAlert(
                                    context = context,
                                    soundMode = mode,
                                    volumePercent = config.volume,
                                    customAudioUri = config.audioUri,
                                    overrideSilentMode = config.overrideSilentMode
                                )
                            }
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        DottedVolumeSlider(
                            volume = config.volume,
                            onVolumeChange = { vol -> update(config.copy(volume = vol)) },
                            onPreview = {
                                PrayerAudioHelper.playAlert(
                                    context = context,
                                    soundMode = config.soundMode,
                                    volumePercent = config.volume,
                                    customAudioUri = config.audioUri,
                                    overrideSilentMode = config.overrideSilentMode
                                )
                            }
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        WeekDayCheckboxGrid(
                            selectedDays = config.activeDays,
                            tagPrefix = "exact_day",
                            onToggleDay = { day ->
                                val next = config.activeDays.toMutableSet()
                                if (day in next) next.remove(day) else next.add(day)
                                update(config.copy(activeDays = next))
                            }
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        AudioFilePickerPill(
                            fileName = config.audioFileName.ifBlank { "-" },
                            hasFile = config.audioUri.isNotBlank(),
                            testTag = "exact_audio_picker_button",
                            onClick = { exactAudioPicker.launch(arrayOf("audio/*")) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // ───────────────────────────────────────────────────────────────
                // Section 2: Vakit Öncesi Uyarım
                // ───────────────────────────────────────────────────────────────
                SwitchHeaderRow(
                    title = "Vakit Öncesi Uyarım",
                    checked = config.preEnabled,
                    testTag = "switch_pre_alert",
                    onCheckedChange = { checked ->
                        if (checked) ensureNotifPermission()
                        update(config.copy(preEnabled = checked))
                    }
                )

                AnimatedVisibility(
                    visible = config.preEnabled,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(modifier = Modifier.padding(top = 10.dp, bottom = 10.dp)) {
                        MinuteOutlinedField(
                            label = "(dakika) önce uyar",
                            value = preMinText,
                            testTag = "input_pre_minutes",
                            onValueChange = { raw ->
                                val digits = raw.filter { it.isDigit() }.take(3)
                                preMinText = digits
                                val parsed = digits.toIntOrNull()
                                if (parsed != null && parsed in 1..180) {
                                    update(config.copy(reminderMinutesBefore = parsed))
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        AlertSoundRadioGroup(
                            selected = config.preSoundMode,
                            tagPrefix = "pre",
                            onSelect = { mode ->
                                update(config.copy(preSoundMode = mode))
                                PrayerAudioHelper.playAlert(
                                    context = context,
                                    soundMode = mode,
                                    volumePercent = config.preVolume,
                                    customAudioUri = config.preAudioUri,
                                    overrideSilentMode = config.overrideSilentMode
                                )
                            }
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        DottedVolumeSlider(
                            volume = config.preVolume,
                            onVolumeChange = { vol -> update(config.copy(preVolume = vol)) },
                            onPreview = {
                                PrayerAudioHelper.playAlert(
                                    context = context,
                                    soundMode = config.preSoundMode,
                                    volumePercent = config.preVolume,
                                    customAudioUri = config.preAudioUri,
                                    overrideSilentMode = config.overrideSilentMode
                                )
                            }
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        WeekDayCheckboxGrid(
                            selectedDays = config.preActiveDays,
                            tagPrefix = "pre_day",
                            onToggleDay = { day ->
                                val next = config.preActiveDays.toMutableSet()
                                if (day in next) next.remove(day) else next.add(day)
                                update(config.copy(preActiveDays = next))
                            }
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        AudioFilePickerPill(
                            fileName = config.preAudioFileName.ifBlank { "-" },
                            hasFile = config.preAudioUri.isNotBlank(),
                            testTag = "pre_audio_picker_button",
                            onClick = { preAudioPicker.launch(arrayOf("audio/*")) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // ───────────────────────────────────────────────────────────────
                // Section 3: Otomatik Sessize Alma
                // ───────────────────────────────────────────────────────────────
                SwitchHeaderRow(
                    title = "Otomatik Sessize Alma",
                    checked = config.autoMuteEnabled,
                    testTag = "switch_auto_mute",
                    onCheckedChange = { checked ->
                        update(config.copy(autoMuteEnabled = checked))
                        hasPolicyAccess = AutoMuteController.hasPolicyAccess(context)
                    }
                )

                AnimatedVisibility(
                    visible = config.autoMuteEnabled,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(modifier = Modifier.padding(top = 8.dp, bottom = 10.dp)) {
                        AutoMuteMode.entries.forEach { mode ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { update(config.copy(autoMuteMode = mode)) }
                                    .padding(vertical = 2.dp)
                                    .testTag("auto_mute_mode_${mode.name.lowercase()}")
                            ) {
                                RadioButton(
                                    selected = config.autoMuteMode == mode,
                                    onClick = { update(config.copy(autoMuteMode = mode)) },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = mode.turkishLabel,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        MinuteOutlinedField(
                            label = "(dakika) önce başlat",
                            value = muteStartText,
                            testTag = "input_mute_start",
                            onValueChange = { raw ->
                                val digits = raw.filter { it.isDigit() }.take(3)
                                muteStartText = digits
                                val parsed = digits.toIntOrNull()
                                if (parsed != null && parsed in 0..120) {
                                    update(config.copy(autoMuteStartMinutesBefore = parsed))
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        MinuteOutlinedField(
                            label = "(dakika) sonra bitir",
                            value = muteEndText,
                            testTag = "input_mute_end",
                            onValueChange = { raw ->
                                val digits = raw.filter { it.isDigit() }.take(3)
                                muteEndText = digits
                                val parsed = digits.toIntOrNull()
                                if (parsed != null && parsed in 1..180) {
                                    update(config.copy(autoMuteEndMinutesAfter = parsed))
                                }
                            }
                        )

                        if (!hasPolicyAccess) {
                            Spacer(modifier = Modifier.height(12.dp))
                            PolicyAccessBanner(
                                onOpenSettings = { AutoMuteController.openPolicySettings(context) }
                            )
                        }
                    }
                }

                // ───────────────────────────────────────────────────────────────
                // Section 4: Cuma Namazı Sessize Alma (ONLY for Öğle!)
                // ───────────────────────────────────────────────────────────────
                if (prayerType == PrayerType.OGLE) {
                    Spacer(modifier = Modifier.height(10.dp))

                    SwitchHeaderRow(
                        title = "Cuma Namazı Sessize Alma",
                        checked = config.fridayMuteEnabled,
                        testTag = "switch_friday_mute",
                        onCheckedChange = { checked ->
                            update(config.copy(fridayMuteEnabled = checked))
                            hasPolicyAccess = AutoMuteController.hasPolicyAccess(context)
                        }
                    )

                    AnimatedVisibility(
                        visible = config.fridayMuteEnabled,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(modifier = Modifier.padding(top = 8.dp, bottom = 10.dp)) {
                            AutoMuteMode.entries.forEach { mode ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { update(config.copy(fridayMuteMode = mode)) }
                                        .padding(vertical = 2.dp)
                                        .testTag("friday_mute_mode_${mode.name.lowercase()}")
                                ) {
                                    RadioButton(
                                        selected = config.fridayMuteMode == mode,
                                        onClick = { update(config.copy(fridayMuteMode = mode)) },
                                        colors = RadioButtonDefaults.colors(
                                            selectedColor = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = mode.turkishLabel,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            MinuteOutlinedField(
                                label = "(dakika) önce başlat",
                                value = fridayStartText,
                                testTag = "input_friday_start",
                                onValueChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }.take(3)
                                    fridayStartText = digits
                                    val parsed = digits.toIntOrNull()
                                    if (parsed != null && parsed in 0..120) {
                                        update(config.copy(fridayMuteStartMinutesBefore = parsed))
                                    }
                                }
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            MinuteOutlinedField(
                                label = "(dakika) sonra bitir",
                                value = fridayEndText,
                                testTag = "input_friday_end",
                                onValueChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }.take(3)
                                    fridayEndText = digits
                                    val parsed = digits.toIntOrNull()
                                    if (parsed != null && parsed in 1..180) {
                                        update(config.copy(fridayMuteEndMinutesAfter = parsed))
                                    }
                                }
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        update(config.copy(fridayReminderEnabled = !config.fridayReminderEnabled))
                                    }
                                    .padding(vertical = 4.dp)
                                    .testTag("friday_reminder_checkbox")
                            ) {
                                Checkbox(
                                    checked = config.fridayReminderEnabled,
                                    onCheckedChange = {
                                        update(config.copy(fridayReminderEnabled = it))
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = MaterialTheme.colorScheme.primary,
                                        checkmarkColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Cuma Namazı Hatırlatma",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }

                            if (!hasPolicyAccess) {
                                Spacer(modifier = Modifier.height(10.dp))
                                PolicyAccessBanner(
                                    onOpenSettings = { AutoMuteController.openPolicySettings(context) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SwitchHeaderRow(
    title: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun AlertSoundRadioGroup(
    selected: PrayerSoundMode,
    tagPrefix: String,
    onSelect: (PrayerSoundMode) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        PrayerSoundMode.entries.forEach { mode ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelect(mode) }
                    .padding(vertical = 2.dp)
                    .testTag("${tagPrefix}_sound_${mode.name.lowercase()}")
            ) {
                RadioButton(
                    selected = selected == mode,
                    onClick = { onSelect(mode) },
                    colors = RadioButtonDefaults.colors(
                        selectedColor = MaterialTheme.colorScheme.primary
                    )
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = mode.turkishLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}

/**
 * Custom dotted capsule volume slider matching the clean Material You segmented bar
 * style shown in the user's reference screenshots.
 */
@Composable
private fun DottedVolumeSlider(
    volume: Int,
    onVolumeChange: (Int) -> Unit,
    onPreview: () -> Unit
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val activeDotColor = MaterialTheme.colorScheme.background
    val inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
    val inactiveDotColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Ses seviyesi: $volume",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            TextButton(
                onClick = onPreview,
                modifier = Modifier.height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VolumeUp,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Önizle")
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onVolumeChange((frac * 100f).roundToInt())
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onVolumeChange((frac * 100f).roundToInt())
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackHeight = 16.dp.toPx()
                val centerY = size.height / 2f
                val trackTop = centerY - trackHeight / 2f
                val fraction = (volume / 100f).coerceIn(0f, 1f)
                val thumbX = (fraction * size.width).coerceIn(8.dp.toPx(), size.width - 8.dp.toPx())
                val gap = 10.dp.toPx()

                // Active left pill
                val activeWidth = (thumbX - gap / 2f).coerceAtLeast(0f)
                if (activeWidth > 4f) {
                    drawRoundRect(
                        color = activeColor,
                        topLeft = Offset(0f, trackTop),
                        size = Size(activeWidth, trackHeight),
                        cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
                    )
                }

                // Inactive right pill
                val rightStart = (thumbX + gap / 2f).coerceAtMost(size.width)
                val rightWidth = (size.width - rightStart).coerceAtLeast(0f)
                if (rightWidth > 4f) {
                    drawRoundRect(
                        color = inactiveTrackColor,
                        topLeft = Offset(rightStart, trackTop),
                        size = Size(rightWidth, trackHeight),
                        cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
                    )
                }

                // Subtle evenly spaced step dots along the track
                val dotCount = 16
                val dotRadius = 2.dp.toPx()
                for (i in 0..dotCount) {
                    val x = 10.dp.toPx() + (i.toFloat() / dotCount) * (size.width - 20.dp.toPx())
                    if (kotlin.math.abs(x - thumbX) < gap * 0.7f) continue
                    val dotColor = if (x < thumbX) activeDotColor else inactiveDotColor
                    drawCircle(color = dotColor, radius = dotRadius, center = Offset(x, centerY))
                }

                // Vertical capsule thumb
                val thumbW = 4.dp.toPx()
                val thumbH = 38.dp.toPx()
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(thumbX - thumbW / 2f, centerY - thumbH / 2f),
                    size = Size(thumbW, thumbH),
                    cornerRadius = CornerRadius(thumbW / 2f, thumbW / 2f)
                )
            }
        }
    }
}

@Composable
private fun WeekDayCheckboxGrid(
    selectedDays: Set<Int>,
    tagPrefix: String,
    onToggleDay: (Int) -> Unit
) {
    val firstRow = WeekDays.ordered.take(4) // Pzt, Sal, Çar, Per
    val secondRow = WeekDays.ordered.drop(4) // Cum, Cmt, Pzr

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            firstRow.forEach { (code, label) ->
                DayCheckboxItem(
                    label = label,
                    checked = code in selectedDays,
                    testTag = "${tagPrefix}_$code",
                    onToggle = { onToggleDay(code) }
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            secondRow.forEach { (code, label) ->
                DayCheckboxItem(
                    label = label,
                    checked = code in selectedDays,
                    testTag = "${tagPrefix}_$code",
                    onToggle = { onToggleDay(code) }
                )
            }
        }
    }
}

@Composable
private fun DayCheckboxItem(
    label: String,
    checked: Boolean,
    testTag: String,
    onToggle: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onToggle)
            .padding(end = 6.dp)
            .testTag(testTag)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colorScheme.primary,
                checkmarkColor = MaterialTheme.colorScheme.onPrimary
            )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun MinuteOutlinedField(
    label: String,
    value: String,
    testTag: String,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        trailingIcon = {
            Text(
                text = "dakika",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 14.dp)
            )
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
private fun AudioFilePickerPill(
    fileName: String,
    hasFile: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(50.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AudioFile,
                contentDescription = "Ses dosyası seç",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = if (hasFile) fileName else "$fileName (Ses dosyası seçmek için dokunun)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PolicyAccessBanner(onOpenSettings: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Policy,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Otomatik sessize alma için Rahatsız Etmeyin erişim izni gerekir.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onOpenSettings,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text("İzin Ayarlarını Aç")
            }
        }
    }
}

private fun queryDisplayName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
    }.getOrNull()
}
