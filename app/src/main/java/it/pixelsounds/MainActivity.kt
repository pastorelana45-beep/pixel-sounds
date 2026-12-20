package it.pixelsounds

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

data class Sound(val id: String, val name: String, val emoji: String, val detail: String)
val sounds = listOf(
    Sound("rain","Pioggia","🌧️","Pioggia morbida e costante"),
    Sound("ocean","Onde del mare","🌊","Onde lente sulla riva"),
    Sound("white","Rumore bianco","◌","Suono uniforme e brillante"),
    Sound("brown","Rumore marrone","🟤","Basso, profondo e avvolgente"),
    Sound("pink","Rumore rosa","🌸","Equilibrato e delicato"),
    Sound("forest","Foresta","🌳","Atmosfera naturale"),
    Sound("fire","Camino","🔥","Crepitio caldo e rilassante"),
    Sound("fan","Ventilatore","🌀","Ronzio regolare"),
    Sound("thunder","Temporale","⛈️","Pioggia e tuoni lontani"),
    Sound("wind","Vento","🌬️","Soffio d'aria continuo")
)
private val bg = Color(0xFF101418)
private val panel = Color(0xFF1B2229)
private val mint = Color(0xFF9BE7C4)

class MainActivity : ComponentActivity() {
    private val requestPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent { PixelSoundsScreen(
            onPlay = { id, volume -> startSound(id, volume) },
            onStop = { stopSound() },
            onTimer = { minutes -> SoundService.setTimer(this, minutes) }
        ) }
    }
    private fun startSound(id: String, volume: Float) {
        val i = Intent(this, SoundService::class.java).apply {
            action = SoundService.ACTION_PLAY
            putExtra(SoundService.EXTRA_SOUND, id)
            putExtra(SoundService.EXTRA_VOLUME, volume)
        }
        ContextCompat.startForegroundService(this, i)
    }
    private fun stopSound() {
        startService(Intent(this, SoundService::class.java).setAction(SoundService.ACTION_STOP))
    }
}

@Composable
fun PixelSoundsScreen(onPlay: (String, Float) -> Unit, onStop: () -> Unit, onTimer: (Int) -> Unit) {
    var selected by remember { mutableStateOf("rain") }
    var playing by remember { mutableStateOf(false) }
    var volume by remember { mutableFloatStateOf(.65f) }
    var timer by remember { mutableIntStateOf(0) }
    MaterialTheme(colorScheme = darkColorScheme(
        background = bg, surface = panel, primary = mint, onPrimary = Color(0xFF10251B),
        onBackground = Color(0xFFE6ECE8), onSurface = Color(0xFFE6ECE8)
    )) {
        Surface(Modifier.fillMaxSize(), color = bg) {
            Column(Modifier.fillMaxSize().padding(horizontal = 20.dp).padding(top = 28.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).background(mint, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.GraphicEq, null, tint = Color(0xFF10251B))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Pixel Sounds", fontSize = 23.sp, fontWeight = FontWeight.SemiBold)
                        Text("Il tuo spazio di tranquillità", color = Color(0xFF9AA7A0), fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(24.dp))
                Column(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(24.dp)).padding(18.dp)) {
                    Text(if (playing) "IN RIPRODUZIONE" else "PRONTO QUANDO VUOI", color = mint, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(sounds.first { it.id == selected }.emoji, fontSize = 34.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(sounds.first { it.id == selected }.name, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                            Text(sounds.first { it.id == selected }.detail, color = Color(0xFF9AA7A0), fontSize = 12.sp)
                        }
                        IconButton(onClick = {
                            if (playing) { onStop(); playing = false }
                            else { onPlay(selected, volume); playing = true }
                        }, modifier = Modifier.size(54.dp).background(mint, CircleShape)) {
                            Icon(if (playing) Icons.Default.Stop else Icons.Default.PlayArrow, null, tint = Color(0xFF10251B), modifier = Modifier.size(30.dp))
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VolumeDown, null, tint = Color(0xFF9AA7A0))
                        Slider(value = volume, onValueChange = { volume = it; if (playing) onPlay(selected, volume) }, modifier = Modifier.weight(1f))
                        Icon(Icons.Default.VolumeUp, null, tint = Color(0xFF9AA7A0))
                    }
                }
                Spacer(Modifier.height(20.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Suoni", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Text("10 ambienti", color = Color(0xFF9AA7A0), fontSize = 12.sp)
                }
                Spacer(Modifier.height(10.dp))
                LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.weight(1f), contentPadding = PaddingValues(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(sounds) { sound ->
                        val active = selected == sound.id
                        Column(
                            Modifier.fillMaxWidth().background(if (active) Color(0xFF263B32) else panel, RoundedCornerShape(18.dp))
                                .clickable { selected = sound.id; if (playing) onPlay(selected, volume) }
                                .padding(14.dp)
                        ) {
                            Text(sound.emoji, fontSize = 25.sp)
                            Spacer(Modifier.height(8.dp))
                            Text(sound.name, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                            Text(sound.detail, color = Color(0xFF9AA7A0), fontSize = 10.sp, maxLines = 1)
                        }
                    }
                }
                Column(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)).padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Timer, null, tint = mint)
                        Spacer(Modifier.width(8.dp))
                        Text("Spegnimento automatico", fontWeight = FontWeight.Medium)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0,15,30,60,120).forEach { m ->
                            FilterChip(selected = timer == m, onClick = { timer = m; onTimer(m) }, label = { Text(if (m == 0) "Off" else "${m}m") })
                        }
                    }
                    Text("Suggerimento: aggiungi Pixel Sounds alle Impostazioni rapide per controllarlo dalla tendina.", color = Color(0xFF9AA7A0), fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp, bottom = 8.dp))
                }
            }
        }
    }
}
