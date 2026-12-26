package com.youssef.wakeupme.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

private data class Question(val text: String, val answer: Int)

private fun newQuestion(): Question {
    return when (Random.nextInt(3)) {
        0 -> {
            val a = Random.nextInt(11, 50)
            val b = Random.nextInt(11, 50)
            Question("$a + $b", a + b)
        }
        1 -> {
            val a = Random.nextInt(40, 100)
            val b = Random.nextInt(11, a - 5)
            Question("$a - $b", a - b)
        }
        else -> {
            val a = Random.nextInt(3, 10)
            val b = Random.nextInt(3, 10)
            Question("$a × $b", a * b)
        }
    }
}

/** Three sums before the alarm gives up. */
@Composable
fun MathMission(onDone: () -> Unit) {
    val total = 3
    var question by remember { mutableStateOf(newQuestion()) }
    var typed by remember { mutableStateOf("") }
    var solved by remember { mutableStateOf(0) }
    var wrong by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = tr("Solve %d sums to stop the alarm", total),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = tr("%d / %d done", solved.coerceAtMost(total), total),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.secondary
        )
        Spacer(Modifier.height(18.dp))
        Text(
            text = question.text,
            fontSize = 52.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = typed.ifEmpty { "—" },
            fontSize = 34.sp,
            fontWeight = FontWeight.Medium,
            color = if (wrong) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (wrong) tr("Not right. Try again.") else " ",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error
        )
        Spacer(Modifier.height(14.dp))

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("Clear", "0", "Enter")
        )
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { key ->
                    Button(
                        onClick = {
                            when (key) {
                                "Clear" -> {
                                    typed = ""
                                    wrong = false
                                }
                                "Enter" -> {
                                    if (typed.isNotEmpty() && typed.toIntOrNull() == question.answer) {
                                        val next = solved + 1
                                        solved = next
                                        typed = ""
                                        wrong = false
                                        if (next >= total) onDone() else question = newQuestion()
                                    } else {
                                        wrong = true
                                        typed = ""
                                    }
                                }
                                else -> {
                                    if (typed.length < 4) typed += key
                                    wrong = false
                                }
                            }
                        },
                        modifier = Modifier.weight(1f).height(58.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Text(
                            text = when (key) {
                                "Clear" -> tr("Clear")
                                "Enter" -> tr("Enter")
                                else -> key
                            },
                            fontSize = if (key.length > 1) 15.sp else 22.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}


private fun normalise(text: String): String =
    text.trim().lowercase().replace(Regex("\\s+"), " ")

/** Copy the sentence exactly. Case and extra spaces do not count. */
@Composable
fun TypingMission(onDone: () -> Unit) {
    val sentences = typingSentences()
    var index by remember { mutableStateOf(Random.nextInt(sentences.size)) }
    var typed by remember { mutableStateOf("") }
    val target = sentences[index % sentences.size]
    val matches = normalise(typed) == normalise(target)

    LaunchedEffect(matches) {
        if (matches) onDone()
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = tr("Type this sentence exactly"),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(18.dp))
                .padding(18.dp)
        ) {
            Text(
                text = target,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = typed,
            onValueChange = { typed = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(tr("Type here")) },
            minLines = 2,
            shape = RoundedCornerShape(16.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = if (matches) tr("Correct") else tr("%d of %d characters", typed.length, target.length),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = {
            typed = ""
            index = (index + 1) % sentences.size
        }) {
            Text(
                text = tr("Give me another sentence"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

/** Shake the phone until the bar fills. */
@Composable
fun ShakeMission(target: Int, onDone: () -> Unit) {
    val context = LocalContext.current
    var shakes by remember { mutableStateOf(0) }
    val needed = target.coerceAtLeast(5)

    DisposableEffect(Unit) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        var lastShake = 0L
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val force = sqrt((x * x + y * y + z * z).toDouble()).toFloat()
                val now = System.currentTimeMillis()
                if (abs(force) > 13f && now - lastShake > 220L) {
                    lastShake = now
                    shakes += 1
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (sensor != null) {
            manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        }
        onDispose { manager.unregisterListener(listener) }
    }

    LaunchedEffect(shakes) {
        if (shakes >= needed) onDone()
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = tr("Shake the phone to stop the alarm"),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
        Box(
            modifier = Modifier.size(160.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${shakes.coerceAtMost(needed)}",
                fontSize = 64.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Text(
            text = tr("of %d shakes", needed),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))
        LinearProgressIndicator(
            progress = { (shakes.toFloat() / needed.toFloat()).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(10.dp),
            color = MaterialTheme.colorScheme.secondary
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = tr("Hold the phone and shake it firmly, back and forth."),
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
