package ru.iconmax.app

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val scheme = dynamicColorScheme()
            MaterialTheme(colorScheme = scheme) {
                IconMaxScreen(
                    openDisplay = { openSettings("android.settings.DISPLAY_SIZE_SETTINGS") },
                    openHome = { openSettings("android.settings.HOME_SETTINGS") },
                    openThemes = { openThemes() }
                )
            }
        }
    }

    private fun openSettings(action: String) {
        try { startActivity(Intent(action)) }
        catch (_: Exception) { startActivity(Intent(Settings.ACTION_SETTINGS)) }
    }

    private fun openThemes() {
        val intent = packageManager.getLaunchIntentForPackage("com.android.thememanager")
        if (intent != null) startActivity(intent)
        else startActivity(Intent(Settings.ACTION_SETTINGS))
    }

    @Suppress("DEPRECATION")
    private fun dynamicColorScheme(): ColorScheme =
        if (android.os.Build.VERSION.SDK_INT >= 31) dynamicLightColorScheme(this)
        else lightColorScheme()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IconMaxScreen(openDisplay: () -> Unit, openHome: () -> Unit, openThemes: () -> Unit) {
    var previewSize by remember { mutableFloatStateOf(1.45f) }
    val percent = (previewSize * 100).toInt()
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("IconMax", fontWeight = FontWeight.Bold) },
                navigationIcon = { Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.padding(start = 16.dp)) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(4.dp))
            Text("Размер иконок", fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text("Настрой доступные параметры рабочего стола HyperOS.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Tune, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Предпросмотр масштаба", fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.weight(1f))
                        Text("$percent%", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth().height(116.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        PreviewApp("Телефон", "☎", previewSize)
                        PreviewApp("Галерея", "▧", previewSize)
                        PreviewApp("Настройки", "⚙", previewSize)
                    }
                    Slider(value = previewSize, onValueChange = { previewSize = it }, valueRange = 0.8f..2.0f)
                    Text("Ползунок меняет только предпросмотр внутри IconMax. Реальный размер задаётся системой или лаунчером.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text("Настройки устройства", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            ActionCard("Размер элементов интерфейса", "Открыть системную настройку масштаба", openDisplay)
            ActionCard("Настройки рабочего стола", "Параметры родного лаунчера, если доступны", openHome)
            ActionCard("Темы и значки", "Открыть приложение «Темы» HyperOS", openThemes)
            Spacer(Modifier.weight(1f))
            Text("Важно: Android не разрешает обычным приложениям принудительно менять размер значков другого лаунчера. IconMax открывает штатные настройки и не обещает скрытых системных возможностей.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PreviewApp(label: String, glyph: String, scale: Float) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            Modifier.size((42 * scale).dp).clip(RoundedCornerShape(15.dp)).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) { Text(glyph, fontSize = (22 * scale).sp, color = MaterialTheme.colorScheme.onPrimaryContainer) }
        Text(label, fontSize = 10.sp, maxLines = 1)
    }
}

@Composable
private fun ActionCard(title: String, subtitle: String, onClick: () -> Unit) {
    Card(onClick = onClick, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Rounded.OpenInNew, contentDescription = "Открыть")
        }
    }
}
