package com.bothost.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bothost.app.model.BotProject
import com.bothost.app.model.BotRuntimeInfo
import com.bothost.app.model.BotStatus
import com.bothost.app.ui.theme.BotColors

/** Все действия над ботом собраны в одном месте, чтобы не тащить десяток лямбд через каждый экран. */
class BotActions(
    val onStart: (BotProject) -> Unit,
    val onStop: (BotProject) -> Unit,
    val onRestart: (BotProject) -> Unit,
    val onForceStop: (BotProject) -> Unit,
    val onOpenLogs: (BotProject) -> Unit,
    val onOpenFiles: (BotProject) -> Unit,
    val onEditEnv: (BotProject) -> Unit,
    val onRename: (BotProject) -> Unit,
    val onPickEntry: (BotProject) -> Unit,
    val onUpdateZip: (BotProject) -> Unit,
    val onExport: (BotProject) -> Unit,
    val onInstallDeps: (BotProject) -> Unit,
    val onDelete: (BotProject) -> Unit,
    val onToggleAutoStart: (BotProject, Boolean) -> Unit,
    val onToggleAutoRestart: (BotProject, Boolean) -> Unit,
    val onToggleAutoDeps: (BotProject, Boolean) -> Unit
)

@Composable
fun BotsTab(
    bots: List<BotProject>,
    statuses: Map<String, BotStatus>,
    runtime: Map<String, BotRuntimeInfo>,
    pythonReady: Boolean,
    pythonError: String?,
    actions: BotActions,
    onImport: () -> Unit,
    onStopAll: () -> Unit
) {
    if (bots.isEmpty()) {
        EmptyBots(pythonReady, pythonError, onImport)
        return
    }
    val aliveCount = bots.count { statuses[it.id]?.isAlive == true }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SummaryCard(bots.size, aliveCount, pythonReady, pythonError, onStopAll)
        }
        items(bots, key = { it.id }) { bot ->
            BotCard(bot, statuses[bot.id] ?: BotStatus.STOPPED, runtime[bot.id], actions)
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun EmptyBots(pythonReady: Boolean, pythonError: String?, onImport: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.SmartToy, contentDescription = null, tint = BotColors.AccentEmerald, modifier = Modifier.size(72.dp))
        Spacer(Modifier.height(16.dp))
        Text("Ботов пока нет", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            "Загрузите ZIP-архив с проектом бота или одиночный файл .py. " +
                "Файл запуска определится автоматически, зависимости из requirements.txt поставятся сами.",
            color = BotColors.TextMuted, fontSize = 14.sp
        )
        Spacer(Modifier.height(20.dp))
        Button(onClick = onImport) {
            Icon(Icons.Default.UploadFile, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Загрузить бота")
        }
        if (!pythonReady) {
            Spacer(Modifier.height(16.dp))
            PythonNote(pythonError)
        }
    }
}

@Composable
private fun PythonNote(error: String?) {
    if (error != null) {
        Text("Python не запустился: $error", color = BotColors.DangerCoral, fontSize = 12.sp)
    } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
            Text("Python загружается (первый запуск занимает несколько секунд)…", color = BotColors.TextMuted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun SummaryCard(total: Int, alive: Int, pythonReady: Boolean, pythonError: String?, onStopAll: () -> Unit) {
    SectionCard(containerColor = BotColors.SurfaceElevated) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Ботов: $total · в работе: $alive", fontWeight = FontWeight.SemiBold)
                Text(
                    if (alive > 0) "Хост держит телефон активным, пока боты работают" else "Нажмите «Запуск» на карточке бота",
                    color = BotColors.TextMuted, fontSize = 12.sp
                )
            }
            if (alive > 0) {
                TextButton(onClick = onStopAll) { Text("Остановить всех", color = BotColors.DangerCoral) }
            }
        }
        if (!pythonReady) {
            Spacer(Modifier.height(8.dp))
            PythonNote(pythonError)
        }
    }
}

@Composable
private fun BotCard(bot: BotProject, status: BotStatus, info: BotRuntimeInfo?, actions: BotActions) {
    val border = when (status) {
        BotStatus.RUNNING -> BotColors.AccentEmerald.copy(alpha = 0.55f)
        BotStatus.ERROR -> BotColors.DangerCoral.copy(alpha = 0.6f)
        else -> BotColors.BorderSubtle
    }
    SectionCard(borderColor = border) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(bot.name, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("▸ ${bot.entryFile}", color = BotColors.TextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            StatusPill(status)
            BotMenu(bot, actions)
        }

        val runningInfo = status == BotStatus.RUNNING && info != null && info.startedAt > 0
        if (runningInfo || (info != null && (info.restarts > 0 || info.lastExit.isNotEmpty()))) {
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (runningInfo) UptimeText(info!!.startedAt)
                if (info != null && info.restarts > 0) {
                    Text("перезапусков: ${info.restarts}", fontSize = 12.sp, color = BotColors.AccentAmber)
                }
                if (status != BotStatus.RUNNING && info != null && info.lastExit.isNotEmpty()) {
                    Text(
                        "последний выход: ${info.lastExit}", fontSize = 12.sp,
                        color = if (status == BotStatus.ERROR) BotColors.DangerCoral else BotColors.TextMuted
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        SwitchRow("Автозапуск при включении телефона", bot.autoStartOnBoot) { actions.onToggleAutoStart(bot, it) }
        SwitchRow("Авторестарт при падении (с нарастающей паузой)", bot.autoRestartOnCrash) { actions.onToggleAutoRestart(bot, it) }
        SwitchRow("Ставить пакеты из requirements.txt", bot.autoInstallDeps) { actions.onToggleAutoDeps(bot, it) }

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            when (status) {
                BotStatus.STOPPED, BotStatus.ERROR -> Button(onClick = { actions.onStart(bot) }) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Запуск")
                }
                BotStatus.STOPPING -> OutlinedButton(onClick = { actions.onForceStop(bot) }) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = BotColors.DangerCoral, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Принудительно", color = BotColors.DangerCoral)
                }
                else -> Button(
                    onClick = { actions.onStop(bot) },
                    colors = ButtonDefaults.buttonColors(containerColor = BotColors.DangerCoral, contentColor = BotColors.TextPrimary)
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Стоп")
                }
            }
            FilledTonalIconButton(onClick = { actions.onRestart(bot) }, enabled = status != BotStatus.STOPPING) {
                Icon(Icons.Default.RestartAlt, contentDescription = "Перезапустить")
            }
            Spacer(Modifier.weight(1f))
            OutlinedButton(onClick = { actions.onOpenLogs(bot) }, contentPadding = PaddingValues(horizontal = 12.dp)) {
                Text("Логи")
            }
            OutlinedButton(onClick = { actions.onOpenFiles(bot) }, contentPadding = PaddingValues(horizontal = 12.dp)) {
                Text("Файлы")
            }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, fontSize = 13.sp, color = BotColors.TextMuted, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange, modifier = Modifier.scale(0.8f))
    }
}

@Composable
private fun MenuEntry(text: String, icon: ImageVector, danger: Boolean = false, onClick: () -> Unit) {
    val tint = if (danger) BotColors.DangerCoral else BotColors.TextMuted
    DropdownMenuItem(
        text = { Text(text, color = if (danger) BotColors.DangerCoral else BotColors.TextPrimary) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = tint) },
        onClick = onClick
    )
}

@Composable
private fun BotMenu(bot: BotProject, actions: BotActions) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Default.MoreVert, contentDescription = "Меню") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            MenuEntry("Редактировать .env (токен)", Icons.Default.Key) { open = false; actions.onEditEnv(bot) }
            MenuEntry("Переименовать", Icons.Default.Edit) { open = false; actions.onRename(bot) }
            MenuEntry("Выбрать файл запуска", Icons.Default.Code) { open = false; actions.onPickEntry(bot) }
            MenuEntry("Установить зависимости", Icons.Default.Download) { open = false; actions.onInstallDeps(bot) }
            MenuEntry("Обновить код из ZIP", Icons.Default.Refresh) { open = false; actions.onUpdateZip(bot) }
            MenuEntry("Экспорт в ZIP (бэкап)", Icons.Default.Share) { open = false; actions.onExport(bot) }
            HorizontalDivider()
            MenuEntry("Удалить бота", Icons.Default.Delete, danger = true) { open = false; actions.onDelete(bot) }
        }
    }
}
