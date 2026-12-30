package com.kotak.ioslauncher

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.provider.Settings
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class LaunchApp(val label: String, val packageName: String, val icon: Bitmap)

private val Ink = Color(0xFF17243B)
private val Glass = Color(0xBFFFFFFF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        window.decorView.systemUiVisibility = 0
        setContent { MaterialTheme { KotakLauncher { packageName -> launchPackage(packageName) } } }
    }

    private fun launchPackage(packageName: String) {
        val launch = packageManager.getLaunchIntentForPackage(packageName) ?: return
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(launch)
    }
}

@Composable
private fun KotakLauncher(onLaunch: (String) -> Unit) {
    val context = LocalContext.current
    val pm = context.packageManager
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showLibrary by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var page by remember { mutableIntStateOf(0) }
    var darkWallpaper by remember { mutableStateOf(false) }
    var showLabels by remember { mutableStateOf(true) }
    var iconScale by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(Unit) {
        while (true) { now = System.currentTimeMillis(); delay(1000) }
    }

    val apps = remember {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(intent, 0)
            .mapNotNull { info ->
                runCatching {
                    val drawable = info.loadIcon(pm)
                    val width = drawable.intrinsicWidth.coerceAtLeast(1)
                    val height = drawable.intrinsicHeight.coerceAtLeast(1)
                    val bitmap = Bitmap.createBitmap(width.coerceAtMost(192), height.coerceAtMost(192), Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    drawable.setBounds(0, 0, canvas.width, canvas.height)
                    drawable.draw(canvas)
                    LaunchApp(info.loadLabel(pm).toString(), info.activityInfo.packageName, bitmap)
                }.getOrNull()
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }
    val userApps = apps.filterNot { it.packageName == context.packageName }
    val filtered = userApps.filter { it.label.contains(query, ignoreCase = true) }
    val pageApps = userApps.chunked(20).getOrNull(page).orEmpty()
    val time = remember(now) { SimpleDateFormat("h:mm", Locale.getDefault()).format(Date(now)) }
    val date = remember(now) { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date(now)) }
    val hour = remember(now) { SimpleDateFormat("H", Locale.getDefault()).format(Date(now)).toInt() }
    val greeting = when (hour) { in 5..11 -> "Good morning"; in 12..16 -> "Good afternoon"; in 17..21 -> "Good evening"; else -> "Good night" }
    val background = if (darkWallpaper) listOf(Color(0xFF07111F), Color(0xFF243B59), Color(0xFF101C31))
        else listOf(Color(0xFF1B2C48), Color(0xFF7188A8), Color(0xFFCBD5E2), Color(0xFF405776))

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compactScreen = maxHeight < 760.dp
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(background)))
        Box(Modifier.align(Alignment.TopEnd).offset(x = 70.dp, y = 100.dp).size(250.dp)
            .background(Color(0x66DDEBFF), CircleShape).blur(75.dp))
        Box(Modifier.align(Alignment.BottomStart).offset(x = (-80).dp, y = 70.dp).size(260.dp)
            .background(Color(0x5579A9D8), CircleShape).blur(85.dp))

        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Column {
                        Text(date, color = Color.White.copy(.88f), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text(time, color = Color.White, fontSize = 54.sp, fontWeight = FontWeight.Light, letterSpacing = (-3).sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RoundAction("◉") { showNotifications = true }
                        RoundAction("☷") { showControls = true }
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(greeting, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
                    Text("K.O.T.A.K", color = Color.White.copy(.75f), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                }

                // iOS-inspired widget row
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f).height(94.dp).clip(RoundedCornerShape(23.dp))
                        .background(Glass).padding(13.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CalendarMonth, null, tint = Ink, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("CALENDAR", color = Ink.copy(.7f), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        }
                        Text(SimpleDateFormat("d", Locale.getDefault()).format(Date(now)), color = Ink, fontSize = 29.sp, fontWeight = FontWeight.Light)
                        Text(SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(now)), color = Ink.copy(.72f), fontSize = 10.sp)
                    }
                    Column(Modifier.weight(1f).height(94.dp).clip(RoundedCornerShape(23.dp))
                        .background(Glass).padding(13.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Cloud, null, tint = Ink, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("WEATHER", color = Ink.copy(.7f), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        }
                        Text("Weather", color = Ink, fontSize = 21.sp, fontWeight = FontWeight.Medium)
                        Text("Add a weather app widget", color = Ink.copy(.7f), fontSize = 9.sp)
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Favourites", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("${page + 1} / ${(userApps.size.coerceAtLeast(1) + 19) / 20}", color = Color.White.copy(.7f), fontSize = 11.sp)
                }
                val cellHeight = if (compactScreen) 72.dp else 83.dp
                Column(
                    Modifier.fillMaxWidth().height(cellHeight * 4 + 12.dp)
                        .pointerInput(page, userApps.size) {
                            var total = 0f
                            detectHorizontalDragGestures(
                                onHorizontalDrag = { _, drag -> total += drag },
                                onDragEnd = {
                                    if (total < -45 && page < (userApps.size - 1) / 20) page++
                                    if (total > 45 && page > 0) page--
                                    total = 0f
                                }
                            )
                        },
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    pageApps.chunked(4).forEach { rowApps ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                            rowApps.forEach { app ->
                                AppIcon(app, showLabels, iconScale) { onLaunch(app.packageName) }
                            }
                            repeat(4 - rowApps.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    repeat(((userApps.size.coerceAtLeast(1) + 19) / 20).coerceAtMost(6)) { index ->
                        Box(Modifier.padding(horizontal = 3.dp).size(if (page == index) 7.dp else 5.dp)
                            .background(Color.White.copy(if (page == index) .95f else .45f), CircleShape))
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth().clip(CircleShape).background(Color.White.copy(.22f))
                    .clickable { showLibrary = true }.padding(horizontal = 17.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Search, null, tint = Color.White)
                    Spacer(Modifier.width(9.dp))
                    Text("Search", color = Color.White.copy(.9f), fontSize = 14.sp)
                    Spacer(Modifier.weight(1f))
                    Text("⌕", color = Color.White.copy(.75f), fontSize = 19.sp)
                }
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp))
                    .background(Color.White.copy(.25f)).padding(horizontal = 9.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    userApps.take(4).forEach { app -> AppIcon(app, false, .83f, compact = true) { onLaunch(app.packageName) } }
                    Box(Modifier.size(43.dp).clip(CircleShape).background(Color.White.copy(.3f))
                        .clickable { showLibrary = true }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Apps, null, tint = Color.White, modifier = Modifier.size(23.dp))
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Text("Swipe left or right to change pages", color = Color.White.copy(.62f), fontSize = 9.sp)
                }
            }
        }

        // App Library
        AnimatedVisibility(showLibrary) {
            Box(Modifier.fillMaxSize().background(Color(0xCC0B1423)).clickable { showLibrary = false }) {
                Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(.88f)
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(Color(0xF2EAF0F7)).clickable(enabled = false) {}.padding(18.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("App Library", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        TextButton(onClick = { showLibrary = false; query = "" }) { Text("Done") }
                    }
                    OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                        placeholder = { Text("Search all apps") }, leadingIcon = { Icon(Icons.Default.Search, null) },
                        shape = RoundedCornerShape(18.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("${filtered.size} APPS", color = Ink.copy(.55f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    LazyVerticalGrid(columns = GridCells.Fixed(4), verticalArrangement = Arrangement.spacedBy(13.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
                        items(filtered, key = { it.packageName }) { app ->
                            AppIcon(app, true, .95f, dark = true) { showLibrary = false; query = ""; onLaunch(app.packageName) }
                        }
                    }
                }
            }
        }

        // Control Center
        AnimatedVisibility(showControls) {
            Box(Modifier.fillMaxSize().background(Color(0xAA091321)).clickable { showControls = false }) {
                Column(Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp).width(285.dp)
                    .clip(RoundedCornerShape(30.dp)).background(Color(0xEAF0F4FA))
                    .clickable(enabled = false) {}.padding(17.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Control Center", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        TextButton(onClick = { showControls = false }) { Text("Done") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        SystemTile("Wi-Fi", "◉", Modifier.weight(1f)) { openSystem(context, Settings.ACTION_WIFI_SETTINGS); showControls = false }
                        SystemTile("Bluetooth", "ᛒ", Modifier.weight(1f)) { openSystem(context, Settings.ACTION_BLUETOOTH_SETTINGS); showControls = false }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        SystemTile("Airplane", "✈", Modifier.weight(1f)) { openSystem(context, Settings.ACTION_AIRPLANE_MODE_SETTINGS); showControls = false }
                        SystemTile("Display", "☼", Modifier.weight(1f)) { openSystem(context, Settings.ACTION_DISPLAY_SETTINGS); showControls = false }
                    }
                    var brightness by remember { mutableFloatStateOf(.72f) }
                    Text("Brightness", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Slider(value = brightness, onValueChange = { brightness = it }, colors = SliderDefaults.colors(thumbColor = Ink, activeTrackColor = Ink))
                    Text("Volume & sound", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Button(onClick = { showControls = false; openSystem(context, Settings.ACTION_SOUND_SETTINGS) }, modifier = Modifier.fillMaxWidth()) { Text("Open sound settings") }
                    Text("System switches open Android settings. Brightness preview is visual only.", color = Ink.copy(.6f), fontSize = 10.sp)
                }
            }
        }

        // Notification shade preview / system notification settings
        AnimatedVisibility(showNotifications) {
            Box(Modifier.fillMaxSize().background(Color(0xCC091321)).clickable { showNotifications = false }) {
                Column(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(12.dp).fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp)).background(Color(0xEEF0F4FA)).clickable(enabled = false) {}.padding(20.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(time, color = Ink, fontSize = 34.sp, fontWeight = FontWeight.Light)
                        TextButton(onClick = { showNotifications = false }) { Text("Close") }
                    }
                    Text(date, color = Ink.copy(.65f), fontSize = 13.sp)
                    Spacer(Modifier.height(20.dp))
                    Icon(Icons.Default.Notifications, null, tint = Ink, modifier = Modifier.size(32.dp))
                    Text("Your notifications stay in Android's notification shade.", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("This launcher preview cannot read private notifications.", color = Ink.copy(.65f), fontSize = 12.sp)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { showNotifications = false; openSystem(context, "android.settings.NOTIFICATION_SETTINGS") }, modifier = Modifier.fillMaxWidth()) { Text("Notification settings") }
                }
            }
        }

        // Launcher settings
        AnimatedVisibility(showSettings) {
            Box(Modifier.fillMaxSize().background(Color(0xCC091321)).clickable { showSettings = false }) {
                Column(Modifier.align(Alignment.Center).fillMaxWidth(.9f).clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFFF0F4FA)).clickable(enabled = false) {}.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(15.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Launcher Settings", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        TextButton(onClick = { showSettings = false }) { Text("Done") }
                    }
                    SettingSwitch("Dark glass wallpaper", darkWallpaper) { darkWallpaper = it }
                    SettingSwitch("Show app labels", showLabels) { showLabels = it }
                    Text("Icon size", color = Ink, fontWeight = FontWeight.SemiBold)
                    Slider(value = iconScale, onValueChange = { iconScale = it }, valueRange = .8f..1.2f)
                    Button(onClick = { showSettings = false; openSystem(context, Settings.ACTION_HOME_SETTINGS) }, modifier = Modifier.fillMaxWidth()) { Text("Set default home app") }
                    Text("K.O.T.A.K iOS Launcher • Android edition", color = Ink.copy(.55f), fontSize = 10.sp)
                }
            }
        }

        Box(Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 155.dp)
            .size(1.dp).clickable { showSettings = true })
        // Settings entry is a small floating gear above the dock.
        Box(Modifier.align(Alignment.BottomEnd).padding(end = 22.dp, bottom = 150.dp)
            .size(38.dp).clip(CircleShape).background(Color.White.copy(.25f)).clickable { showSettings = true },
            contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Settings, null, tint = Color.White, modifier = Modifier.size(19.dp))
        }
    }
}

private fun openSystem(context: android.content.Context, action: String) {
    runCatching { context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

@Composable
private fun AppIcon(app: LaunchApp, showLabel: Boolean, scale: Float, compact: Boolean = false, dark: Boolean = false, onClick: () -> Unit) {
    val animatedScale by animateFloatAsState(scale, label = "iconScale")
    Column(Modifier.width(68.dp).clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Image(bitmap = app.icon.asImageBitmap(), contentDescription = app.label,
            modifier = Modifier.size((if (compact) 43 else 53).dp * animatedScale).clip(RoundedCornerShape(14.dp)))
        if (showLabel && !compact) {
            Spacer(Modifier.height(4.dp))
            Text(app.label, color = if (dark) Ink else Color.White, fontSize = 9.sp, maxLines = 1,
                textAlign = TextAlign.Center, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun RoundAction(symbol: String, onClick: () -> Unit) {
    Box(Modifier.size(39.dp).clip(CircleShape).background(Color.White.copy(.22f)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center) {
        Text(symbol, color = Color.White, fontSize = 19.sp)
    }
}

@Composable
private fun SystemTile(label: String, symbol: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(19.dp)).background(Color(0xFFD9E3EF)).clickable(onClick = onClick).padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(symbol, color = Ink, fontSize = 22.sp)
        Text(label, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Ink, fontSize = 14.sp)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
