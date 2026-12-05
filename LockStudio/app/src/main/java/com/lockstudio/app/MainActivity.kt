package com.lockstudio.app

import android.app.WallpaperManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { LockStudioApp() }
    }
}

private val palette = listOf(
    Color(0xFF6750A4), Color(0xFF006B5F), Color(0xFF386A20),
    Color(0xFF0061A4), Color(0xFF9C4146), Color(0xFF665A3E)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LockStudioApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("lockstudio", 0) }
    var accentIndex by remember { mutableIntStateOf(prefs.getInt("accent", 0).coerceIn(0, palette.lastIndex)) }
    var clockSize by remember { mutableFloatStateOf(prefs.getFloat("clockSize", 66f).coerceIn(42f, 90f)) }
    var clockStyle by remember { mutableStateOf(prefs.getString("clockStyle", "Округлый") ?: "Округлый") }
    var showDate by remember { mutableStateOf(prefs.getBoolean("date", true)) }
    var showBattery by remember { mutableStateOf(prefs.getBoolean("battery", true)) }
    var showWeather by remember { mutableStateOf(prefs.getBoolean("weather", false)) }
    var tab by remember { mutableIntStateOf(0) }
    var notice by remember { mutableStateOf("") }
    var wallpaper by remember { mutableStateOf(prefs.getString("wallpaper", null)?.let(Uri::parse)) }
    val accent = palette[accentIndex]

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            wallpaper = uri
            prefs.edit().putString("wallpaper", uri.toString()).apply()
        }
    }
    LaunchedEffect(accentIndex, clockSize, clockStyle, showDate, showBattery, showWeather) {
        prefs.edit().putInt("accent", accentIndex).putFloat("clockSize", clockSize)
            .putString("clockStyle", clockStyle).putBoolean("date", showDate)
            .putBoolean("battery", showBattery).putBoolean("weather", showWeather).apply()
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = accent, secondary = accent.copy(alpha = .8f), background = Color(0xFFF7F5FA))) {
        Scaffold(
            topBar = { TopAppBar(title = { Column {
                Text("LockStudio", fontWeight = FontWeight.Bold)
                Text("Настрой экран блокировки", style = MaterialTheme.typography.labelSmall)
            } }, actions = { IconButton(onClick = { notice = "LockStudio · версия 1.0" }) { Icon(Icons.Default.Info, "О приложении") } }) },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(tab == 0, { tab = 0 }, { Icon(Icons.Default.Preview, null) }, label = { Text("Обзор") })
                    NavigationBarItem(tab == 1, { tab = 1 }, { Icon(Icons.Default.Tune, null) }, label = { Text("Настройки") })
                    NavigationBarItem(tab == 2, { tab = 2 }, { Icon(Icons.Default.Wallpaper, null) }, label = { Text("Обои") })
                }
            }
        ) { inset ->
            when (tab) {
                0 -> Column(Modifier.padding(inset).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Предпросмотр", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    LockPreview(wallpaper, accent, clockSize, clockStyle, showDate, showBattery, showWeather)
                    Card { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Текущая тема", fontWeight = FontWeight.SemiBold)
                        Text("Material You · акцентный цвет")
                        Button(onClick = { tab = 1 }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Edit, null); Spacer(Modifier.width(8.dp)); Text("Настроить оформление") }
                    } }
                    Text("Предпросмотр показывает выбранный стиль. Системные часы и уведомления контролирует Android.", style = MaterialTheme.typography.bodySmall)
                }
                1 -> Column(Modifier.padding(inset).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Оформление", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Card { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Акцентный цвет", fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            palette.forEachIndexed { i, color ->
                                Box(Modifier.size(38.dp).clip(CircleShape).background(color).clickable { accentIndex = i }, contentAlignment = Alignment.Center) {
                                    if (accentIndex == i) Icon(Icons.Default.Check, null, tint = Color.White)
                                }
                            }
                        }
                    } }
                    Card { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Размер часов · ${clockSize.toInt()} sp", fontWeight = FontWeight.SemiBold)
                        Slider(clockSize, { clockSize = it }, valueRange = 42f..90f)
                        Text("Стиль часов")
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                            listOf("Округлый", "Строгий").forEachIndexed { i, style ->
                                SegmentedButton(clockStyle == style, { clockStyle = style }, SegmentedButtonDefaults.itemShape(i, 2)) { Text(style) }
                            }
                        }
                    } }
                    Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        SettingSwitch("Показывать дату", showDate) { showDate = it }
                        SettingSwitch("Индикатор батареи", showBattery) { showBattery = it }
                        SettingSwitch("Погода в предпросмотре", showWeather) { showWeather = it }
                    } }
                    Button(onClick = { notice = "Настройки сохранены." }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Save, null); Spacer(Modifier.width(8.dp)); Text("Сохранить настройки") }
                }
                else -> Column(Modifier.padding(inset).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Обои экрана блокировки", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    LockPreview(wallpaper, accent, clockSize, clockStyle, showDate, showBattery, showWeather)
                    Button(onClick = { picker.launch(arrayOf("image/*")) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.PhotoLibrary, null); Spacer(Modifier.width(8.dp)); Text("Выбрать изображение") }
                    OutlinedButton(onClick = {
                        if (wallpaper == null) notice = "Сначала выбери изображение."
                        else runCatching {
                            val stream = context.contentResolver.openInputStream(wallpaper!!)
                            val bitmap = BitmapFactory.decodeStream(stream)
                            stream?.close()
                            requireNotNull(bitmap) { "Не удалось открыть изображение" }
                            WallpaperManager.getInstance(context).setBitmap(bitmap, null, true, WallpaperManager.FLAG_LOCK)
                            notice = "Обои экрана блокировки установлены."
                        }.onFailure { notice = "Ошибка установки обоев: ${it.localizedMessage}" }
                    }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Lock, null); Spacer(Modifier.width(8.dp)); Text("Установить на экран блокировки") }
                    Text("Приложение может менять обои экрана блокировки. Системные часы и уведомления остаются под управлением Android.", style = MaterialTheme.typography.bodySmall)
                }
            }
            if (notice.isNotBlank()) {
                LaunchedEffect(notice) { kotlinx.coroutines.delay(2400); notice = "" }
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    Surface(color = MaterialTheme.colorScheme.inverseSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.padding(16.dp)) {
                        Text(notice, Modifier.padding(horizontal = 18.dp, vertical = 12.dp), color = MaterialTheme.colorScheme.inverseOnSurface)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked, change)
    }
}

@Composable
private fun LockPreview(image: Uri?, accent: Color, size: Float, style: String, date: Boolean, battery: Boolean, weather: Boolean) {
    Box(Modifier.fillMaxWidth().height(390.dp).clip(RoundedCornerShape(28.dp))) {
        if (image != null) {
            AndroidView(factory = { android.widget.ImageView(it).apply { scaleType = android.widget.ImageView.ScaleType.CENTER_CROP } },
                update = { it.setImageURI(image) }, modifier = Modifier.fillMaxSize())
        } else Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF172A46), Color(0xFF496C83), Color(0xFF9A8D9A)))))
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .2f)))
        Column(Modifier.fillMaxSize().padding(top = 62.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()), color = Color.White, fontSize = size.sp,
                fontWeight = if (style == "Строгий") FontWeight.Medium else FontWeight.Light)
            if (date) Text(SimpleDateFormat("EEEE, d MMMM", Locale("ru")).format(Date()).replaceFirstChar { it.uppercase() }, color = Color.White)
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (weather) PreviewChip("☀  +18°", accent)
                if (battery) PreviewChip("▰  86%", accent)
            }
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth().padding(horizontal = 34.dp, vertical = 26.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                PreviewChip("●", accent); PreviewChip("◉", accent)
            }
        }
    }
}

@Composable
private fun PreviewChip(text: String, accent: Color) {
    Surface(color = accent.copy(alpha = .48f), shape = CircleShape) {
        Text(text, Modifier.padding(horizontal = 14.dp, vertical = 8.dp), color = Color.White, fontSize = 13.sp)
    }
}
