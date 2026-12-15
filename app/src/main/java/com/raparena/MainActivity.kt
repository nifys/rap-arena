package com.raparena

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.raparena.audio.BeatEngine
import com.raparena.audio.VoiceEffects
import com.raparena.audio.VoiceStudio
import com.raparena.data.ProfileStore
import com.raparena.engine.AiDifficulty
import com.raparena.engine.AiStyle
import com.raparena.engine.RapAi
import com.raparena.engine.RapEngine
import com.raparena.network.LocalBattleNetwork
import com.raparena.network.NetworkMessage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.random.Random

private val Black = Color(0xFF090909)
private val Panel = Color(0xFF171717)
private val Red = Color(0xFFF20D2F)
private val DarkRed = Color(0xFF58091A)
private val Neon = Color(0xFFFF2D50)
private val White = Color(0xFFF7F7F7)

class MainActivity : ComponentActivity() {
    private val recordPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = androidx.compose.material3.darkColorScheme(
                    primary = Red,
                    onPrimary = White,
                    background = Black,
                    surface = Panel,
                    onSurface = White
                )
            ) {
                App { permission -> recordPermission.launch(permission) }
            }
        }
        }

@Composable
fun App(requestMic: (String) -> Unit) {
    val context = LocalContext.current
    val nav = rememberNavController()
    val profileStore = remember { ProfileStore(context) }
    LaunchedEffect(Unit) { profileStore.ensureProfile() }
    val profile by profileStore.profile.collectAsState(initial = null)

    Box(Modifier.fillMaxSize().background(Black)) {
        NavHost(navController = nav, startDestination = "home", modifier = Modifier.fillMaxSize()) {
            composable("home") { HomeScreen(
                profileName = profile?.nickname ?: "MC Street",
                onNavigate = { nav.navigate(it) }
            ) }
            composable("battle/{mode}") { back ->
                val mode = back.arguments?.getString("mode") ?: "ai"
                BattleScreen(mode, profileStore, requestMic) { nav.popBackStack() }
            }
            composable("local") { LocalLobby(profileStore) { nav.popBackStack() } }
            composable("training") { TrainingScreen { nav.popBackStack() } }
            composable("profile") { ProfileScreen(profileStore) { nav.popBackStack() } }
            composable("settings") { SettingsScreen { nav.popBackStack() } }
        }
    }
}

@Composable
fun NeonLogo() {
    val transition = rememberInfiniteTransition(label = "logo")
    val glow by transition.animateFloat(
        initialValue = 0.75f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "glow"
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "RAP",
            color = Red, fontSize = 46.sp, fontWeight = FontWeight.Black,
            letterSpacing = 8.sp
        )
        Text(
            "ARENA",
            color = White.copy(alpha = glow), fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold, letterSpacing = 12.sp
        )
    }
}

@Composable
fun HomeScreen(profileName: String, onNavigate: (String) -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(32.dp))
        NeonLogo()
        Spacer(Modifier.height(18.dp))
        Text("Добро пожаловать, $profileName", color = Color(0xFFAAAAAA), fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(26.dp))
        ArenaButton("БЫСТРЫЙ БАТТЛ") { onNavigate("battle/quick") }
        ArenaButton("ИГРА С ИИ") { onNavigate("battle/ai") }
        ArenaButton("ЛОКАЛЬНАЯ СЕТЬ") { onNavigate("local") }
        ArenaButton("ТРЕНИРОВКА") { onNavigate("training") }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ArenaButton("ПРОФИЛЬ", Modifier.weight(1f)) { onNavigate("profile") }
            ArenaButton("НАСТРОЙКИ", Modifier.weight(1f)) { onNavigate("settings") }
        }
    }
}

@Composable
fun ArenaButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(58.dp).padding(vertical = 5.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Panel),
        shape = RoundedCornerShape(12.dp),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
    ) {
        Text(text, color = if (text.contains("БАТТЛ") || text.contains("ИИ")) White else Color(0xFFCCCCCC),
            fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BattleTopBar(title: String, onBack: () -> Unit) {
    TopAppBar(
        title = { Text(title, fontWeight = FontWeight.Black) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Black)
    )
}

@Composable
fun BattleScreen(mode: String, store: ProfileStore, requestMic: (String) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val studio = remember { VoiceStudio(context) }
    val beat = remember { BeatEngine() }
    DisposableEffect(Unit) {
        beat.startBattleBeat()
        onDispose { beat.release(); studio.release() }
    }
    var round by remember { mutableIntStateOf(1) }
    val rounds = 3
    var seconds by remember { mutableIntStateOf(60) }
    var topic by remember { mutableStateOf(RapEngine.topics.random()) }
    var playerText by remember { mutableStateOf("") }
    var aiText by remember { mutableStateOf("") }
    var playerScore by remember { mutableIntStateOf(0) }
    var aiScore by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf("prepare") }
    var recording by remember { mutableStateOf(false) }
    var effects by remember { mutableStateOf(VoiceEffects()) }
    var resultText by remember { mutableStateOf("") }

    LaunchedEffect(round, phase) {
        if (phase == "battle") {
            seconds = 60
            while (seconds > 0 && phase == "battle") {
                delay(1000)
                seconds--
            }
            if (phase == "battle") phase = "player"
        }
    }

    fun finishRound() {
        val score = RapEngine.score(playerText, topic)
        val aiReply = RapAi.respond(playerText, topic, AiStyle.entries.random(), AiDifficulty.HARD)
        aiText = aiReply
        val aiScoreBreak = RapEngine.score(aiReply, topic)
        playerScore += score.total
        aiScore += aiScoreBreak.total
        resultText = "Рифмы ${score.rhymesafe()} · Оригинальность ${score.originality}/25\nПанч ${score.punch}/20 · Тема ${score.topic}/20\nСловарь ${score.vocabulary}/20 · Ритм ${score.rhythm}/15"
        phase = "result"
    }

    Scaffold(containerColor = Black, topBar = { BattleTopBar("БАТТЛ · РАУНД $round/$rounds", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Тема раунда", color = Red, fontWeight = FontWeight.Bold)
                    Text(topic, color = White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(8.dp))
                    Text("Задание: ${RapEngine.randomTasks.random()}", color = Color(0xFFBBBBBB))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                ScoreCard("ТЫ", playerScore)
                Text(if (seconds > 9) "$seconds" else "0$seconds", color = Neon,
                    fontSize = 36.sp, fontWeight = FontWeight.Black)
                ScoreCard("ИИ", aiScore)
            }
            if (phase == "prepare") {
                Text("Раунд готов", color = White, fontWeight = FontWeight.Bold)
                Button(onClick = { phase = "battle" }, modifier = Modifier.fillMaxWidth()) {
                    Text("НАЧАТЬ ОТСЧЁТ")
                }
            } else {
                OutlinedTextField(
                    value = playerText,
                    onValueChange = { playerText = it },
                    modifier = Modifier.fillMaxWidth().height(150.dp),
                    label = { Text("Твой панч") },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Panel, unfocusedContainerColor = Panel,
                        focusedTextColor = White, unfocusedTextColor = White
                    )
                )
                Row(Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        requestMic(Manifest.permission.RECORD_AUDIO)
                        if (!recording) {
                            recording = studio.startRecording()
                        } else {
                            studio.stopRecording()
                            recording = false
                        }
                    }) {
                        Icon(Icons.Default.Mic, null, tint = if (recording) Red else White)
                    }
                    IconButton(onClick = { studio.play(effects) }) {
                        Icon(Icons.Default.PlayArrow, null, tint = White)
                    }
                    Text(if (recording) "ИДЁТ ЗАПИСЬ" else "МИКРОФОН", color = Color(0xFFBBBBBB))
                }
                Waveform(recording)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EffectChip("PITCH", effects.pitch != 1f) { effects = effects.copy(pitch = if (effects.pitch == 1f) 1.35f else 1f) }
                    EffectChip("BASS", effects.bassBoost) { effects = effects.copy(bassBoost = !effects.bassBoost) }
                    EffectChip("ROBOT", effects.robot) { effects = effects.copy(robot = !effects.robot) }
                    EffectChip("REVERB", effects.reverb) { effects = effects.copy(reverb = !effects.reverb) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EffectChip("RADIO", effects.radio) { effects = effects.copy(radio = !effects.radio) }
                    EffectChip("ECHO", effects.echo) { effects = effects.copy(echo = !effects.echo) }
                    EffectChip("DISTORT", effects.distortion) { effects = effects.copy(distortion = !effects.distortion) }
                    EffectChip("NORMAL", effects.normalize) { effects = effects.copy(normalize = !effects.normalize) }
                }
                Button(onClick = { finishRound() }, enabled = playerText.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Red)) {
                    Text("ОТВЕТИТЬ")
                }
            }
            AnimatedVisibility(visible = phase == "result") {
                Card(colors = CardDefaults.cardColors(containerColor = DarkRed), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Соперник:", color = Neon, fontWeight = FontWeight.Bold)
                        Text(aiText, color = White)
                        Spacer(Modifier.height(12.dp))
                        Text("Оценка раунда", color = Neon, fontWeight = FontWeight.Bold)
                        Text(resultText, color = White)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = {
                            if (round >= rounds) {
                                phase = "finished"
                                scope.launch { store.recordBattle(mode, "Rap AI", playerScore, aiScore) }
                            } else {
                                round++
                                topic = RapEngine.topics.random()
                                playerText = ""
                                aiText = ""
                                resultText = ""
                                seconds = 60
                                phase = "prepare"
                            }
                        }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (round >= rounds) "ЗАВЕРШИТЬ" else "СЛЕДУЮЩИЙ РАУНД")
                        }
                    }
                }
            }
            if (phase == "finished") {
                val won = playerScore >= aiScore
                Text(if (won) "ПОБЕДА!" else "ПОРАЖЕНИЕ", color = if (won) Neon else Color(0xFF888888),
                    fontSize = 34.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth())
                Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("В МЕНЮ") }
            }
        }
    }
}

private fun com.raparena.engine.ScoreBreakdown.rhymesafe() = rhyme

@Composable
fun ScoreCard(name: String, score: Int) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(name, color = Color(0xFFBBBBBB), fontSize = 12.sp)
            Text("$score", color = White, fontWeight = FontWeight.Black, fontSize = 20.sp)
        }
    }
}

@Composable
fun EffectChip(label: String, active: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.height(38.dp),
        colors = ButtonDefaults.buttonColors(containerColor = if (active) Red else Panel),
        shape = RoundedCornerShape(18.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)
    ) { Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
}

@Composable
fun Waveform(active: Boolean) {
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "phase")
    Canvas(Modifier.fillMaxWidth().height(42.dp).background(Black)) {
        val random = Random(42)
        repeat(32) { i ->
            val h = if (active) (12 + random.nextInt(25) * phase) else 6f
            drawLine(Red, Offset(i * size.width / 31, size.height / 2 - h),
                Offset(i * size.width / 31, size.height / 2 + h), 3f)
        }
    }
}

@Composable
fun LocalLobby(store: ProfileStore, onBack: () -> Unit) {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val network = remember { LocalBattleNetwork() }
        val profile by store.profile.collectAsState(initial = null)
        var name by remember { mutableStateOf(profile?.nickname ?: "MC Street") }
        var ip by remember { mutableStateOf("") }
        var status by remember { mutableStateOf("Выберите действие") }
        var foundRooms by remember { mutableStateOf(listOf<Pair<String, String>>()) }
        var roundText by remember { mutableStateOf("") }
        var roundNumber by remember { mutableIntStateOf(1) }
        var roundSeconds by remember { mutableIntStateOf(60) }
        var battleStarted by remember { mutableStateOf(false) }
        DisposableEffect(Unit) { onDispose { network.close() } }

        LaunchedEffect(Unit) {
            network.events.collectLatest { msg ->
                when (msg.type) {
                    "hello" -> status = "Подключено: ${msg.name.ifBlank { "соперник" }}"
                    "text" -> status = "Соперник прислал текст: ${msg.text}"
                    "round" -> {
                        roundNumber = msg.round
                        roundSeconds = msg.seconds
                        battleStarted = true
                        status = "Раунд ${msg.round}, общий таймер ${msg.seconds} сек"
                    }
                    "audio" -> status = "Получена аудиозапись раунда ${msg.round}"
                    "disconnected" -> status = "Соперник отключился — переподключение доступно через IP"
                    "winner" -> status = "Результат получен"
                }
            }
        }

        LaunchedEffect(battleStarted, roundSeconds) {
            if (battleStarted && roundSeconds > 0) {
                delay(1000)
                roundSeconds--
            }
        }

        Scaffold(containerColor = Black, topBar = { BattleTopBar("ЛОКАЛЬНАЯ СЕТЬ", onBack) }) { pad ->
            Column(Modifier.fillMaxSize().padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Имя в комнате") },
                    modifier = Modifier.fillMaxWidth())
                Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(status, color = White, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = {
                            val hostIp = network.hostRoom(name)
                            status = if (hostIp != null) "Комната создана. IP: $hostIp" else "Не удалось запустить сервер"
                        }, modifier = Modifier.fillMaxWidth()) { Text("СОЗДАТЬ КОМНАТУ") }
                    }
                }
                Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(ip, { ip = it }, label = { Text("IP первого устройства") },
                            modifier = Modifier.fillMaxWidth())
                        Button(onClick = {
                            status = if (network.connect(ip.trim(), name)) "Подключение установлено" else "Нет ответа на $ip"
                        }, modifier = Modifier.fillMaxWidth()) { Text("ПОДКЛЮЧИТЬСЯ ПО IP") }
                        Button(onClick = {
                            status = "Поиск в сети..."
                            network.discover { roomName, roomIp ->
                                foundRooms = (foundRooms + (roomName to roomIp)).distinct()
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("НАЙТИ КОМНАТУ") }
                        foundRooms.forEach { room ->
                            Button(onClick = {
                                ip = room.second
                                status = if (network.connect(room.second, name)) "Подключено к ${room.first}" else "Не удалось подключиться"
                            }, modifier = Modifier.fillMaxWidth()) { Text("${room.first} · ${room.second}") }
                        }
                    }
                }
                Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ОБЩИЙ РАУНД ${roundNumber} · $roundSeconds сек", color = Red, fontWeight = FontWeight.Black)
                        OutlinedTextField(
                            value = roundText,
                            onValueChange = { roundText = it },
                            label = { Text("Выступление для соперника") },
                            modifier = Modifier.fillMaxWidth().height(120.dp)
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    battleStarted = true
                                    roundSeconds = 60
                                    network.send(NetworkMessage("round", round = roundNumber, seconds = roundSeconds))
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("СТАРТ") }
                            Button(
                                onClick = { network.send(NetworkMessage("text", text = roundText, round = roundNumber)) },
                                enabled = roundText.isNotBlank(),
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Red)
                            ) { Text("ОТПРАВИТЬ") }
                        }
                    }
                }
                Text("Текстовые раундовые сообщения передаются по TCP:7777.", color = Color(0xFF888888), fontSize = 12.sp)
            }
        }
    }

    @Composable
    fun TrainingScreen(onBack: () -> Unit) {
        var topic by remember { mutableStateOf(RapEngine.topics.random()) }
        var text by remember { mutableStateOf("") }
        var score by remember { mutableStateOf<com.raparena.engine.ScoreBreakdown?>(null) }
        Scaffold(containerColor = Black, topBar = { BattleTopBar("ТРЕНИРОВКА", onBack) }) { pad ->
            Column(Modifier.fillMaxSize().padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Тема", color = Red, fontWeight = FontWeight.Bold)
                        Text(topic, color = White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { topic = RapEngine.topics.random() }) { Text("НОВАЯ ТЕМА") }
                    }
                }
                OutlinedTextField(text, { text = it }, label = { Text("Напиши 2-4 строки") },
                    modifier = Modifier.fillMaxWidth().height(180.dp))
                Button(onClick = { score = RapEngine.score(text, topic) },
                    enabled = text.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("ПРОВЕРИТЬ ПАНЧЛАЙН") }
                score?.let {
                    Card(colors = CardDefaults.cardColors(containerColor = DarkRed), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Общий балл: ${it.total}/120", color = Neon, fontWeight = FontWeight.Black)
                            Text("Рифмы ${it.rhyme} · Оригинальность ${it.originality}\nПанч ${it.punch} · Тема ${it.topic}\nСловарь ${it.vocabulary} · Ритм ${it.rhythm}", color = White)
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun ProfileScreen(store: ProfileStore, onBack: () -> Unit) {
        val profile by store.profile.collectAsState(initial = null)
        val battles by store.battles.collectAsState(initial = emptyList())
        val scope = rememberCoroutineScope()
        Scaffold(containerColor = Black, topBar = { BattleTopBar("ПРОФИЛЬ", onBack) }) { pad ->
            Column(Modifier.fillMaxSize().padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val p = profile
                if (p != null) {
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(82.dp).clip(CircleShape).background(Brush.radialGradient(listOf(Red, DarkRed))),
                                contentAlignment = Alignment.Center) {
                                Text(p.nickname.take(2).uppercase(), color = White, fontSize = 24.sp, fontWeight = FontWeight.Black)
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(p.nickname, { scope.launch { store.updateProfile(p.copy(nickname = it)) } },
                                label = { Text("Никнейм") }, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(8.dp))
                            Text("Уровень ${p.level}", color = Neon, fontWeight = FontWeight.Black)
                            LinearProgressIndicator(progress = (p.xp % 500) / 500f,
                                modifier = Modifier.fillMaxWidth().height(8.dp), color = Red)
                            Text("Опыт ${p.xp}", color = Color(0xFFBBBBBB))
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatCard("ПОБЕДЫ", p.wins, Modifier.weight(1f))
                        StatCard("ПОРАЖЕНИЯ", p.losses, Modifier.weight(1f))
                        StatCard("РЕКОРД", p.bestScore, Modifier.weight(1f))
                    }
                }
                Text("ИСТОРИЯ БАТТЛОВ", color = Red, fontWeight = FontWeight.Black)
                battles.forEach { battle ->
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(battle.opponent, color = White, fontWeight = FontWeight.Bold)
                                Text(battle.mode, color = Color(0xFF888888), fontSize = 12.sp)
                            }
                            Text("${battle.playerScore}:${battle.opponentScore}",
                                color = if (battle.won) Neon else Color(0xFF888888), fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun StatCard(title: String, value: Int, modifier: Modifier) {
        Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = Panel)) {
            Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, color = Color(0xFF888888), fontSize = 10.sp)
                Text("$value", color = White, fontWeight = FontWeight.Black)
            }
        }
    }

    @Composable
    fun SettingsScreen(onBack: () -> Unit) {
        var music by remember { mutableStateOf(0.8f) }
        var effects by remember { mutableStateOf(0.8f) }
        Scaffold(containerColor = Black, topBar = { BattleTopBar("НАСТРОЙКИ", onBack) }) { pad ->
            Column(Modifier.fillMaxSize().padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Text("Музыка", color = White, fontWeight = FontWeight.Bold)
                Slider(music, { music = it }, colors = androidx.compose.material3.SliderDefaults.colors(
                    thumbColor = Red, activeTrackColor = Red))
                Text("Эффекты", color = White, fontWeight = FontWeight.Bold)
                Slider(effects, { effects = it }, colors = androidx.compose.material3.SliderDefaults.colors(
                    thumbColor = Red, activeTrackColor = Red))
                Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("RAP ARENA", color = Red, fontWeight = FontWeight.Black)
                        Text("Android 8.0+ · Локальная сеть · Оффлайн ИИ", color = Color(0xFFBBBBBB))
                    }
                }
            }
        }
    }
}
