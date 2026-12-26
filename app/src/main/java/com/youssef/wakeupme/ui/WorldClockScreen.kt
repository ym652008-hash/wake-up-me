package com.youssef.wakeupme.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.youssef.wakeupme.R
import com.youssef.wakeupme.data.AlarmStore
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val CATALOG = listOf(
    "Africa/Cairo", "Africa/Casablanca", "Africa/Lagos", "Africa/Nairobi", "Africa/Johannesburg",
    "Asia/Riyadh", "Asia/Dubai", "Asia/Kuwait", "Asia/Amman", "Asia/Beirut", "Asia/Baghdad",
    "Asia/Karachi", "Asia/Kolkata", "Asia/Jakarta", "Asia/Shanghai", "Asia/Tokyo", "Asia/Singapore",
    "Europe/London", "Europe/Paris", "Europe/Berlin", "Europe/Istanbul", "Europe/Moscow", "Europe/Madrid",
    "America/New_York", "America/Chicago", "America/Denver", "America/Los_Angeles",
    "America/Sao_Paulo", "America/Toronto",
    "Australia/Sydney", "Pacific/Auckland"
)

private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

fun cityName(zoneId: String): String =
    zoneId.substringAfterLast('/').replace('_', ' ')

@Composable
private fun offsetLabel(seconds: Int): String {
    if (seconds == 0) return tr("Same time")
    val sign = if (seconds > 0) "+" else "-"
    val total = abs(seconds)
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    return if (minutes == 0) "$sign${hours}h" else "$sign${hours}:${String.format(Locale.US, "%02d", minutes)}h"
}

@Composable
private fun dayLabel(offsetDays: Long): String = when {
    offsetDays > 0 -> tr("Tomorrow")
    offsetDays < 0 -> tr("Yesterday")
    else -> tr("Today")
}

@Composable
fun WorldClockScreen() {
    val cities by AlarmStore.cities.collectAsStateWithLifecycle()
    var now by remember { mutableStateOf(Instant.now()) }
    var adding by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            now = Instant.now()
            delay(1000L)
        }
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Column(modifier = Modifier.padding(top = 18.dp, bottom = 6.dp)) {
                    Text(
                        text = tr("World Clock"),
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = tr("Tap a city to add or remove it."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(cities, key = { it }) { zoneId ->
                CityRow(zoneId = zoneId, now = now, onRemove = {
                    AlarmStore.setCities(cities.filterNot { it == zoneId })
                })
            }

            item { Spacer(Modifier.height(96.dp)) }
        }

        FloatingActionButton(
            onClick = { adding = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = "Add a city")
        }
    }

    if (adding) {
        AddCityDialog(
            selected = cities,
            onToggle = { zoneId ->
                val next = if (cities.contains(zoneId)) cities.filterNot { it == zoneId }
                else cities + zoneId
                AlarmStore.setCities(next)
            },
            onDismiss = { adding = false }
        )
    }
}

@Composable
private fun CityRow(zoneId: String, now: Instant, onRemove: () -> Unit) {
    val zone = remember(zoneId) { ZoneId.of(zoneId) }
    val local = remember(now) { ZonedDateTime.now() }
    val there = remember(now, zoneId) { now.atZone(zone) }
    val offsetSeconds = remember(now, zoneId) {
        zone.rules.getOffset(now).totalSeconds - ZoneId.systemDefault().rules.getOffset(now).totalSeconds
    }
    val dayDiff = there.toLocalDate().toEpochDay() - local.toLocalDate().toEpochDay()

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(22.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = cityName(zoneId),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant,
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = offsetLabel(offsetSeconds),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = dayLabel(dayDiff),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = there.format(TIME_FORMAT),
                fontSize = 30.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(onClick = onRemove) {
                Icon(
                    painterResource(R.drawable.ic_close),
                    contentDescription = tr("Remove %s", cityName(zoneId)),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AddCityDialog(
    selected: List<String>,
    onToggle: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = tr("Cities"),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.height(380.dp)) {
                    items(CATALOG, key = { it }) { zoneId ->
                        val isOn = selected.contains(zoneId)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggle(zoneId) }
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = cityName(zoneId),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isOn) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isOn) tr("Added") else tr("Add"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text(tr("Done"))
                }
            }
        }
    }
}
