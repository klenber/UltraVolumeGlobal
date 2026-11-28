package com.ultravolume.global

import android.content.*
import android.net.Uri
import android.os.Bundle
import android.os.IBinder
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {
    private var engine: DspEngine? = null
    private var serviceBound = false
    private lateinit var routeMonitor: AudioRouteMonitor
    private val prefs by lazy { getSharedPreferences("ultravolume", MODE_PRIVATE) }
    private var routes by mutableStateOf<List<AudioRoute>>(emptyList())
    private var status by mutableStateOf("Conectando motor…")
    private var shizuku by mutableStateOf("Consultando Shizuku…")
    private var bands by mutableStateOf<List<EqBand>>(emptyList())
    private var boost by mutableIntStateOf(125)
    private var bass by mutableIntStateOf(20)
    private var profile by mutableStateOf(AudioProfile.BALANCED)
    private var autoProfile by mutableStateOf(true)
    private var loaded by mutableStateOf(false)
    private var playing by mutableStateOf(false)
    private var eqEnabled by mutableStateOf(true)
    private var bassEnabled by mutableStateOf(true)

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val service = (binder as DspPlaybackService.LocalBinder).service
            engine = service.engine
            serviceBound = true
            engine?.setBoostPercent(boost)
            engine?.setBass(bass)
            engine?.setEqEnabled(eqEnabled)
            engine?.setBassEnabled(bassEnabled)
            engine?.onBandsChanged = { values -> runOnUiThread { bands = values } }
            engine?.onPlaybackChanged = { value -> runOnUiThread { playing = value } }
            engine?.setProfile(profile)
            bands = engine?.bands().orEmpty()
            status = "Motor conectado. Selecciona un archivo de audio."
        }
        override fun onServiceDisconnected(name: ComponentName?) {
            engine = null
            serviceBound = false
            status = "Servicio desconectado."
        }
    }

    private val picker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            val e = engine
            if (e == null) status = "El motor aún se está conectando."
            else e.load(uri) { ok, message ->
                runOnUiThread { loaded = ok; status = message; bands = e.bands() }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        boost = prefs.getInt("boost", 125)
        bass = prefs.getInt("bass", 20)
        autoProfile = prefs.getBoolean("auto_profile", true)
        eqEnabled = prefs.getBoolean("eq_enabled", true)
        bassEnabled = prefs.getBoolean("bass_enabled", true)
        profile = runCatching { AudioProfile.valueOf(prefs.getString("profile", "BALANCED")!!) }.getOrDefault(AudioProfile.BALANCED)
        routeMonitor = AudioRouteMonitor(this) { found ->
            routes = found
            if (autoProfile) {
                val routeProfile = AudioProfile.forRoute(found.firstOrNull()?.type)
                applyProfile(routeProfile, persist = false)
            }
        }
        startService(Intent(this, DspPlaybackService::class.java))
        bindService(Intent(this, DspPlaybackService::class.java), connection, Context.BIND_AUTO_CREATE)
        shizuku = ShizukuDiagnostics.status()

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Screen(
                    status, shizuku, routes, bands, boost, bass, profile, autoProfile,
                    loaded, playing, eqEnabled, bassEnabled,
                    onPick = { picker.launch(arrayOf("audio/*")) },
                    onPlay = {
                        startService(Intent(this, DspPlaybackService::class.java).setAction(DspPlaybackService.ACTION_PLAY))
                        if (engine?.play() == true) status = "Reproduciendo con DSP."
                        else status = "No se pudo iniciar. Comprueba que el audio esté preparado."
                    },
                    onPause = { startService(Intent(this, DspPlaybackService::class.java).setAction(DspPlaybackService.ACTION_PAUSE)); engine?.pause() },
                    onBoost = { boost = it; prefs.edit().putInt("boost", it).apply(); engine?.setBoostPercent(it) },
                    onBass = { bass = it; prefs.edit().putInt("bass", it).apply(); engine?.setBass(it) },
                    onEq = { eqEnabled = it; prefs.edit().putBoolean("eq_enabled", it).apply(); engine?.setEqEnabled(it) },
                    onBassToggle = { bassEnabled = it; prefs.edit().putBoolean("bass_enabled", it).apply(); engine?.setBassEnabled(it) },
                    onProfile = { applyProfile(it, true) },
                    onAuto = { autoProfile = it; prefs.edit().putBoolean("auto_profile", it).apply(); if (it) routeMonitor.refresh() },
                    onBand = { i, level -> engine?.setBand(i, level); bands = engine?.bands().orEmpty() }
                )
            }
        }
    }

    private fun applyProfile(value: AudioProfile, persist: Boolean) {
        profile = value
        engine?.setProfile(value)
        bands = engine?.bands().orEmpty()
        if (persist) prefs.edit().putString("profile", value.name).apply()
    }

    override fun onStart() {
        super.onStart()
        routeMonitor.start()
    }

    override fun onStop() {
        routeMonitor.stop()
        super.onStop()
    }

    override fun onDestroy() {
        if (serviceBound) unbindService(connection)
        super.onDestroy()
    }
}

@Composable
private fun Screen(
    status: String, shizuku: String, routes: List<AudioRoute>, bands: List<EqBand>,
    boost: Int, bass: Int, profile: AudioProfile, autoProfile: Boolean,
    loaded: Boolean, playing: Boolean, eqEnabled: Boolean, bassEnabled: Boolean,
    onPick: () -> Unit, onPlay: () -> Unit, onPause: () -> Unit,
    onBoost: (Int) -> Unit, onBass: (Int) -> Unit, onEq: (Boolean) -> Unit,
    onBassToggle: (Boolean) -> Unit, onProfile: (AudioProfile) -> Unit,
    onAuto: (Boolean) -> Unit, onBand: (Int, Int) -> Unit
) {
    var boostValue by remember(boost) { mutableFloatStateOf(boost.toFloat()) }
    var bassValue by remember(bass) { mutableFloatStateOf(bass.toFloat()) }
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text("ULTRAVOLUME GLOBAL", style = MaterialTheme.typography.headlineSmall)
            Text("VERSIÓN 2.4.0 • PERFILES INTELIGENTES")
            Spacer(Modifier.height(12.dp))
            Text(status, style = MaterialTheme.typography.bodySmall)
            Text("${boostValue.toInt()}% • Ganancia digital objetivo", style = MaterialTheme.typography.titleLarge)
            Slider(boostValue, { boostValue = it }, valueRange = 100f..400f, steps = 2)
            Button(onClick = { onBoost(boostValue.toInt()) }) { Text("Aplicar ganancia") }
            Text("La ganancia se aplica al reproductor interno, no globalmente.", style = MaterialTheme.typography.bodySmall)
            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            Text("REPRODUCTOR", style = MaterialTheme.typography.titleMedium)
            Button(onClick = onPick) { Text("Seleccionar archivo de audio") }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(enabled = loaded && !playing, onClick = onPlay) { Text("Reproducir") }
                OutlinedButton(enabled = loaded && playing, onClick = onPause) { Text("Pausar") }
            }
            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            Text("PERFILES DE SONIDO", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Automático según salida")
                Spacer(Modifier.width(8.dp))
                Switch(autoProfile, onAuto)
            }
            Text("Perfil actual: ${profile.label}")
            AudioProfile.values().toList().chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { item ->
                        OutlinedButton(onClick = { onProfile(item) }) { Text(item.label) }
                    }
                }
            }
            Text("Automático detecta la ruta de salida (altavoz, cable, USB o Bluetooth); no detecta qué aplicación está reproduciendo.", style = MaterialTheme.typography.bodySmall)
            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            Text("ECUALIZADOR", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Activar EQ"); Spacer(Modifier.width(8.dp)); Switch(eqEnabled, onEq)
            }
            bands.forEach { band ->
                var level by remember(band.index, band.levelMb) { mutableFloatStateOf(band.levelMb.toFloat()) }
                Text("${band.centerHz} Hz • ${"%.1f".format(level / 100f)} dB")
                Slider(level, { level = it }, onValueChangeFinished = { onBand(band.index, level.toInt()) },
                    valueRange = band.minMb.toFloat()..band.maxMb.toFloat())
            }
            if (bands.isEmpty()) Text("Carga audio para consultar las bandas que ofrece el dispositivo.", style = MaterialTheme.typography.bodySmall)
            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            Text("BASS BOOST", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Activar"); Spacer(Modifier.width(8.dp)); Switch(bassEnabled, onBassToggle)
            }
            Text("Intensidad ${bassValue.toInt()}%")
            Slider(bassValue, { bassValue = it }, valueRange = 0f..100f)
            Button(onClick = { onBass(bassValue.toInt()) }) { Text("Aplicar graves") }
            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            Text("SALIDAS DETECTADAS", style = MaterialTheme.typography.titleMedium)
            routes.forEach { Text("• ${it.type}: ${it.name}", style = MaterialTheme.typography.bodySmall) }
            Text("SHIZUKU: $shizuku", style = MaterialTheme.typography.bodySmall)
            Text("Seguridad: evita niveles altos, especialmente con auriculares. 400% equivale aproximadamente a +12 dB y puede distorsionar.", style = MaterialTheme.typography.bodySmall)
        }
    }
}
