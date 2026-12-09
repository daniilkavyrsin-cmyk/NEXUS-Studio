package com.nexusstudio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.DoNotDisturb
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class NexusTile(val title: String, val symbol: String)

@Composable
fun ControlCenterDesigner() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("nexus_control_center", android.content.Context.MODE_PRIVATE) }
    val tiles = remember {
        listOf(
            NexusTile("Wi-Fi", "◉"), NexusTile("Bluetooth", "ᛒ"),
            NexusTile("Фонарик", "☼"), NexusTile("Не беспокоить", "⊖"),
            NexusTile("Автоповорот", "⟳"), NexusTile("Энергосбережение", "ϟ"),
            NexusTile("Авиарежим", "✈"), NexusTile("Запись экрана", "▣"),
            NexusTile("Геолокация", "⌖"), NexusTile("NFC", "N")
        )
    }
    var selected by remember { mutableStateOf(tiles.map { it.title }.filter { prefs.getBoolean("tile_${it}", true) }.toSet()) }
    var columns by remember { mutableIntStateOf(prefs.getInt("columns", 2)) }
    var tileSize by remember { mutableFloatStateOf(prefs.getFloat("tile_size", 1f)) }
    var radius by remember { mutableFloatStateOf(prefs.getFloat("radius", 24f)) }
    var opacity by remember { mutableFloatStateOf(prefs.getFloat("opacity", .92f)) }
    var accentIndex by remember { mutableIntStateOf(prefs.getInt("accent", 0)) }
    var saved by remember { mutableStateOf(false) }
    val accents = listOf(Color(0xFF8C79D6), Color(0xFF4E9BCB), Color(0xFF4C9B83), Color(0xFFC28A45), Color(0xFFCA718E))
    val accent = accents[accentIndex.coerceIn(accents.indices)]
    val panel = Color(0xFF171922)
    val tileBg = Color(0xFF303442).copy(alpha = opacity)

    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp).padding(bottom = 24.dp).then(Modifier)) {
        Spacer(Modifier.height(12.dp))
        Text("Конструктор центра управления", color = MaterialTheme.colorScheme.onBackground, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text("Настрой внешний вид и состав собственной раскладки.", color = MaterialTheme.colorScheme.onBackground.copy(.65f), fontSize = 12.sp)
        Spacer(Modifier.height(14.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(panel).padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("19:47", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Light)
                    Text("Среда, 9 декабря", color = Color.White.copy(.65f), fontSize = 11.sp)
                }
                Text("●  Wi-Fi  ▰", color = Color.White.copy(.8f), fontSize = 12.sp)
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f).clip(RoundedCornerShape(radius.dp)).background(accent).padding(13.dp)) {
                    Text("◉", color = Color.White, fontSize = 22.sp)
                    Spacer(Modifier.height(7.dp))
                    Text("Интернет", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("Подключено", color = Color.White.copy(.75f), fontSize = 10.sp)
                }
                Column(Modifier.weight(1f).clip(RoundedCornerShape(radius.dp)).background(tileBg).padding(13.dp)) {
                    Text("ᛒ", color = Color.White, fontSize = 22.sp)
                    Spacer(Modifier.height(7.dp))
                    Text("Bluetooth", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("Выключено", color = Color.White.copy(.65f), fontSize = 10.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            LazyVerticalGrid(columns = GridCells.Fixed(columns), modifier = Modifier.heightIn(max = 230.dp), userScrollEnabled = false, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tiles.filter { selected.contains(it.title) }) { item ->
                    Column(Modifier.fillMaxWidth().height((68 * tileSize).dp.coerceAtLeast(54.dp)).clip(RoundedCornerShape((radius * .72f).dp)).background(tileBg).padding(10.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Text(item.symbol, color = accent, fontSize = 19.sp)
                        Text(item.title, color = Color.White, fontSize = 10.sp, maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(5.dp)).background(Color.White.copy(.16f)), contentAlignment = Alignment.Center) {
                Box(Modifier.width(90.dp).height(5.dp).clip(RoundedCornerShape(5.dp)).background(Color.White.copy(.8f)))
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("Быстрые настройки", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(7.dp))
        tiles.forEach { tile ->
            Row(Modifier.fillMaxWidth().clickable {
                selected = if (selected.contains(tile.title)) selected - tile.title else selected + tile.title
            }.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(accent.copy(.16f)), contentAlignment = Alignment.Center) {
                    Text(tile.symbol, color = accent, fontSize = 17.sp)
                }
                Text(tile.title, Modifier.weight(1f).padding(start = 11.dp), color = MaterialTheme.colorScheme.onBackground)
                Switch(checked = selected.contains(tile.title), onCheckedChange = { enabled -> selected = if (enabled) selected + tile.title else selected - tile.title })
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("Количество столбцов: $columns", color = MaterialTheme.colorScheme.onBackground)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = columns == 2, onClick = { columns = 2 }, label = { Text("2") })
            FilterChip(selected = columns == 3, onClick = { columns = 3 }, label = { Text("3") })
        }
        Text("Размер плиток: ${(tileSize * 100).toInt()}%", color = MaterialTheme.colorScheme.onBackground)
        Slider(value = tileSize, onValueChange = { tileSize = it }, valueRange = .75f..1.25f)
        Text("Скругление: ${radius.toInt()} dp", color = MaterialTheme.colorScheme.onBackground)
        Slider(value = radius, onValueChange = { radius = it }, valueRange = 10f..32f)
        Text("Прозрачность фона: ${(opacity * 100).toInt()}%", color = MaterialTheme.colorScheme.onBackground)
        Slider(value = opacity, onValueChange = { opacity = it }, valueRange = .35f..1f)
        Text("Цвет акцента", color = MaterialTheme.colorScheme.onBackground)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(vertical = 8.dp)) {
            accents.forEachIndexed { index, color ->
                Box(Modifier.size(34.dp).clip(RoundedCornerShape(50)).background(color).border(if (index == accentIndex) 3.dp else 0.dp, MaterialTheme.colorScheme.onBackground, RoundedCornerShape(50)).clickable { accentIndex = index })
            }
        }
        Button(onClick = {
            prefs.edit().putInt("columns", columns).putFloat("tile_size", tileSize).putFloat("radius", radius).putFloat("opacity", opacity).putInt("accent", accentIndex).apply {
                tiles.forEach { putBoolean("tile_${it.title}", selected.contains(it.title)) }
            }.apply()
            saved = true
        }, modifier = Modifier.fillMaxWidth()) { Text("Сохранить раскладку") }
        Text("Важно: это редактор макета и локального профиля. Прямое изменение штатного Центра управления HyperOS пока не подключено.", color = MaterialTheme.colorScheme.onBackground.copy(.6f), fontSize = 11.sp)
    }
    if (saved) AlertDialog(onDismissRequest = { saved = false }, title = { Text("Раскладка сохранена") }, text = { Text("Параметры конструктора сохранены в приложении.") }, confirmButton = { TextButton(onClick = { saved = false }) { Text("ОК") } })
}
