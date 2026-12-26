package com.youssef.wakeupme.ui

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.youssef.wakeupme.R
import com.youssef.wakeupme.alarm.AlarmScheduler
import com.youssef.wakeupme.data.Alarm
import com.youssef.wakeupme.data.AlarmStore
import com.youssef.wakeupme.data.MissionType
import com.youssef.wakeupme.data.ThemePrefs
import com.youssef.wakeupme.data.VibrationPatterns
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

private val GROUPS = listOf("Default", "Work", "Weekend", "Travel")
private val BACKGROUNDS = listOf("Default", "Forest", "Night", "Warm")

@Composable
fun AlarmScreen() {
    val alarms by AlarmStore.alarms.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var sheetOpen by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Alarm?>(null) }

    val next = remember(alarms) {
        alarms.filter { it.enabled }
            .map { it to AlarmScheduler.nextTrigger(it) }
            .minByOrNull { it.second }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { NextAlarmHeader(next, onOpenSettings = { settingsOpen = true }) }

            item { SetupCard() }

            if (alarms.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = tr("No alarms yet"),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = tr("Tap + to set one. Pick a mission when you set it: maths, typing or shaking."),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(alarms, key = { it.id }) { alarm ->
                AlarmRow(
                    alarm = alarm,
                    onToggle = { enabled ->
                        AlarmStore.setEnabled(alarm.id, enabled)
                        if (enabled) AlarmScheduler.schedule(context, alarm.copy(enabled = true))
                        else AlarmScheduler.cancel(context, alarm.id)
                    },
                    onDelete = {
                        AlarmScheduler.cancel(context, alarm.id)
                        AlarmStore.delete(alarm.id)
                    },
                    onEdit = {
                        editing = alarm
                        sheetOpen = true
                    },
                    onTurnOn = {
                        val turnedOn = alarm.copy(enabled = true)
                        AlarmStore.save(turnedOn)
                        AlarmScheduler.schedule(context, turnedOn)
                    }
                )
            }

            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.credit),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(96.dp))
            }
        }

        FloatingActionButton(
            onClick = {
                editing = null
                sheetOpen = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = "New alarm")
        }
    }

    if (sheetOpen) {
        AlarmSheet(
            initial = editing,
            onDismiss = { sheetOpen = false },
            onSave = { alarm ->
                AlarmStore.save(alarm)
                AlarmScheduler.schedule(context, alarm)
                sheetOpen = false
            }
        )
    }

    if (settingsOpen) {
        SettingsDialog(onDismiss = { settingsOpen = false })
    }
}

@Composable
private fun NextAlarmHeader(next: Pair<Alarm, Long>?, onOpenSettings: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = tr("ALARM"),
                style = MaterialTheme.typography.labelMedium,
                letterSpacing = 3.sp,
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.secondary
            )
            IconButton(onClick = onOpenSettings) {
                Icon(
                    painter = painterResource(R.drawable.ic_settings),
                    contentDescription = tr("Settings"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        if (next == null) {
            Text(
                text = tr("No alarm set"),
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = tr("Set one and pick the mission that turns it off."),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Text(
                text = tr("Alarm in %s", untilLabel(next.second)),
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 34.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = longDateLabel(next.second),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AlarmRow(
    alarm: Alarm,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
    onTurnOn: () -> Unit
) {
    val (time, _) = clockText(alarm.hour, alarm.minute)
    val suffix = amPm(alarm.hour)
    val activeColor = if (alarm.enabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        modifier = Modifier.clickable { onEdit() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 10.dp, top = 14.dp, bottom = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = time,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = activeColor
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = suffix,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 9.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        painterResource(R.drawable.ic_delete),
                        contentDescription = tr("Delete alarm"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = alarm.enabled, onCheckedChange = onToggle)
            }

            Spacer(Modifier.height(6.dp))
            if (alarm.dates.isNotEmpty()) {
                val arabicNow = LocalArabic.current
                val dateText = alarm.dates.sorted().joinToString(" · ") { chipDateIn(arabicNow, it) }
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            } else {
                DayLetters(alarm.days)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${tr(alarm.label)} · ${missionTitle(alarm.mission)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!alarm.enabled) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = tr("Turn back on for %s", shortDateLabel(AlarmScheduler.nextTrigger(alarm.copy(enabled = true)))),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onTurnOn() }
                        .padding(vertical = 6.dp, horizontal = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun DayLetters(days: Set<Int>) {
    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        (1..7).forEach { day ->
            val on = days.contains(day)
            Text(
                text = dayLetter(day),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                color = if (on) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlarmSheet(initial: Alarm?, onDismiss: () -> Unit, onSave: (Alarm) -> Unit) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // A new alarm starts at the next minute, not at a fixed 7:00, so "ten minutes
    // from now" only needs the minute wheel nudged.
    val nowCal = remember { java.util.Calendar.getInstance().apply { add(java.util.Calendar.MINUTE, 1) } }
    val startHour = initial?.hour ?: nowCal.get(java.util.Calendar.HOUR_OF_DAY)
    var hour12 by remember { mutableStateOf(if (startHour % 12 == 0) 12 else startHour % 12) }
    var minute by remember { mutableStateOf(initial?.minute ?: nowCal.get(java.util.Calendar.MINUTE)) }
    var dates by remember { mutableStateOf(initial?.dates ?: emptySet<String>()) }
    var mathEnabled by remember { mutableStateOf(initial?.mathEnabled ?: true) }
    var isPm by remember { mutableStateOf(startHour >= 12) }
    var days by remember { mutableStateOf(initial?.days ?: emptySet()) }
    var mission by remember { mutableStateOf(initial?.mission ?: MissionType.MATH) }
    var soundUri by remember { mutableStateOf(initial?.soundUri) }
    var soundName by remember { mutableStateOf(initial?.soundName) }
    var vibrate by remember { mutableStateOf(initial?.vibrate ?: true) }
    var vibrationPattern by remember { mutableStateOf(initial?.vibrationPattern ?: "Basic call") }
    var snoozeEnabled by remember { mutableStateOf(initial?.snoozeEnabled ?: true) }
    var snoozeMinutes by remember { mutableStateOf(initial?.snoozeMinutes ?: 5) }
    var group by remember { mutableStateOf(initial?.group ?: "Default") }
    var background by remember { mutableStateOf(initial?.background ?: "Default") }
    var openDialog by remember { mutableStateOf<String?>(null) }

    val soundLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val picked: Uri? = result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            if (picked != null) {
                soundUri = picked.toString()
                soundName = runCatching {
                    RingtoneManager.getRingtone(context, picked)?.getTitle(context)
                }.getOrNull()
            }
        }
    }

    val openDatePicker = {
        val cal = java.util.Calendar.getInstance()
        val dialog = android.app.DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                dates = dates + java.time.LocalDate.of(year, month + 1, dayOfMonth).toString()
                days = emptySet()
            },
            cal.get(java.util.Calendar.YEAR),
            cal.get(java.util.Calendar.MONTH),
            cal.get(java.util.Calendar.DAY_OF_MONTH)
        )
        dialog.datePicker.minDate = System.currentTimeMillis() - 60_000L
        dialog.show()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = if (initial == null) tr("Set alarm") else tr("Edit alarm"),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WheelPicker(
                    items = (1..12).map { it.toString() },
                    initialIndex = hour12 - 1,
                    modifier = Modifier.weight(1f),
                    onSelected = { hour12 = it + 1 }
                )
                Text(
                    text = ":",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                WheelPicker(
                    items = (0..59).map { String.format(Locale.US, "%02d", it) },
                    initialIndex = minute,
                    modifier = Modifier.weight(1f),
                    onSelected = { minute = it }
                )
                WheelPicker(
                    items = amPmItems(),
                    initialIndex = if (isPm) 1 else 0,
                    modifier = Modifier.weight(0.75f),
                    onSelected = { isPm = it == 1 }
                )
            }

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    DayCircles(days = days, onToggle = { day ->
                        dates = emptySet()
                        days = if (days.contains(day)) days - day else days + day
                    })
                }
                IconButton(onClick = { openDatePicker() }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_calendar),
                        contentDescription = tr("Pick dates"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (dates.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    dates.sorted().forEach { iso ->
                        AssistChip(
                            onClick = { dates = dates - iso },
                            label = { Text(chipDate(iso)) },
                            trailingIcon = {
                                Text("×", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            val ringtoneTitle = tr("Alarm sound")
            SettingRow(
                title = tr("Sound"),
                subtitle = soundName ?: tr("Default alarm sound"),
                onClick = {
                    val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, ringtoneTitle)
                        soundUri?.let {
                            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(it))
                        }
                    }
                    runCatching { soundLauncher.launch(intent) }
                }
            )

            SettingRow(
                title = tr("Vibration"),
                subtitle = if (vibrate) tr(vibrationPattern) else tr("Silent"),
                onClick = { openDialog = "vibration" },
                trailing = {
                    Switch(checked = vibrate, onCheckedChange = { vibrate = it })
                }
            )

            SettingRow(
                title = tr("Snooze"),
                subtitle = if (snoozeEnabled) tr("%d minutes", snoozeMinutes) else tr("Off"),
                onClick = { openDialog = "snooze" },
                trailing = {
                    Switch(checked = snoozeEnabled, onCheckedChange = { snoozeEnabled = it })
                }
            )

            SettingRow(
                title = tr("Alarm group"),
                subtitle = tr(group),
                onClick = { openDialog = "group" }
            )

            SettingRow(
                title = tr("Alarm background"),
                subtitle = tr(background),
                onClick = { openDialog = "background" }
            )

            Spacer(Modifier.height(14.dp))
            Text(
                text = tr("Mission to stop it"),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Maths mission"),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tr(if (mathEnabled) "On for this alarm" else "Off for this alarm"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = mathEnabled,
                    onCheckedChange = { on ->
                        mathEnabled = on
                        if (!on && mission == MissionType.MATH) mission = MissionType.TYPING
                    }
                )
            }
            Spacer(Modifier.height(6.dp))
            MissionType.entries.filter { it != MissionType.MATH || mathEnabled }.forEach { type ->
                FilterChip(
                    selected = mission == type,
                    onClick = { mission = type },
                    label = {
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Text(missionTitle(type), fontWeight = FontWeight.SemiBold)
                            Text(
                                missionBlurb(type),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                )
            }

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    val hour24 = (hour12 % 12) + if (isPm) 12 else 0
                    onSave(
                        Alarm(
                            id = initial?.id ?: UUID.randomUUID().toString(),
                            hour = hour24,
                            minute = minute,
                            label = initial?.label ?: "Wake up",
                            mission = mission,
                            days = days,
                            enabled = true,
                            soundUri = soundUri,
                            soundName = soundName,
                            vibrate = vibrate,
                            vibrationPattern = vibrationPattern,
                            snoozeMinutes = snoozeMinutes,
                            snoozeEnabled = snoozeEnabled,
                            group = group,
                            background = background,
                            dates = dates,
                            mathEnabled = mathEnabled
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    text = if (initial == null) tr("Save alarm") else tr("Save changes"),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    when (openDialog) {
        "snooze" -> OptionsDialog(
            title = "Snooze length",
            options = listOf("Off", "5 minutes", "10 minutes", "15 minutes", "20 minutes"),
            selected = if (snoozeEnabled) "$snoozeMinutes minutes" else "Off",
            onPick = { picked ->
                if (picked == "Off") {
                    snoozeEnabled = false
                } else {
                    snoozeEnabled = true
                    snoozeMinutes = picked.substringBefore(" ").toIntOrNull() ?: 5
                }
                openDialog = null
            },
            onDismiss = { openDialog = null }
        )

        "vibration" -> VibrationDialog(
            enabled = vibrate,
            pattern = vibrationPattern,
            onApply = { on, name ->
                vibrate = on
                vibrationPattern = name
                openDialog = null
            },
            onDismiss = { openDialog = null }
        )

        "group" -> OptionsDialog(
            title = "Alarm group",
            options = GROUPS,
            selected = group,
            onPick = {
                group = it
                openDialog = null
            },
            onDismiss = { openDialog = null }
        )

        "background" -> OptionsDialog(
            title = "Alarm background",
            options = BACKGROUNDS,
            selected = background,
            onPick = {
                background = it
                openDialog = null
            },
            onDismiss = { openDialog = null }
        )
    }
}

@Composable
private fun DayCircles(days: Set<Int>, onToggle: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        (1..7).forEach { day ->
            val letter = dayLetter(day)
            val on = days.contains(day)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (on) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .clickable { onToggle(day) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = letter,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                    color = if (on) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

@Composable
private fun SettingRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (trailing != null) {
            trailing()
        } else {
            Text(
                text = "›",
                fontSize = 22.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun OptionsDialog(
    title: String,
    options: List<String>,
    selected: String,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(tr(title)) },
        text = {
            Column {
                options.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onPick(option) }
                            .padding(vertical = 12.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr(option),
                            modifier = Modifier.weight(1f),
                            color = if (option == selected) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                        if (option == selected) {
                            Text(
                                text = "✓",
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(tr("Close")) }
        }
    )
}

@Composable
private fun SetupCard() {
    val context = LocalContext.current
    var refresh by remember { mutableStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh += 1
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
    val exactAllowed = AlarmScheduler.canScheduleExact(context)
    val fullScreenAllowed = canUseFullScreenIntent(context)

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { refresh += 1 }

    if (notificationsGranted && exactAllowed && fullScreenAllowed) {
        return
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = tr("Two quick permissions"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = tr("The alarm needs these to ring on time and to light up your lock screen."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            if (!notificationsGranted) {
                SetupRow(
                    text = tr("Allow notifications"),
                    action = tr("Allow"),
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )
            }
            if (!exactAllowed) {
                SetupRow(
                    text = tr("Allow alarms and reminders"),
                    action = tr("Open"),
                    onClick = { openExactAlarmSettings(context) }
                )
            }
            if (!fullScreenAllowed) {
                SetupRow(
                    text = tr("Allow full-screen alarm"),
                    action = tr("Open"),
                    onClick = { openFullScreenSettings(context) }
                )
            }
        }
    }
}

@Composable
private fun SetupRow(text: String, action: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        TextButton(onClick = onClick) { Text(action) }
    }
}

private fun canUseFullScreenIntent(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    return manager.canUseFullScreenIntent()
}

private fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    try {
        context.startActivity(
            Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:" + context.packageName)
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (t: Throwable) {
        try {
            context.startActivity(
                Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (ignored: Throwable) {
            // Nothing else to do.
        }
    }
}

private fun openFullScreenSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
    try {
        context.startActivity(
            Intent(
                Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                Uri.parse("package:" + context.packageName)
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (t: Throwable) {
        openExactAlarmSettings(context)
    }
}

@Composable
private fun VibrationDialog(
    enabled: Boolean,
    pattern: String,
    onApply: (Boolean, String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var on by remember { mutableStateOf(enabled) }
    var chosen by remember { mutableStateOf(pattern) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Vibration"),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (on) tr(chosen) else tr("Silent"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = on, onCheckedChange = { on = it })
                }

                Spacer(Modifier.height(12.dp))

                LazyColumn(modifier = Modifier.weight(1f)) {
                    item {
                        VibrationOption(
                            name = "Silent",
                            selected = !on,
                            onClick = { on = false }
                        )
                    }
                    items(VibrationPatterns.all) { option ->
                        VibrationOption(
                            name = option.name,
                            selected = on && chosen == option.name,
                            onClick = {
                                on = true
                                chosen = option.name
                                previewVibration(context, option.timings)
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text(tr("Cancel")) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onApply(on, chosen) },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) { Text(tr("Done")) }
                }
            }
        }
    }
}

@Composable
private fun VibrationOption(name: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onBackground
        )
    }
}

private fun previewVibration(context: Context, timings: LongArray) {
    val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        manager.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }
    try {
        device.vibrate(VibrationEffect.createWaveform(timings, -1))
    } catch (t: Throwable) {
        // Preview is best effort.
    }
}

private fun clockText(hour24: Int, minute: Int): Pair<String, String> {
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    val suffix = if (hour24 < 12) "AM" else "PM"
    return "$hour12:${String.format(Locale.US, "%02d", minute)}" to suffix
}

@Composable
private fun SettingsDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val light by ThemePrefs.light.collectAsStateWithLifecycle()
    val arabic by ThemePrefs.arabic.collectAsStateWithLifecycle()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(tr("Settings")) },
        text = {
            Column {
                Text(
                    text = tr("Theme"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Dark", "Light").forEach { option ->
                        FilterChip(
                            selected = (option == "Light") == light,
                            onClick = { ThemePrefs.setLight(context, option == "Light") },
                            label = { Text(tr(option)) }
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = tr("Language"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("English", "العربية").forEach { option ->
                        FilterChip(
                            selected = (option == "العربية") == arabic,
                            onClick = { ThemePrefs.setArabic(context, option == "العربية") },
                            label = { Text(tr(option)) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(tr("Close")) }
        }
    )
}
