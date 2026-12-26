package com.myspace.games

import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings as SettingsIcon
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.background
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {
    /** يتغير حتى تنعاد قراءة حالة الصلاحيات. */
    private var refresh by mutableIntStateOf(0)

    private val binderListener = Shizuku.OnBinderReceivedListener { changed() }
    private val permissionListener = Shizuku.OnRequestPermissionResultListener { _, _ -> changed() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Shizuku.addBinderReceivedListenerSticky(binderListener)
        Shizuku.addRequestPermissionResultListener(permissionListener)
        setContent { Root(refresh) }
    }

    override fun onResume() {
        super.onResume()
        changed()
    }

    private fun changed() {
        runOnUiThread { refresh++ }
    }

    override fun onDestroy() {
        Shizuku.removeBinderReceivedListener(binderListener)
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        super.onDestroy()
    }
}

fun toast(context: Context, text: String) =
    Toast.makeText(context, text, Toast.LENGTH_LONG).show()

@Composable
private fun Root(refresh: Int) {
    val context = LocalContext.current
    val store = remember { GameStore(context) }
    var accent by remember { mutableIntStateOf(store.accent()) }
    accentColor = accent
    var glowLevel by remember { mutableIntStateOf(store.prefs.getInt("glow", 1)) }
    var filter by remember { mutableIntStateOf(store.prefs.getInt("filter", 0)) }

    val colors = darkColorScheme(
        primary = Color(accent),
        onPrimary = Color.White,
        secondaryContainer = Color(accent).copy(alpha = 0.35f),
        background = Color(0xFF0A0B10),
        surface = Color(0xFF12141C),
        surfaceVariant = Color(0xFF181A24)
    )
    MaterialTheme(colorScheme = colors) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().appFilter(filter, Color(accent))) {
                    var splash by rememberSaveable { mutableStateOf(true) }
                    // المقدمة سودة كاملة، والخلفية تطلع بعدها
                    if (!splash) Backdrop(Color(accent), glowLevel)
                    Box(Modifier.fillMaxSize().background(if (splash) Color.Black else Color.Transparent).safeDrawingPadding()) {
                    val firstTime = remember { !store.prefs.getBoolean("intro_seen", false) }
                    if (splash) Splash(firstTime) {
                        store.prefs.edit().putBoolean("intro_seen", true).apply()
                        splash = false
                    }
                    else App(refresh, store) {
                        accent = store.accent()
                        glowLevel = store.prefs.getInt("glow", 1)
                        filter = store.prefs.getInt("filter", 0)
                    }
                    }
                }
            }
        }
    }
}

@Composable
private fun App(refresh: Int, store: GameStore, onThemeChanged: () -> Unit) {
    val context = LocalContext.current
    var page by remember {
        mutableIntStateOf(if (store.prefs.getBoolean("welcomed", false)) 0 else 6)
    }

    // إذا بقت الشاشة متغيرة من جلسة سابقة ترجع أول ما يصير Shizuku جاهز
    LaunchedEffect(refresh) {
        if (!OverlayService.running && Shell.ready()) Restore.all(context)
    }

    BackHandler(enabled = page != 0) { page = 0 }

    val tabs = listOf(
        "الرئيسية" to 0, "ألعابي" to 1, "التدريب" to 2, "سجلي" to 3,
        "الأدوات" to 4, "الصلاحيات" to 6, "الإعدادات" to 7
    )

    Row(Modifier.fillMaxSize()) {
        // القائمة الجانبية
        Column(
            Modifier.width(104.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Z ZONE", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            tabs.forEach { (name, id) ->
                FilledTonalButton(
                    onClick = { page = id },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(2.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (page == id) MaterialTheme.colorScheme.primary else Color(0xFF1D1F29),
                        contentColor = Color.White
                    )
                ) { Text(name, fontSize = 13.sp) }
            }
            ShizukuChip(refresh)
        }
        Box(Modifier.weight(1f).fillMaxHeight()) {
            when (page) {
                1 -> LibraryScreen(refresh, store) {
                    toast(context, "امنح صلاحية الظهور فوق التطبيقات أولاً")
                    page = 6
                }
                5 -> DeviceScreen()
                6 -> SetupScreen(refresh) {
                    store.prefs.edit().putBoolean("welcomed", true).apply()
                    page = 0
                }
                7 -> SettingsScreen(store, onThemeChanged)
                8 -> SizesScreen(store)
                9 -> AndroidView(modifier = Modifier.fillMaxSize(), factory = { it.pullsView() })
                else -> {
                    // شاشات أندرويد العادية، تنبني من جديد كل ما نفتحها
                    var version by remember { mutableIntStateOf(0) }
                    key(page, version) {
                        AndroidView(modifier = Modifier.fillMaxSize(), factory = { c ->
                            val go: (Int) -> Unit = { if (it == page) version++ else page = it }
                            when (page) {
                                2 -> c.trainScreen()
                                3 -> c.statsView()
                                4 -> c.toolsView(go)
                                else -> c.homeView(go)
                            }
                        })
                    }
                }
            }
        }
    }
}

/** حالة Shizuku بالشريط العلوي، والضغط يشغل أو يطلب السماح. */
@Composable
private fun ShizukuChip(refresh: Int) {
    val context = LocalContext.current
    val ready = remember(refresh) { Shell.ready() }
    TextButton(onClick = {
        if (ready) toast(context, "Shizuku شغال")
        else if (Shell.running()) Shell.requestPermission()
        else {
            val app = context.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
            if (app != null) context.startActivity(app)
            else toast(context, "نزّل Shizuku أولاً من Google Play")
        }
    }) {
        Text(
            if (ready) "● Shizuku" else "○ شغّل Shizuku",
            color = if (ready) Color(0xFF55CC77) else Color(0xFFFFCC66),
            fontSize = 12.sp
        )
    }
}

/** يشغل جلسة اللعب ثم اللعبة. يرجع false إذا تنقص الصلاحية. */
fun play(context: Context, store: GameStore, pkg: String): Boolean {
    if (!Settings.canDrawOverlays(context)) return false
    context.startForegroundService(Intent(context, OverlayService::class.java).putExtra("pkg", pkg))
    if (!store.launch(pkg)) toast(context, "ما كدرت أشغل اللعبة")
    return true
}