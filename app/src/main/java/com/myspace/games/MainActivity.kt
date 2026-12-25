package com.myspace.games

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import rikka.shizuku.Shizuku

private val Accent = Color(0xFFE0202A)
private val Colors = darkColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    background = Color(0xFF0E0E12),
    surface = Color(0xFF18181F),
    surfaceVariant = Color(0xFF18181F)
)

class MainActivity : ComponentActivity() {
    /** يتغير حتى تنعاد قراءة حالة الصلاحيات. */
    private var refresh by mutableIntStateOf(0)

    private val binderListener = Shizuku.OnBinderReceivedListener { changed() }
    private val permissionListener = Shizuku.OnRequestPermissionResultListener { _, _ -> changed() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Shizuku.addBinderReceivedListenerSticky(binderListener)
        Shizuku.addRequestPermissionResultListener(permissionListener)
        setContent {
            MaterialTheme(colorScheme = Colors) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface(Modifier.fillMaxSize()) {
                        Box(Modifier.safeDrawingPadding()) { App(refresh) }
                    }
                }
            }
        }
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

private fun toast(context: Context, text: String) =
    Toast.makeText(context, text, Toast.LENGTH_LONG).show()

@Composable
private fun App(refresh: Int) {
    val context = LocalContext.current
    val store = remember { GameStore(context) }
    val apps = remember { store.installedApps() }
    var saved by remember { mutableStateOf(store.saved()) }
    var screen by remember {
        mutableStateOf(if (store.prefs.getBoolean("welcomed", false)) "home" else "setup")
    }
    var editing by remember { mutableStateOf<AppInfo?>(null) }

    // إذا بقت الشاشة متغيرة من جلسة سابقة ترجع أول ما يصير Shizuku جاهز
    LaunchedEffect(refresh) {
        if (!OverlayService.running && Shell.ready()) Restore.all(context)
    }

    BackHandler(enabled = screen != "home") { screen = "home" }

    when (screen) {
        "setup" -> Setup(refresh, store) {
            store.prefs.edit().putBoolean("welcomed", true).apply()
            screen = "home"
        }
        "pick" -> Picker(apps.filter { it.pkg !in saved }, onBack = { screen = "home" }) {
            store.add(it.pkg)
            saved = store.saved()
            screen = "home"
        }
        else -> Home(
            games = apps.filter { it.pkg in saved },
            onAdd = { screen = "pick" },
            onSetup = { screen = "setup" },
            onRestore = {
                Restore.all(context) {
                    toast(context, if (it) "الشاشة على وضعها الأصلي" else "فشل: شغّل Shizuku أولاً")
                }
            },
            onPlay = { game ->
                if (!Settings.canDrawOverlays(context)) {
                    toast(context, "امنح صلاحية الظهور فوق التطبيقات أولاً")
                    screen = "setup"
                } else {
                    context.startForegroundService(
                        Intent(context, OverlayService::class.java).putExtra("pkg", game.pkg)
                    )
                    if (!store.launch(game.pkg)) toast(context, "ما كدرت أشغل اللعبة")
                }
            },
            onSettings = { editing = it }
        )
    }

    editing?.let { game ->
        GameDialog(game, store, onClose = { editing = null }) {
            store.remove(game.pkg)
            saved = store.saved()
            editing = null
        }
    }
}

@Composable
private fun GameDialog(game: AppInfo, store: GameStore, onClose: () -> Unit, onRemove: () -> Unit) {
    var config by remember(game.pkg) { mutableStateOf(store.config(game.pkg)) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(game.name) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = config.note,
                    onValueChange = { config = config.copy(note = it) },
                    label = { Text("ملاحظاتك") }
                )
                Spacer(Modifier.height(8.dp))
                Text("المنظور عند التشغيل")
                MODE_NAMES.forEachIndexed { i, name ->
                    Row(
                        Modifier.fillMaxWidth().clickable { config = config.copy(mode = i) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = config.mode == i, onClick = { config = config.copy(mode = i) })
                        Text(name)
                    }
                }
                Text(
                    "يحتاج Shizuku. قد تمنعه قوانين بعض الألعاب، وقد تظهر حواف سوداء.",
                    color = Color.Gray, fontSize = 12.sp
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("منع الإشعارات", Modifier.weight(1f))
                    Switch(checked = config.dnd, onCheckedChange = { config = config.copy(dnd = it) })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("علامة تصويب (قد تكون ممنوعة)", Modifier.weight(1f))
                    Switch(checked = config.crosshair, onCheckedChange = { config = config.copy(crosshair = it) })
                }
            }
        },
        confirmButton = {
            Button(onClick = { store.save(game.pkg, config); onClose() }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onRemove) { Text("إزالة") } }
    )
}

@Composable
private fun Setup(refresh: Int, store: GameStore, onDone: () -> Unit) {
    val context = LocalContext.current
    var advanced by remember { mutableStateOf(store.prefs.getBoolean("advanced", false)) }
    var breaks by remember { mutableStateOf(store.prefs.getInt("break_minutes", 45)) }

    // قراءة الحالة من جديد كل ما تغير refresh
    val overlay = remember(refresh) { Settings.canDrawOverlays(context) }
    val dnd = remember(refresh) {
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .isNotificationPolicyAccessGranted
    }
    val notifications = remember(refresh) {
        Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }
    val shizukuRunning = remember(refresh) { Shell.running() }
    val shizuku = remember(refresh) { Shell.ready() }

    fun open(intent: Intent) {
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            toast(context, "افتحها يدوياً من إعدادات الموبايل")
        }
    }
    val self = Uri.parse("package:${context.packageName}")

    Column(Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
        Text("الإعداد", fontSize = 24.sp, color = Accent)
        Step("🪟", "الظهور فوق التطبيقات", "حتى تطلع الدائرة فوق اللعبة. ضرورية.", overlay) {
            open(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, self))
        }
        Step("🔔", "الإشعارات", "حتى يظهر زر استرجاع الشاشة.", notifications) {
            if (Build.VERSION.SDK_INT >= 33) {
                (context as ComponentActivity).requestPermissions(
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS), 2
                )
            }
        }
        Step("🔕", "عدم الإزعاج", "لمنع الإشعارات وقت اللعب. اختيارية.", dnd) {
            open(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        }
        Step(
            "🔧", "Shizuku",
            "للمنظور واللقطة والتسجيل. مجاني وبدون روت:\n" +
                "1. نزّل Shizuku من Google Play.\n" +
                "2. فعّل خيارات المطور (اضغط رقم الإصدار 7 مرات).\n" +
                "3. فعّل التصحيح اللاسلكي (أندرويد 11+).\n" +
                "4. داخل Shizuku اختار الإقران ثم التشغيل.\n" +
                "5. ارجع هنا واضغط سماح. تعيد التشغيل بعد كل إعادة تشغيل للموبايل.",
            shizuku
        ) {
            if (shizukuRunning) Shell.requestPermission()
            else open(
                context.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
                    ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/download/"))
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("الوضع المتقدم (أشرطة التحكم اليدوي)", Modifier.weight(1f))
            Switch(checked = advanced, onCheckedChange = {
                advanced = it
                store.prefs.edit().putBoolean("advanced", it).apply()
            })
        }
        TextButton(onClick = {
            breaks = when (breaks) { 0 -> 30; 30 -> 45; 45 -> 60; else -> 0 }
            store.prefs.edit().putInt("break_minutes", breaks).apply()
        }) { Text(if (breaks == 0) "تذكير الاستراحة: متوقف" else "تذكير الاستراحة: كل $breaks دقيقة") }
        Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) { Text("تم") }
    }
}

@Composable
private fun Step(picture: String, title: String, text: String, done: Boolean, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Column(Modifier.padding(14.dp)) {
            Text("$picture  $title", fontSize = 18.sp)
            Text(text, color = Color.Gray)
            if (done) Text("✓ مفعّلة", color = Color(0xFF55CC77))
            else Button(onClick = onClick) { Text("سماح") }
        }
    }
}

@Composable
private fun Home(
    games: List<AppInfo>,
    onAdd: () -> Unit,
    onSetup: () -> Unit,
    onRestore: () -> Unit,
    onPlay: (AppInfo) -> Unit,
    onSettings: (AppInfo) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("مساحة ألعابي", fontSize = 26.sp, color = Accent)
        Row {
            TextButton(onClick = onSetup) { Text("الإعداد والصلاحيات") }
            TextButton(onClick = onRestore) { Text("استرجاع الشاشة") }
        }
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text("+ إضافة لعبة") }
        Spacer(Modifier.height(12.dp))
        if (games.isEmpty()) {
            Text("ماكو ألعاب بعد. اضغط \"إضافة لعبة\" واختار لعبتك.", color = Color.Gray)
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(games, key = { it.pkg }) { game ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(game.icon)
                        Spacer(Modifier.width(12.dp))
                        Text(game.name, Modifier.weight(1f))
                        TextButton(onClick = { onSettings(game) }) { Text("إعدادات") }
                        Button(onClick = { onPlay(game) }) { Text("تشغيل") }
                    }
                }
            }
        }
    }
}

@Composable
private fun Picker(apps: List<AppInfo>, onBack: () -> Unit, onPick: (AppInfo) -> Unit) {
    var search by remember { mutableStateOf("") }
    val shown = apps.filter { it.name.contains(search.trim(), ignoreCase = true) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        TextButton(onClick = onBack) { Text("رجوع") }
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("ابحث عن لعبة") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        LazyColumn {
            items(shown, key = { it.pkg }) { app ->
                Row(
                    Modifier.fillMaxWidth().clickable { onPick(app) }.padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIcon(app.icon)
                    Spacer(Modifier.width(12.dp))
                    Text(app.name)
                }
            }
        }
    }
}

@Composable
private fun AppIcon(icon: Drawable) {
    val bitmap = remember(icon) {
        val b = android.graphics.Bitmap.createBitmap(96, 96, android.graphics.Bitmap.Config.ARGB_8888)
        icon.setBounds(0, 0, 96, 96)
        icon.draw(android.graphics.Canvas(b))
        b.asImageBitmap()
    }
    Image(bitmap, contentDescription = null, modifier = Modifier.size(48.dp))
}