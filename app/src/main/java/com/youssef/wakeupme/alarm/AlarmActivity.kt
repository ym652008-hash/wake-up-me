package com.youssef.wakeupme.alarm

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.youssef.wakeupme.R
import com.youssef.wakeupme.data.Alarm
import com.youssef.wakeupme.data.AlarmStore
import com.youssef.wakeupme.data.MissionType
import com.youssef.wakeupme.data.ThemePrefs
import com.youssef.wakeupme.data.TimerEngine
import com.youssef.wakeupme.ui.LocalArabic
import com.youssef.wakeupme.ui.MathMission
import com.youssef.wakeupme.ui.ShakeMission
import com.youssef.wakeupme.ui.TypingMission
import com.youssef.wakeupme.ui.longDateLabel
import com.youssef.wakeupme.ui.theme.WakeUpMeTheme
import com.youssef.wakeupme.ui.tr
import java.util.Locale

/**
 * The screen that comes up over the lock screen. The alarm keeps ringing until
 * the mission in the alarm's settings is finished.
 */
class AlarmActivity : ComponentActivity() {

    companion object {
        fun intentFor(context: Context, alarmId: String?, isTimer: Boolean): Intent =
            Intent(context, AlarmActivity::class.java)
                .putExtra(AlarmService.EXTRA_ALARM_ID, alarmId)
                .putExtra(AlarmService.EXTRA_IS_TIMER, isTimer)
    }

    private var launch by mutableStateOf<Pair<String?, Boolean>>(null to false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AlarmStore.init(this)
        ThemePrefs.init(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
        )

        launch = readIntent(intent)
        setContent {
            val light by ThemePrefs.light.collectAsStateWithLifecycle()
            val arabic by ThemePrefs.arabic.collectAsStateWithLifecycle()
            WakeUpMeTheme(darkTheme = !light) {
                CompositionLocalProvider(
                    LocalArabic provides arabic,
                    LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    val (alarmId, isTimer) = launch
                    AlarmGate(
                        alarmId = alarmId,
                        isTimer = isTimer,
                        onFinished = { finishAlarm(alarmId) },
                        onSnooze = { minutes -> snoozeAlarm(alarmId, minutes) }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launch = readIntent(intent)
    }

    private fun readIntent(intent: Intent?): Pair<String?, Boolean> =
        intent?.getStringExtra(AlarmService.EXTRA_ALARM_ID) to
            (intent?.getBooleanExtra(AlarmService.EXTRA_IS_TIMER, false) ?: false)

    private fun snoozeAlarm(alarmId: String?, minutes: Int) {
        AlarmService.stop(this)
        val alarm = AlarmStore.alarm(alarmId)
        if (alarm != null) {
            if (alarm.snoozeMinutes != minutes) {
                AlarmStore.save(alarm.copy(snoozeMinutes = minutes))
            }
            AlarmScheduler.snooze(this, alarm, minutes)
        }
        TimerEngine.clearAfterRing()
        finishAndRemoveTask()
    }

    private fun finishAlarm(alarmId: String?) {
        AlarmService.stop(this)
        if (alarmId != null) {
            val alarm = AlarmStore.alarm(alarmId)
            if (alarm != null) {
                val today = java.time.LocalDate.now().toString()
                if (alarm.dates.isNotEmpty()) {
                    // A date alarm loses today's date once it has rung.
                    val remaining = alarm.dates - today
                    if (remaining.isEmpty()) {
                        AlarmStore.setEnabled(alarmId, false)
                    } else {
                        val updated = alarm.copy(dates = remaining)
                        AlarmStore.save(updated)
                        AlarmScheduler.schedule(this, updated)
                    }
                } else if (alarm.isRepeating) {
                    AlarmScheduler.schedule(this, alarm)
                } else {
                    AlarmStore.setEnabled(alarmId, false)
                }
            }
        }
        TimerEngine.clearAfterRing()
        finishAndRemoveTask()
    }
}

@Composable
private fun AlarmGate(
    alarmId: String?,
    isTimer: Boolean,
    onFinished: () -> Unit,
    onSnooze: (Int) -> Unit
) {
    val alarms by AlarmStore.alarms.collectAsStateWithLifecycle()
    val alarm: Alarm? = alarms.firstOrNull { it.id == alarmId }
    var done by remember { mutableStateOf(false) }
    var solved by remember { mutableStateOf(isTimer || alarmId == null) }
    var hint by remember { mutableStateOf(false) }
    var snoozeMinutes by remember { mutableStateOf(alarm?.snoozeMinutes ?: 5) }
    val context = LocalContext.current

    // The back gesture must not dismiss a ringing alarm.
    BackHandler(enabled = !done) { }

    val finish = {
        if (!done) {
            done = true
            onFinished()
        }
    }

    val background = when (alarm?.background) {
        "Forest" -> Color(0xFF0B1A13)
        "Night" -> Color(0xFF0A0F1E)
        "Warm" -> Color(0xFF1A1109)
        else -> MaterialTheme.colorScheme.background
    }

    // A maths mission that this alarm has switched off falls back to typing.
    val mission: MissionType? = when {
        alarm == null -> null
        alarm.mission == MissionType.MATH && !alarm.mathEnabled -> MissionType.TYPING
        else -> alarm.mission
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (isTimer) tr("TIME'S UP") else tr("WAKE UP ME"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary,
                letterSpacing = 4.sp
            )
            Spacer(Modifier.height(14.dp))

            // The alarm time inside a rounded outlined box, day and date under it.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(28.dp)
                    )
                    .padding(vertical = 24.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isTimer) tr("Time's up") else (alarm?.let { clockText(it.hour, it.minute) } ?: tr("Alarm")),
                    fontSize = if (isTimer) 44.sp else 60.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (isTimer) tr("Your countdown has finished.") else longDateLabel(System.currentTimeMillis()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                if (!isTimer && alarm != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = tr(alarm.label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            when {
                mission == null -> {
                    Text(
                        text = tr("This alarm is no longer in the list."),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
                mission == MissionType.MATH -> MathMission(onDone = { solved = true })
                mission == MissionType.TYPING -> TypingMission(onDone = { solved = true })
                else -> ShakeMission(
                    target = alarm?.shakeTarget ?: 25,
                    onDone = { solved = true }
                )
            }

            Spacer(Modifier.height(26.dp))

            // The round dismiss button: it only works once the mission is done.
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(
                        if (solved) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .clickable {
                        if (solved) {
                            finish()
                        } else {
                            hint = true
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = tr("Dismiss"),
                    tint = if (solved) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(34.dp)
                )
            }

            if (!solved) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = tr("Finish the mission to stop the alarm"),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (hint) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            if (!isTimer && alarm != null && alarm.snoozeEnabled) {
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { snoozeMinutes = (snoozeMinutes - 1).coerceAtLeast(1) }) {
                        Text("−", fontSize = 22.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Text(
                        text = tr("Snooze %d minutes", snoozeMinutes),
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .clickable { onSnooze(snoozeMinutes) }
                            .padding(horizontal = 6.dp)
                    )
                    IconButton(onClick = { snoozeMinutes = (snoozeMinutes + 1).coerceAtMost(30) }) {
                        Text("+", fontSize = 22.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = tr("This alarm only stops when the mission is done."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun clockText(hour24: Int, minute: Int): String {
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return "$hour12:${String.format(Locale.US, "%02d", minute)}"
}
