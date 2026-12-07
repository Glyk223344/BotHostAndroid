package com.bothost.app.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import com.bothost.app.service.BotHostService
import com.bothost.app.ui.theme.BotColors
import com.bothost.app.util.HostPrefs
import com.bothost.app.util.LocalAddress
import com.bothost.app.util.NetworkUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private fun openUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (e: ActivityNotFoundException) {
    }
}

@Composable
fun HostTab(
    pythonReady: Boolean,
    pythonError: String?,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val resumeTick by UiSignals.resume.collectAsState()
    val webPort by BotHostService.webPort.collectAsState()
    val webError by BotHostService.webError.collectAsState()

    var portText by rememberSaveable { mutableStateOf(HostPrefs.getWebPort(context).toString()) }
    var authEnabled by remember { mutableStateOf(HostPrefs.isWebAuthEnabled(context)) }
    var autoWeb by remember { mutableStateOf(HostPrefs.isAutoStartWeb(context)) }
    var pin by remember { mutableStateOf(HostPrefs.getWebPin(context)) }
    var showPin by rememberSaveable { mutableStateOf(false) }

    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    val ignoringBattery = remember(resumeTick) { pm.isIgnoringBatteryOptimizations(context.packageName) }
    val notificationsOn = remember(resumeTick) { NotificationManagerCompat.from(context).areNotificationsEnabled() }
    val addresses by produceState<List<LocalAddress>>(initialValue = emptyList(), webPort, resumeTick) {
        while (true) {
            value = withContext(Dispatchers.IO) { NetworkUtils.getLocalAddresses() }
            delay(5_000)
        }
    }

    val running = webPort != null
    val portValue = portText.toIntOrNull()
    val portValid = portValue != null && portValue in 1024..65535

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ---------------------------------------------------- веб-панель
        SectionCard(borderColor = if (running) BotColors.AccentEmerald.copy(alpha = 0.55f) else BotColors.BorderSubtle) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Wifi, contentDescription = null, tint = if (running) BotColors.AccentEmerald else BotColors.TextMuted)
                Spacer(Modifier.width(8.dp))
                Text("Веб-панель для ПК", fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                StatusChip(running)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Управляйте ботами с компьютера: запуск и остановка, логи, редактор кода, терминал, загрузка ZIP. " +
                    "Телефон и ПК должны быть в одной Wi-Fi сети.",
                color = BotColors.TextMuted, fontSize = 13.sp
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = portText,
                    onValueChange = { portText = it.filter(Char::isDigit).take(5) },
                    label = { Text("Порт") },
                    singleLine = true,
                    enabled = !running,
                    isError = !portValid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(120.dp)
                )
                Spacer(Modifier.width(12.dp))
                if (running) {
                    Button(
                        onClick = { BotHostService.toggleWeb(context, false) },
                        colors = ButtonDefaults.buttonColors(containerColor = BotColors.DangerCoral, contentColor = BotColors.TextPrimary)
                    ) { Text("Выключить") }
                } else {
                    Button(enabled = portValid, onClick = { BotHostService.toggleWeb(context, true, portValue ?: 8080) }) { Text("Включить") }
                }
            }
            if (!portValid) Text("Порт: от 1024 до 65535", color = BotColors.DangerCoral, fontSize = 12.sp)
            webError?.let { Text(it, color = BotColors.DangerCoral, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp)) }

            if (running) {
                Spacer(Modifier.height(10.dp))
                if (addresses.isEmpty()) {
                    Text("Не найден Wi-Fi адрес. Подключитесь к Wi-Fi или включите точку доступа.", color = BotColors.AccentAmber, fontSize = 13.sp)
                } else {
                    Text("Откройте в браузере на ПК:", color = BotColors.TextMuted, fontSize = 12.sp)
                    addresses.forEach { addr ->
                        val url = "http://${addr.ip}:$webPort"
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(url, color = BotColors.AccentSky, fontFamily = FontFamily.Monospace, fontSize = 15.sp, modifier = Modifier.weight(1f))
                            IconButton(onClick = { clipboard.setText(AnnotatedString(url)); onToast("Адрес скопирован") }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Копировать адрес", tint = BotColors.TextMuted)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

            // PIN
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Защита PIN-кодом", fontWeight = FontWeight.SemiBold)
                    Text(
                        if (authEnabled) "Без PIN панель не открывается" else "ОТКЛЮЧЕНА: любой в вашей сети может управлять ботами и выполнять код",
                        color = if (authEnabled) BotColors.TextMuted else BotColors.DangerCoral, fontSize = 12.sp
                    )
                }
                Switch(checked = authEnabled, onCheckedChange = { authEnabled = it; HostPrefs.setWebAuthEnabled(context, it) })
            }
            if (authEnabled) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (showPin) pin else "••••••",
                        fontFamily = FontFamily.Monospace, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                        color = BotColors.AccentEmerald, modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { showPin = !showPin }) {
                        Icon(if (showPin) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = "Показать PIN")
                    }
                    IconButton(onClick = { clipboard.setText(AnnotatedString(pin)); onToast("PIN скопирован") }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Копировать PIN")
                    }
                    IconButton(onClick = { pin = HostPrefs.regenerateWebPin(context); onToast("Новый PIN создан, старые сессии сброшены") }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Сгенерировать новый PIN")
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Включать панель при старте телефона", fontSize = 13.sp, color = BotColors.TextMuted, modifier = Modifier.weight(1f))
                Switch(checked = autoWeb, onCheckedChange = { autoWeb = it; HostPrefs.setAutoStartWeb(context, it) })
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Связь по обычному HTTP внутри локальной сети: используйте только домашнюю или доверенную Wi-Fi.",
                color = BotColors.TextMuted, fontSize = 11.sp
            )
        }

        // ---------------------------------------------------- Python
        SectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Memory, contentDescription = null, tint = BotColors.AccentSky)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("Python 3.11", fontWeight = FontWeight.Bold)
                    Text(
                        when {
                            pythonError != null -> "Ошибка запуска: $pythonError"
                            pythonReady -> "Интерпретатор запущен"
                            else -> "Загружается…"
                        },
                        color = if (pythonError != null) BotColors.DangerCoral else BotColors.TextMuted, fontSize = 12.sp
                    )
                }
            }
        }

        // ---------------------------------------------------- батарея и уведомления
        SectionCard(borderColor = if (ignoringBattery) BotColors.BorderSubtle else BotColors.AccentAmber.copy(alpha = 0.6f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.BatteryChargingFull, contentDescription = null, tint = if (ignoringBattery) BotColors.AccentEmerald else BotColors.AccentAmber)
                Spacer(Modifier.width(8.dp))
                Text("Работа в фоне", fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                if (ignoringBattery) "Оптимизация батареи отключена для BotHost - система не будет усыплять ботов."
                else "Включена оптимизация батареи: Android может остановить ботов при выключенном экране. Рекомендуем отключить.",
                color = BotColors.TextMuted, fontSize = 13.sp
            )
            if (!ignoringBattery) {
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    try {
                        context.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                            data = Uri.parse("package:${context.packageName}")
                        })
                    } catch (e: Exception) {
                        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                    }
                }) { Text("Отключить оптимизацию") }
            }
            if (!notificationsOn) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                Text(
                    "Уведомления выключены. Служба продолжит работать, но на новых Android без заметного уведомления её проще «убить».",
                    color = BotColors.AccentAmber, fontSize = 13.sp
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = {
                    val i = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    }
                    try { context.startActivity(i) } catch (e: Exception) { }
                }) { Text("Открыть настройки уведомлений") }
            }
        }

        SectionCard {
            Text("Бот сам останавливается через время?", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                "Некоторые оболочки (Xiaomi/MIUI, Huawei, Oppo/Realme, Samsung, Vivo) дополнительно убивают фоновые приложения. " +
                    "Разрешите BotHost «Автозапуск», выберите «Без ограничений» в настройках батареи и закрепите приложение в списке недавних.",
                color = BotColors.TextMuted, fontSize = 13.sp
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { openUrl(context, "https://dontkillmyapp.com/") }) {
                Text("Инструкции для ${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }}")
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun StatusChip(running: Boolean) {
    val color = if (running) BotColors.AccentEmerald else BotColors.TextMuted
    Surface(color = color.copy(alpha = 0.16f), shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)) {
        Text(
            if (running) "включена" else "выключена",
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color
        )
    }
}
