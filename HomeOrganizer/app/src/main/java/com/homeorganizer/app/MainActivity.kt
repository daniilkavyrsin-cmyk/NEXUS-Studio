package com.homeorganizer.app

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.SettingsAccessibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class AppEntry(val label: String, val packageName: String, val category: String)

class MainActivity : ComponentActivity() {
    private val prefs by lazy { getSharedPreferences("home_organizer", Context.MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HomeOrganizerScreen() }
    }

    private fun loadApps(): List<AppEntry> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .mapNotNull { resolve ->
                val info = resolve.activityInfo.applicationInfo
                if (info.packageName == packageName) return@mapNotNull null
                val label = resolve.loadLabel(packageManager)?.toString()?.trim().orEmpty()
                if (label.isBlank()) return@mapNotNull null
                AppEntry(label, info.packageName, categorize(label, info.category))
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    private fun categorize(label: String, appCategory: Int): String {
        val s = label.lowercase()
        if (appCategory == android.content.pm.ApplicationInfo.CATEGORY_GAME ||
            listOf("game", "игр", "play games", "steam").any { s.contains(it) }) return "Игры"
        if (listOf("telegram", "whatsapp", "viber", "signal", "discord", "messenger", "сообщ").any { s.contains(it) }) return "Общение"
        if (listOf("instagram", "tiktok", "facebook", "vk", "вконтакте", "youtube", "reddit", "threads").any { s.contains(it) }) return "Соцсети и видео"
        if (listOf("camera", "камера", "gallery", "галере", "photos", "фото", "editor", "редактор").any { s.contains(it) }) return "Фото и видео"
        if (listOf("bank", "банк", "pay", "wallet", "кошел", "finance", "финанс").any { s.contains(it) }) return "Финансы"
        if (listOf("chrome", "browser", "браузер", "firefox", "maps", "карты", "weather", "погод").any { s.contains(it) }) return "Интернет и сервисы"
        if (listOf("settings", "настрой", "file", "провод", "manager", "очист", "security", "безопас").any { s.contains(it) }) return "Инструменты"
        return "Остальное"
    }

    private fun isAccessibilityEnabled(): Boolean {
        val manager = getSystemService(ACCESSIBILITY_SERVICE) as AccessibilityManager
        val expected = ComponentName(this, OrganizerAccessibilityService::class.java)
        return manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { it.resolveInfo.serviceInfo.let { si -> si.packageName == expected.packageName && si.name == expected.className } }
    }

    @Composable
    private fun HomeOrganizerScreen() {
        val apps = remember { loadApps() }
        val grouped = remember(apps) { apps.groupBy { it.category }.toSortedMap() }
        var enabled by remember { mutableStateOf(isAccessibilityEnabled()) }
        var message by remember { mutableStateOf("Рабочий стол останется стандартным. Приложение только помогает разложить значки.") }
        val pairs = remember(apps) {
            grouped.values.mapNotNull { list ->
                if (list.size >= 2) listOf(list[0].label, list[1].label) else null
            }
        }
        MaterialTheme(
            colorScheme = darkColorScheme(
                primary = Color(0xFFC9B7FF),
                secondary = Color(0xFF9ADFD5),
                background = Color(0xFF101116),
                surface = Color(0xFF1B1D25),
                onBackground = Color(0xFFF2F0F7),
                onSurface = Color(0xFFF2F0F7)
            )
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF101116)) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color(0xFF222033), Color(0xFF101116))))
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.GridView, null, tint = Color(0xFFC9B7FF), modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Home Organizer", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                            Text("Умный порядок на рабочем столе", color = Color(0xFFB7B4C4), fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCard("Приложения", apps.size.toString(), Modifier.weight(1f))
                        StatCard("Категории", grouped.size.toString(), Modifier.weight(1f))
                        StatCard("Папки", pairs.size.toString(), Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(16.dp))
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF292638)), shape = RoundedCornerShape(20.dp)) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.SettingsAccessibility, null, tint = Color(0xFF9ADFD5))
                                Spacer(Modifier.width(8.dp))
                                Text(if (enabled) "Автоматизация включена" else "Нужно разрешение", fontWeight = FontWeight.SemiBold)
                            }
                            Spacer(Modifier.height(7.dp))
                            Text(message, color = Color(0xFFC2BECE), fontSize = 13.sp)
                            if (!enabled) {
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Открыть специальные возможности") }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Предлагаемая структура", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.weight(1f))
                        Text("${apps.size} прилож.", color = Color(0xFFAAA6B8), fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        grouped.forEach { (category, entries) ->
                            item(key = category) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1D25)),
                                    shape = RoundedCornerShape(15.dp)
                                ) {
                                    Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Folder, null, tint = Color(0xFFC9B7FF))
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(category, fontWeight = FontWeight.Medium)
                                            Text(entries.joinToString(" · ") { it.label }, color = Color(0xFFAAA6B8), fontSize = 12.sp, maxLines = 2)
                                        }
                                        Text(entries.size.toString(), color = Color(0xFF9ADFD5))
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            enabled = isAccessibilityEnabled()
                            if (!enabled) {
                                message = "Сначала включи службу Home Organizer в специальных возможностях."
                            } else if (pairs.isEmpty()) {
                                message = "Не нашлось категорий хотя бы с двумя приложениями."
                            } else {
                                val encoded = pairs.joinToString("\n") { "${it[0]}\t${it[1]}" }
                                prefs.edit().putString("pairs", encoded).putString("action", "organize").apply()
                                message = "Команда отправлена. Перехожу на рабочий стол. Значки должны быть на видимой странице."
                                startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        shape = RoundedCornerShape(17.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Навести порядок", fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        "Первая версия: создаёт папки из пар приложений, которые уже находятся на текущей странице рабочего стола. Перед запуском проверь раскладку.",
                        color = Color(0xFF8F8B9D), fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }
    }

    @Composable
    private fun StatCard(title: String, value: String, modifier: Modifier = Modifier) {
        Card(modifier, colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1D25)), shape = RoundedCornerShape(15.dp)) {
            Column(Modifier.padding(12.dp)) {
                Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC9B7FF))
                Text(title, color = Color(0xFFAAA6B8), fontSize = 11.sp)
            }
        }
    }
}
