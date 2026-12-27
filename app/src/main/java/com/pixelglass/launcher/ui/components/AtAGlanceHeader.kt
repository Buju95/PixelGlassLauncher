package com.pixelglass.launcher.ui.components

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.pixelglass.launcher.system.SystemIntents
import com.pixelglass.launcher.ui.theme.liquidGlass
import java.text.DateFormat
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Date

/**
 * Pixel-inspired removable "At a Glance" header with three independently tappable segments:
 * Date (opens Calendar), Weather chip (opens Weather), and Alarm/Clock chip (opens Clock).
 * Updates purely via system broadcasts (zero polling) to protect LTPO OLED idle power.
 */
@Composable
fun AtAGlanceHeader(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var currentDate by remember { mutableStateOf(LocalDate.now()) }
    var currentTimeText by remember { mutableStateOf(formatCurrentTime()) }
    var nextAlarmText by remember { mutableStateOf(readNextAlarm(context)) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                currentDate = LocalDate.now()
                currentTimeText = formatCurrentTime()
                nextAlarmText = readNextAlarm(context)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED)
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    val dateLabel = remember(currentDate) {
        currentDate.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
    }
    val textShadow = remember {
        Shadow(
            color = Color.Black.copy(alpha = 0.45f),
            offset = Offset(0f, 2f),
            blurRadius = 8f,
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        Text(
            text = dateLabel,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.SemiBold,
                shadow = textShadow,
            ),
            color = Color.White,
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .clickable { SystemIntents.openCalendar(context) }
                .padding(horizontal = 4.dp, vertical = 2.dp),
        )
        Spacer(Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .liquidGlass(
                        cornerRadius = 20.dp,
                        shape = CircleShape,
                        elevation = 4.dp,
                        borderWidth = 0.8.dp,
                    )
                    .clickable { SystemIntents.openWeather(context) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.WbSunny,
                    contentDescription = "Weather",
                    tint = Color(0xFFFFD670),
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Weather",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = Color.White.copy(alpha = 0.94f),
                )
            }

            Row(
                modifier = Modifier
                    .liquidGlass(
                        cornerRadius = 20.dp,
                        shape = CircleShape,
                        elevation = 4.dp,
                        borderWidth = 0.8.dp,
                    )
                    .clickable { SystemIntents.openClock(context) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Alarm,
                    contentDescription = "Clock & Alarm",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = nextAlarmText ?: currentTimeText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = Color.White.copy(alpha = 0.94f),
                )
            }
        }
    }
}

private fun formatCurrentTime(): String =
    LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a"))

private fun readNextAlarm(context: Context): String? = runCatching {
    val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return null
    val alarmInfo = alarmManager.nextAlarmClock ?: return null
    DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(alarmInfo.triggerTime))
}.getOrNull()
