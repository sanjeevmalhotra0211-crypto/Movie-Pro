package com.movieshorts.pro

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun SectionLabel(text: String) {
    Text(text, color = Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
}

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    Column(modifier.clip(RoundedCornerShape(20.dp)).background(CardC).clickable { onClick() }.padding(16.dp)) {
        Text(label, color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(6.dp))
        Text(value, fontSize = 26.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun HomeScreen(store: Store, tick: Int, go: (Screen) -> Unit, tab: (Screen) -> Unit) {
    val ctx = LocalContext.current
    val projects = remember(tick) { store.projects() }
    var coins by remember { mutableIntStateOf(store.coins) }
    var unread by remember { mutableIntStateOf(0) }
    var startUpload by remember { mutableStateOf(false) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    LaunchedEffect(tick) {
        val w = Api.get("wallet", store.token)
        if (w.has("coins")) { store.coins = w.getInt("coins"); coins = store.coins }
        val n = Api.get("notifications&since=${store.seenNotif}", store.token)
        unread = n.optJSONArray("items")?.length() ?: 0
    }
    val latest = projects.firstOrNull()
    val totalClips = projects.sumOf { it.clips.size }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.logo_icon), null, Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)))
            Spacer(Modifier.width(10.dp))
            Text(buildAnnotatedString { append("MovieShorts "); withStyle(SpanStyle(color = Cyan)) { append("Pro") } }, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Row(Modifier.clip(RoundedCornerShape(20.dp)).background(CardC).clickable { go(Screen.Wallet) }.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("🪙 $coins", fontWeight = FontWeight.Bold, color = Cyan)
            }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.clip(CircleShape).background(CardC).clickable { go(Screen.Notifications) }.padding(10.dp)) {
                Text("🔔", fontSize = 18.sp)
                if (unread > 0) Box(Modifier.size(9.dp).clip(CircleShape).background(Color(0xFFFF4D4D)).align(Alignment.TopEnd))
            }
        }

        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(Color(0xFF0D2B66), Color(0xFF34155E)))).padding(22.dp)) {
            SectionLabel("YOUR PERSONAL MOVIE STUDIO")
            Spacer(Modifier.height(12.dp))
            Text("Poori movie ko\nshorts mein badlo.", fontSize = 27.sp, fontWeight = FontWeight.Bold, lineHeight = 33.sp)
            Spacer(Modifier.height(8.dp))
            Text("Movie chuno, project ka naam do, aur 1 / 1.5 / 3 / 5 min ki clips apne aap ban jayengi.", color = Color(0xFFB8C4E0), fontSize = 14.sp)
            Spacer(Modifier.height(18.dp))
            Button(onClick = { startUpload = true }, Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(18.dp)) {
                Text("＋  Upload your movie", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Projects", "${projects.size}", Modifier.weight(1f)) { tab(Screen.Projects) }
            StatCard("Short clips", "$totalClips", Modifier.weight(1f)) { tab(Screen.Projects) }
            StatCard("Coins", "$coins", Modifier.weight(1f)) { go(Screen.Wallet) }
        }

        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(CardC).padding(18.dp)) {
            SectionLabel("PROCESSING STATUS")
            Spacer(Modifier.height(10.dp))
            if (latest == null) Text("Pehla project banane ke liye movie chuno.", fontSize = 16.sp)
            else {
                val done = latest.clips.count { it.status == "exported" }
                Text("${latest.name}: $done / ${latest.clips.size} clips export ho chuki", fontSize = 16.sp)
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(progress = { done.toFloat() / latest.clips.size.coerceAtLeast(1) }, Modifier.fillMaxWidth().height(6.dp).clip(CircleShape), color = Cyan, trackColor = Color(0xFF1B2744))
            }
        }

        SectionLabel("GENERATED CLIPS")
        if (latest == null) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(CardC).padding(18.dp)) {
                Text("Aapki clips yahan dikhengi", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("Har clip 1, 1.5, 3 ya 5 minute ki hogi. Aakhri clip chhoti ho sakti hai.", color = Muted)
            }
        } else {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (c in latest.clips.take(12)) {
                    Column(Modifier.width(112.dp).clip(RoundedCornerShape(18.dp)).background(CardC).clickable { go(Screen.Detail(latest.id)) }.padding(14.dp)) {
                        Text(if (c.status == "exported") "✅" else if (c.status == "edited") "✏️" else "🎞️", fontSize = 22.sp)
                        Text("Clip ${c.no}", fontWeight = FontWeight.Bold)
                        Text("${fmtTime(c.startMs)}–${fmtTime(c.endMs)}", color = Muted, fontSize = 11.sp)
                    }
                }
            }
            TextButton(onClick = { go(Screen.Detail(latest.id)) }) { Text("Saari clips dekho →") }
        }
        Spacer(Modifier.height(8.dp))
    }
    UploadFlow(store, startUpload, { startUpload = false }) { go(Screen.Detail(it)) }
}

@Composable
fun UploadScreen(store: Store, go: (Screen) -> Unit) {
    var start by remember { mutableStateOf(false) }
    var perClip by remember { mutableIntStateOf(5) }
    LaunchedEffect(Unit) { val c = Api.get("config", null); if (c.has("coins_per_clip")) perClip = c.getInt("coins_per_clip") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Movie Upload", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        for ((n, t, d) in listOf(
            Triple("1", "Project ka naam", "Naam doge to clips 'Naam Clip 1, Clip 2…' ban jayengi."),
            Triple("2", "Movie chuno", "Apne phone se poori movie select karo."),
            Triple("3", "Clip duration", "1 / 1.5 / 3 / 5 minute mein se chuno.")
        )) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(CardC).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).clip(CircleShape).background(Blue), contentAlignment = Alignment.Center) { Text(n, fontWeight = FontWeight.Bold) }
                Spacer(Modifier.width(14.dp))
                Column { Text(t, fontWeight = FontWeight.Bold); Text(d, color = Muted, fontSize = 13.sp) }
            }
        }
        Text("🪙 Har clip ke $perClip coins katenge. Clips ban jaate hi coins balance se ghat jayenge aur Wallet history mein dikhenge.", color = Muted, fontSize = 13.sp)
        Button(onClick = { start = true }, Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(18.dp)) { Text("＋  Movie Upload Karo", fontWeight = FontWeight.Bold, fontSize = 16.sp) }
    }
    UploadFlow(store, start, { start = false }) { go(Screen.Detail(it)) }
}

@Composable
fun UploadFlow(store: Store, trigger: Boolean, consumed: () -> Unit, onCreated: (Long) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(0) }
    var pname by remember { mutableStateOf("") }
    var uri by remember { mutableStateOf<Uri?>(null) }
    var durMs by remember { mutableLongStateOf(0L) }
    var sel by remember { mutableIntStateOf(90) }
    var perClip by remember { mutableIntStateOf(5) }
    var coins by remember { mutableIntStateOf(store.coins) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(trigger) {
        if (trigger) {
            step = 1; coins = store.coins; consumed()
            val c = Api.get("config", null)
            if (c.has("coins_per_clip")) perClip = c.getInt("coins_per_clip")
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u == null) { step = 0 } else {
            try { ctx.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (e: Exception) { }
            val d = videoDuration(ctx, u)
            if (d <= 0) { Toast.makeText(ctx, "Ye video read nahi ho paayi", Toast.LENGTH_LONG).show(); step = 0 }
            else { durMs = d; uri = u; coins = store.coins; step = 2 }
        }
    }
    if (step == 1) {
        AlertDialog(
            onDismissRequest = { step = 0 },
            title = { Text("Project ka naam") },
            text = { Field(pname, { pname = it }, "Project Name") },
            confirmButton = {
                Button(onClick = {
                    if (pname.isBlank()) Toast.makeText(ctx, "Project ka naam daalo", Toast.LENGTH_SHORT).show()
                    else picker.launch(arrayOf("video/*"))
                }) { Text("Movie Chuno") }
            },
            dismissButton = { TextButton(onClick = { step = 0 }) { Text("Cancel") } }
        )
    }
    if (step == 2 && uri != null) {
        val n = ((durMs + sel * 1000L - 1) / (sel * 1000L)).toInt()
        val total = n * perClip
        AlertDialog(
            onDismissRequest = { if (!busy) step = 0 },
            title = { Text("Clip duration chuno") },
            text = {
                Column {
                    Text("Movie: ${fmtTime(durMs)}", color = Muted)
                    for ((sec, label) in listOf(60 to "1 min", 90 to "1.5 min", 180 to "3 min", 300 to "5 min")) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = sel == sec, onClick = { sel = sec })
                            Text(label)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("$n clips × $perClip coins = $total coins", color = Cyan, fontWeight = FontWeight.Bold)
                    Text("Aapka balance: $coins coins", color = if (coins >= total) Muted else Color(0xFFFF7777))
                    if (coins < total) Text("Coins kam hain. Pehle Wallet se coins add karo.", color = Color(0xFFFF7777), fontSize = 12.sp)
                }
            },
            confirmButton = {
                Button(enabled = !busy && coins >= total, onClick = {
                    scope.launch {
                        busy = true
                        val secs = ((durMs + 999) / 1000).toInt()
                        val r = Api.post("project_create", JSONObject().put("name", pname.trim()).put("movie_name", pname.trim()).put("movie_duration", secs).put("clip_seconds", sel), store.token)
                        busy = false
                        if (r.has("error")) { Toast.makeText(ctx, r.optString("error"), Toast.LENGTH_LONG).show(); return@launch }
                        store.coins = r.optInt("coins", store.coins)
                        val p = buildProject(pname.trim(), uri.toString(), durMs, sel)
                        val all = store.projects(); all.add(0, p); store.save(all)
                        Toast.makeText(ctx, "${r.optInt("charged")} coins kat gaye · ${p.clips.size} clips ban gayi ✅", Toast.LENGTH_LONG).show()
                        step = 0; pname = ""; uri = null
                        onCreated(p.id)
                    }
                }) { Text(if (busy) "Ban rahi hain…" else "Clips Banao") }
            },
            dismissButton = { TextButton(onClick = { step = 0 }, enabled = !busy) { Text("Cancel") } }
        )
    }
}
