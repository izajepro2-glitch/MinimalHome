package com.example.minimalhome

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MinimalLauncher() }
    }
}

@Composable
fun MinimalLauncher() {
    val context = LocalContext.current
    var showDrawer by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var clock by remember { mutableStateOf(currentTime()) }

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090A0C))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        if (!showDrawer) {
            Column {
                Text(clock, color = Color.White, fontSize = 64.sp, fontWeight = FontWeight.Light)
                Spacer(Modifier.height(36.dp))
                apps.take(5).forEach { app ->
                    Text(
                        text = app.label,
                        color = Color.White,
                        fontSize = 24.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { launchApp(context, app.packageName) }
                            .padding(vertical = 14.dp)
                    )
                }
            }
            Text(
                text = "TODAS LAS APPS",
                color = Color(0xFF8A93A2),
                fontSize = 13.sp,
                letterSpacing = 1.5.sp,
                modifier = Modifier.clickable { showDrawer = true }.padding(vertical = 12.dp)
            )
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Text(
                    text = "← INICIO",
                    color = Color(0xFF8A93A2),
                    modifier = Modifier.clickable { query = ""; showDrawer = false }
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
    }
}

private fun currentTime(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

private fun loadLaunchableApps(context: Context): List<AppEntry> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        .map { AppEntry(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
        .filter { it.packageName != context.packageName }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase() }
}

private fun launchApp(context: Context, packageName: String) {
    val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}
