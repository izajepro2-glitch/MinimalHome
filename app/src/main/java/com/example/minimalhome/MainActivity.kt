package com.example.minimalhome

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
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
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AppEntry(val label: String, val packageName: String)

data class DarkWallpaper(
    val id: Int,
    val name: String,
    val topColor: Color,
    val bottomColor: Color
)

private val DARK_WALLPAPERS = listOf(
    DarkWallpaper(0, "Obsidiana", Color(0xFF090A0C), Color(0xFF090A0C)),
    DarkWallpaper(1, "Noche Ártica", Color(0xFF050914), Color(0xFF0F1C2E)),
    DarkWallpaper(2, "Bosque Sombrío", Color(0xFF06110D), Color(0xFF10241C)),
    DarkWallpaper(3, "Índigo Nocturno", Color(0xFF0E0A16), Color(0xFF1E1430))
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MinimalLauncher() }
    }
}

@Composable
fun MinimalLauncher() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("minimal_home_prefs", Context.MODE_PRIVATE) }

    var showDrawer by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var clock by remember { mutableStateOf(currentTime()) }

    var clockX by remember { mutableFloatStateOf(prefs.getFloat("clock_x", 0f)) }
    var clockY by remember { mutableFloatStateOf(prefs.getFloat("clock_y", 0f)) }
    var barX by remember { mutableFloatStateOf(prefs.getFloat("bar_x", 0f)) }
    var barY by remember { mutableFloatStateOf(prefs.getFloat("bar_y", 0f)) }
    var wallpaperIndex by remember {
        mutableIntStateOf(prefs.getInt("wallpaper_index", 0).coerceIn(0, DARK_WALLPAPERS.lastIndex))
    }

    val selectedWallpaper = DARK_WALLPAPERS[wallpaperIndex]
    val bgBrush = remember(selectedWallpaper) {
        Brush.verticalGradient(listOf(selectedWallpaper.topColor, selectedWallpaper.bottomColor))
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            clock = currentTime()
        }
    }

    val apps = remember { loadLaunchableApps(context) }
    val filtered = remember(apps, query) {
        if (query.isBlank()) apps
        else apps.filter { it.label.contains(query, ignoreCase = true) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 24.dp)
    ) {
        if (!showDrawer) {
            // Reloj con desplazamiento configurable (X, Y)
            Text(
                text = clock,
                color = Color.White,
                fontSize = 64.sp,
                fontWeight = FontWeight.Light,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = clockX.dp, y = clockY.dp)
            )

            // Barra / lista de apps principales con desplazamiento configurable (X, Y)
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = barX.dp, y = (120f + barY).dp)
                    .fillMaxWidth(0.75f)
            ) {
                apps.take(5).forEach { app ->
                    Text(
                        text = app.label,
                        color = Color.White,
                        fontSize = 24.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { launchApp(context, app.packageName) }
                            .padding(vertical = 12.dp)
                    )
                }
            }

            // Barra inferior: TODAS LAS APPS + AJUSTES
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TODAS LAS APPS",
                    color = Color(0xFF9AA3B2),
                    fontSize = 13.sp,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier
                        .clickable { showDrawer = true }
                        .padding(vertical = 12.dp)
                )
                Text(
                    text = "AJUSTES",
                    color = Color(0xFF9AA3B2),
                    fontSize = 13.sp,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier
                        .clickable { showSettings = true }
                        .padding(vertical = 12.dp)
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Text(
                    text = "<- INICIO",
                    color = Color(0xFF9AA3B2),
                    modifier = Modifier
                        .clickable {
                            query = ""
                            showDrawer = false
                        }
                        .padding(vertical = 8.dp)
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text("Buscar app...") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                LazyColumn {
                    items(filtered, key = { it.packageName }) { app ->
                        Text(
                            text = app.label,
                            color = Color.White,
                            fontSize = 20.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { launchApp(context, app.packageName) }
                                .padding(vertical = 13.dp)
                        )
                    }
                }
            }
        }

        // Menú flotante de personalización
        if (showSettings) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .clickable { showSettings = false },
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF15181F))
                        .border(1.dp, Color(0xFF2B3140), RoundedCornerShape(20.dp))
                        .clickable(enabled = false) {}
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Personalizar Inicio",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "CERRAR",
                            color = Color(0xFF9AA3B2),
                            fontSize = 12.sp,
                            modifier = Modifier.clickable { showSettings = false }.padding(4.dp)
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                    Text("Fondo de pantalla oscuro", color = Color(0xFFC6CEDB), fontSize = 14.sp)
                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DARK_WALLPAPERS.forEach { wp ->
                            val isSelected = wp.id == wallpaperIndex
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Brush.verticalGradient(listOf(wp.topColor, wp.bottomColor)))
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) Color.White else Color(0xFF394152),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        wallpaperIndex = wp.id
                                        prefs.edit().putInt("wallpaper_index", wp.id).apply()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = wp.name.split(" ").first(),
                                    color = Color.White,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                    Text(
                        "Posición del reloj (X: ${clockX.toInt()}dp, Y: ${clockY.toInt()}dp)",
                        color = Color(0xFFC6CEDB),
                        fontSize = 14.sp
                    )
                    Slider(
                        value = clockX,
                        onValueChange = {
                            clockX = it
                            prefs.edit().putFloat("clock_x", it).apply()
                        },
                        valueRange = 0f..220f,
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFF7B9CFF))
                    )
                    Slider(
                        value = clockY,
                        onValueChange = {
                            clockY = it
                            prefs.edit().putFloat("clock_y", it).apply()
                        },
                        valueRange = 0f..360f,
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFF7B9CFF))
                    )

                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Posición de la barra (X: ${barX.toInt()}dp, Y: ${barY.toInt()}dp)",
                        color = Color(0xFFC6CEDB),
                        fontSize = 14.sp
                    )
                    Slider(
                        value = barX,
                        onValueChange = {
                            barX = it
                            prefs.edit().putFloat("bar_x", it).apply()
                        },
                        valueRange = 0f..180f,
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFF7B9CFF))
                    )
                    Slider(
                        value = barY,
                        onValueChange = {
                            barY = it
                            prefs.edit().putFloat("bar_y", it).apply()
                        },
                        valueRange = -40f..360f,
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFF7B9CFF))
                    )

                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            clockX = 0f; clockY = 0f; barX = 0f; barY = 0f
                            prefs.edit()
                                .putFloat("clock_x", 0f)
                                .putFloat("clock_y", 0f)
                                .putFloat("bar_x", 0f)
                                .putFloat("bar_y", 0f)
                                .apply()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2B3140)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Restablecer posiciones", color = Color.White)
                    }
                }
            }
        }
    }
}

private fun currentTime(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

private fun loadLaunchableApps(context: Context): List<AppEntry> {
    val pm: PackageManager = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

    val resolveInfos: List<ResolveInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()))
    } else {
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
    }

    return resolveInfos
        .mapNotNull { resolveInfo: ResolveInfo ->
            val pkgName = resolveInfo.activityInfo?.packageName ?: return@mapNotNull null
            if (pkgName == context.packageName) return@mapNotNull null
            val label = resolveInfo.loadLabel(pm)?.toString()?.trim().orEmpty()
            if (label.isEmpty()) return@mapNotNull null
            AppEntry(label = label, packageName = pkgName)
        }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase() }
}

private fun launchApp(context: Context, packageName: String) {
    val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}
