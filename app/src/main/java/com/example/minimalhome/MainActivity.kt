package com.example.minimalhome

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

data class AppInfo(
    val label: String,
    val packageName: String,
    val icon: Drawable
)

data class DarkThemePreset(
    val id: String,
    val name: String,
    val background: Color,
    val surface: Color
)

private val DARK_PRESETS = listOf(
    DarkThemePreset("obsidiana", "Obsidiana", Color(0xFF0A0A0C), Color(0xFF16161A)),
    DarkThemePreset("noche_artica", "Noche Ártica", Color(0xFF0B1218), Color(0xFF14202B)),
    DarkThemePreset("bosque_sombrio", "Bosque Sombrío", Color(0xFF0C1410), Color(0xFF15221B)),
    DarkThemePreset("indigo_nocturno", "Índigo Nocturno", Color(0xFF0E0D1A), Color(0xFF1B1930))
)

private const val PREFS_NAME = "minimal_home_prefs"
private const val KEY_THEME_ID = "theme_id"
private const val KEY_CLOCK_X = "clock_offset_x"
private const val KEY_CLOCK_Y = "clock_offset_y"
private const val KEY_APPS_X = "apps_offset_x"
private const val KEY_APPS_Y = "apps_offset_y"
private const val KEY_FAVORITES = "favorite_packages"
private const val MAX_DOCK_ITEMS = 4

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                MinimalHomeScreen()
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MinimalHomeScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

    val installedApps = remember { loadInstalledApps(context) }

    var selectedThemeId by remember {
        mutableStateOf(prefs.getString(KEY_THEME_ID, DARK_PRESETS.first().id) ?: DARK_PRESETS.first().id)
    }
    var clockOffsetX by remember { mutableFloatStateOf(prefs.getFloat(KEY_CLOCK_X, 0f)) }
    var clockOffsetY by remember { mutableFloatStateOf(prefs.getFloat(KEY_CLOCK_Y, 0f)) }
    var appsOffsetX by remember { mutableFloatStateOf(prefs.getFloat(KEY_APPS_X, 0f)) }
    var appsOffsetY by remember { mutableFloatStateOf(prefs.getFloat(KEY_APPS_Y, 0f)) }

    var favoritePackages by remember {
        val saved = prefs.getString(KEY_FAVORITES, null)
        val initial = if (!saved.isNullOrBlank()) {
            saved.split(",").filter { it.isNotBlank() }.take(MAX_DOCK_ITEMS)
        } else {
            installedApps.take(MAX_DOCK_ITEMS).map { it.packageName }
        }
        mutableStateOf(initial)
    }

    var showSettings by remember { mutableStateOf(false) }
    var editingDockSlot by remember { mutableStateOf&lt;Int?&gt;(null) }

    val activeTheme = DARK_PRESETS.find { it.id == selectedThemeId } ?: DARK_PRESETS.first()
    val favoriteApps = remember(favoritePackages, installedApps) {
        favoritePackages.mapNotNull { pkg -&gt; installedApps.find { it.packageName == pkg } }
    }

    fun persistSettings() {
        prefs.edit()
            .putString(KEY_THEME_ID, selectedThemeId)
            .putFloat(KEY_CLOCK_X, clockOffsetX)
            .putFloat(KEY_CLOCK_Y, clockOffsetY)
            .putFloat(KEY_APPS_X, appsOffsetX)
            .putFloat(KEY_APPS_Y, appsOffsetY)
            .putString(KEY_FAVORITES, favoritePackages.joinToString(","))
            .apply()
    }

    var currentTime by remember { mutableStateOf(getFormattedTime()) }
    var currentDate by remember { mutableStateOf(getFormattedDate()) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTime = getFormattedTime()
            currentDate = getFormattedDate()
            delay(15_000L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(activeTheme.background)
            .systemBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        // Reloj con posición configurable
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset { IntOffset(clockOffsetX.roundToInt(), clockOffsetY.roundToInt()) }
                .padding(top = 24.dp)
        ) {
            Text(
                text = currentTime,
                color = Color.White,
                fontSize = 56.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-1).sp
            )
            Text(
                text = currentDate,
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal
            )
        }

        // Lista de apps con posición configurable
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.58f)
                .align(Alignment.CenterStart)
                .offset { IntOffset(appsOffsetX.roundToInt(), appsOffsetY.roundToInt()) },
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(installedApps, key = { it.packageName }) { app -&gt;
                Text(
                    text = app.label,
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { launchApp(context, app.packageName) }
                        .padding(vertical = 6.dp, horizontal = 4.dp)
                )
            }
        }

        // Barra inferior: Dock de favoritos + botón AJUSTES
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(activeTheme.surface.copy(alpha = 0.92f))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp))
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (slotIndex in 0 until MAX_DOCK_ITEMS) {
                    val app = favoriteApps.getOrNull(slotIndex)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .combinedClickable(
                                onClick = {
                                    if (app != null) {
                                        launchApp(context, app.packageName)
                                    } else {
                                        editingDockSlot = slotIndex
                                    }
                                },
                                onLongClick = { editingDockSlot = slotIndex }
                            )
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (app != null) {
                            Image(
                                bitmap = app.icon.toBitmap(96, 96).asImageBitmap(),
                                contentDescription = app.label,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = app.label,
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("+", color = Color.White.copy(alpha = 0.6f), fontSize = 18.sp)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Añadir",
                                color = Color.White.copy(alpha = 0.45f),
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }

            Text(
                text = "AJUSTES",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(activeTheme.surface.copy(alpha = 0.92f))
                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                    .clickable { showSettings = true }
                    .padding(horizontal = 12.dp, vertical = 14.dp)
            )
        }
    }

    // Selector rápido para un espacio del dock
    if (editingDockSlot != null) {
        val slot = editingDockSlot!!
        AlertDialog(
            onDismissRequest = { editingDockSlot = null },
            containerColor = activeTheme.surface,
            title = {
                Text("Elegir app para espacio ${slot + 1}", color = Color.White)
            },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    items(installedApps, key = { it.packageName }) { app -&gt;
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val updated = favoritePackages.toMutableList()
                                    if (slot &lt; updated.size) {
                                        updated[slot] = app.packageName
                                    } else {
                                        updated.add(app.packageName)
                                    }
                                    favoritePackages = updated.distinct().take(MAX_DOCK_ITEMS)
                                    persistSettings()
                                    editingDockSlot = null
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                bitmap = app.icon.toBitmap(64, 64).asImageBitmap(),
                                contentDescription = app.label,
                                modifier = Modifier.size(28.dp).clip(RoundedCornerShape(6.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(app.label, color = Color.White, fontSize = 15.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { editingDockSlot = null }) {
                    Text("Cerrar", color = Color.White.copy(alpha = 0.8f))
                }
            }
        )
    }

    // Menú AJUSTES
    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            containerColor = activeTheme.surface,
            title = { Text("Ajustes de MinimalHome", color = Color.White) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Fondos oscuros", color = Color.White.copy(alpha = 0.85f), fontWeight = FontWeight.Medium)
                    DARK_PRESETS.chunked(2).forEach { rowPresets -&gt;
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowPresets.forEach { preset -&gt;
                                val isSelected = preset.id == selectedThemeId
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(preset.background)
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            selectedThemeId = preset.id
                                            persistSettings()
                                        }
                                        .padding(vertical = 10.dp, horizontal = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(preset.name, color = Color.White, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                    Text("Dock de favoritos (${favoriteApps.size}/$MAX_DOCK_ITEMS)", color = Color.White.copy(alpha = 0.85f), fontWeight = FontWeight.Medium)
                    Text(
                        "Mantén presionado un ícono del dock para cambiarlo o toca un espacio abajo:",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 12.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (i in 0 until MAX_DOCK_ITEMS) {
                            val app = favoriteApps.getOrNull(i)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .clickable {
                                        showSettings = false
                                        editingDockSlot = i
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = app?.label?.take(6) ?: "+",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                    Text("Posición del reloj (X: ${clockOffsetX.roundToInt()} dp, Y: ${clockOffsetY.roundToInt()} dp)", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
                    Slider(
                        value = clockOffsetX,
                        onValueChange = { clockOffsetX = it; persistSettings() },
                        valueRange = -80f..220f
                    )
                    Slider(
                        value = clockOffsetY,
                        onValueChange = { clockOffsetY = it; persistSettings() },
                        valueRange = -40f..320f
                    )

                    Text("Posición de la lista de apps (X: ${appsOffsetX.roundToInt()} dp, Y: ${appsOffsetY.roundToInt()} dp)", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
                    Slider(
                        value = appsOffsetX,
                        onValueChange = { appsOffsetX = it; persistSettings() },
                        valueRange = -40f..140f
                    )
                    Slider(
                        value = appsOffsetY,
                        onValueChange = { appsOffsetY = it; persistSettings() },
                        valueRange = -120f..160f
                    )

                    TextButton(
                        onClick = {
                            clockOffsetX = 0f
                            clockOffsetY = 0f
                            appsOffsetX = 0f
                            appsOffsetY = 0f
                            persistSettings()
                        }
                    ) {
                        Text("Restablecer posiciones", color = Color(0xFF90CAF9))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettings = false }) {
                
