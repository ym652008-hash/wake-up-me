package com.youssef.wakeupme.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.youssef.wakeupme.data.TimerEngine
import java.util.Locale

@Composable
fun TimerScreen() {
    val state by TimerEngine.state.collectAsStateWithLifecycle()

    val settingUp = !state.running && state.remainingMs >= state.totalMs
    if (settingUp) {
        TimerSetup()
    } else {
        TimerRunning(
            remainingMs = state.remainingMs,
            totalMs = state.totalMs,
            running = state.running
        )
    }
}

@Composable
private fun TimerSetup() {
    val state by TimerEngine.state.collectAsStateWithLifecycle()
    var hours by remember { mutableStateOf((state.totalMs / 3_600_000L).toInt()) }
    var minutes by remember { mutableStateOf(((state.totalMs / 60_000L) % 60L).toInt()) }
    var seconds by remember { mutableStateOf(((state.totalMs / 1_000L) % 60L).toInt()) }

    val totalMs = (hours * 3600L + minutes * 60L + seconds) * 1000L

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(22.dp))
        Text(
            text = tr("Timer"),
            modifier = Modifier.fillMaxWidth(),
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = tr("Set a countdown. It rings when it reaches zero."),
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WheelPicker(
                items = (0..99).map { String.format(Locale.US, "%02d", it) },
                initialIndex = hours,
                modifier = Modifier.weight(1f),
                onSelected = { hours = it }
            )
            WheelPicker(
                items = (0..59).map { String.format(Locale.US, "%02d", it) },
                initialIndex = minutes,
                modifier = Modifier.weight(1f),
                onSelected = { minutes = it }
            )
            WheelPicker(
                items = (0..59).map { String.format(Locale.US, "%02d", it) },
                initialIndex = seconds,
                modifier = Modifier.weight(1f),
                onSelected = { seconds = it }
            )
        }

        Spacer(Modifier.height(18.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PresetButton("00:10:00") {
                hours = 0
                minutes = 10
                seconds = 0
            }
            PresetButton("00:30:00") {
                hours = 0
                minutes = 30
                seconds = 0
            }
            PresetButton("00:15:00") {
                hours = 0
                minutes = 15
                seconds = 0
            }
        }

        Spacer(Modifier.height(34.dp))

        Button(
            onClick = {
                if (totalMs > 0L) {
                    TimerEngine.setTotal(totalMs)
                    TimerEngine.start()
                }
            },
            modifier = Modifier.size(108.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Text(
                text = tr("Start"),
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PresetButton(label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun TimerRunning(remainingMs: Long, totalMs: Long, running: Boolean) {
    val progress = if (totalMs > 0L) {
        (remainingMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(18.dp))
        Text(
            text = tr("Timer"),
            modifier = Modifier.fillMaxWidth(),
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(Modifier.height(20.dp))

        Dial(
            modifier = Modifier.size(290.dp),
            progress = progress
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = formatCountdown(remainingMs),
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (running) tr("Running") else tr("Paused"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(30.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Button(
                onClick = { if (running) TimerEngine.pause() else TimerEngine.start() },
                modifier = Modifier.size(96.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    text = if (running) tr("Pause") else tr("Resume"),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            OutlinedButton(
                onClick = { TimerEngine.reset() },
                modifier = Modifier.size(96.dp),
                shape = CircleShape
            ) {
                Text(tr("Reset"), fontSize = 16.sp)
            }
        }

        Spacer(Modifier.height(20.dp))
        Text(
            text = tr("When the timer ends the alarm rings until you stop it."),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatCountdown(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}
