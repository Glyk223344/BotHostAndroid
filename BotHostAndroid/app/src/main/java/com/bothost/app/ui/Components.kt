package com.bothost.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bothost.app.model.BotStatus
import com.bothost.app.ui.theme.BotColors
import kotlinx.coroutines.delay

fun statusLabel(status: BotStatus): String = when (status) {
    BotStatus.STOPPED -> "Остановлен"
    BotStatus.INSTALLING -> "Установка пакетов"
    BotStatus.RUNNING -> "Работает"
    BotStatus.RESTARTING -> "Перезапуск"
    BotStatus.STOPPING -> "Останавливается"
    BotStatus.ERROR -> "Ошибка"
}

fun statusColor(status: BotStatus): Color = when (status) {
    BotStatus.RUNNING -> BotColors.AccentEmerald
    BotStatus.ERROR -> BotColors.DangerCoral
    BotStatus.INSTALLING, BotStatus.RESTARTING, BotStatus.STOPPING -> BotColors.AccentAmber
    BotStatus.STOPPED -> BotColors.TextMuted
}

fun formatDuration(ms: Long): String {
    val s = (if (ms < 0) 0 else ms) / 1000
    val d = s / 86_400
    val h = s % 86_400 / 3_600
    val m = s % 3_600 / 60
    return when {
        d > 0 -> "${d}д ${h}ч ${m}м"
        h > 0 -> "${h}ч ${m}м"
        m > 0 -> "${m}м ${s % 60}с"
        else -> "${s}с"
    }
}

fun formatSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes Б"
    bytes < 1024 * 1024 -> "%.1f КБ".format(bytes / 1024.0)
    else -> "%.1f МБ".format(bytes / 1024.0 / 1024.0)
}

/** Цвет строки лога по содержимому: ошибки красным, предупреждения жёлтым, служебные голубым. */
fun logLineColor(line: String): Color {
    val l = line.lowercase()
    return when {
        "traceback" in l || "error" in l || "exception" in l || "ошибка" in l || "✗" in l || "critical" in l -> BotColors.LogError
        "warn" in l || "подсказка" in l || "перезапуск" in l || "остановка" in l -> BotColors.LogWarn
        "] запуск" in l || "] бот " in l || "] .env" in l || "зависимост" in l || "] проверка" in l -> BotColors.LogSystem
        else -> BotColors.LogDefault
    }
}

@Composable
fun StatusPill(status: BotStatus, modifier: Modifier = Modifier) {
    val color = statusColor(status)
    Surface(color = color.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp), modifier = modifier) {
        Text(
            text = statusLabel(status),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

/** Живой счётчик аптайма: обновляется раз в секунду, перерисовывает только себя. */
@Composable
fun UptimeText(startedAt: Long, modifier: Modifier = Modifier, color: Color = BotColors.TextMuted) {
    val now by produceState(initialValue = System.currentTimeMillis(), startedAt) {
        while (true) {
            value = System.currentTimeMillis()
            delay(1000)
        }
    }
    Text("аптайм ${formatDuration(now - startedAt)}", fontSize = 12.sp, color = color, modifier = modifier)
}

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    borderColor: Color = BotColors.BorderSubtle,
    containerColor: Color = BotColors.SurfaceCard,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), content = content)
    }
}
