package com.example.usingaudioeffects

import android.media.audiofx.*
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay

// BITS Pilani Branding Colors
val BitsBlue = Color(0xFF003366)
val BitsGold = Color(0xFFC5A059)
val DarkBG = Color(0xFF050B18)

// Song Data Model
data class Song(val title: String, val resourceId: Int)

class MainActivity : ComponentActivity() {
    private var player: ExoPlayer? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var virtualizer: Virtualizer? = null

    // Playlist: Updated to use your single file 'mysong' multiple times for demo
    private val playlist = listOf(
        Song("SDPD Main Track", R.raw.mysong),
        Song("Hardware Test Loop", R.raw.mysong),
        Song("Audio Effect Demo", R.raw.mysong)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        initializePlayer()

        setContent {
            PerfectPlayerUI()
        }
    }

    private fun initializePlayer() {
        player = ExoPlayer.Builder(this).build()
    }

    private fun playSong(song: Song) {
        // Step 8: Clean up old hardware resources before starting a new track
        releaseEffectsOnly()

        player?.apply {
            val mediaItem = MediaItem.fromUri("android.resource://$packageName/${song.resourceId}")
            setMediaItem(mediaItem)
            prepare()
            play()

            // Step 2: Get the new Audio Session ID for this track
            val sid = audioSessionId
            if (sid != 0) {
                setupAudioEffects(sid)
            }
        }
    }

    private fun setupAudioEffects(sessionId: Int) {
        // Step 3-6: Attach hardware effects to the active session
        equalizer = Equalizer(0, sessionId)

        // Boost intensity for low sound issues
        bassBoost = BassBoost(0, sessionId).apply { setStrength(1000.toShort()) }
        loudnessEnhancer = LoudnessEnhancer(sessionId).apply { setTargetGain(1000) }
        virtualizer = Virtualizer(0, sessionId).apply { setStrength(1000.toShort()) }
    }

    @Composable
    fun PerfectPlayerUI() {
        var currentSong by remember { mutableStateOf(playlist[0]) }
        var isPlaying by remember { mutableStateOf(false) }
        var progress by remember { mutableFloatStateOf(0f) }
        var duration by remember { mutableLongStateOf(0L) }
        var currentPos by remember { mutableLongStateOf(0L) }

        // Progress bar logic
        LaunchedEffect(isPlaying) {
            while (isPlaying) {
                currentPos = player?.currentPosition ?: 0L
                duration = player?.duration?.coerceAtLeast(1L) ?: 1L
                progress = currentPos.toFloat() / duration.toFloat()
                delay(500)
            }
        }

        Scaffold(
            bottomBar = {
                // Footer
                Box(
                    modifier = Modifier.fillMaxWidth().background(BitsBlue).padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("SDPD FACULTY TEAM | BITS PILANI WILP", color = BitsGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        ) { padding ->
            Column(modifier = Modifier.padding(padding).fillMaxSize().background(DarkBG).padding(horizontal = 24.dp)) {
                Spacer(modifier = Modifier.height(30.dp))
                Text("CS 16 SDPD", color = BitsGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Hardware Media Processing", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Light)

                // Visualizer Display
                Box(modifier = Modifier.fillMaxWidth().height(140.dp).padding(vertical = 16.dp).clip(RoundedCornerShape(20.dp)).background(BitsBlue.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(15) {
                            Box(modifier = Modifier.width(6.dp).height(if (isPlaying) (10..100).random().dp else 6.dp).background(BitsGold, RoundedCornerShape(50)))
                        }
                    }
                }

                // Song Selection List
                Text("SELECT TRACK", color = Color.Gray, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                LazyColumn(modifier = Modifier.height(140.dp).padding(vertical = 8.dp)) {
                    items(playlist) { song ->
                        val isSelected = currentSong == song
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) BitsBlue else Color.Transparent)
                                .clickable {
                                    currentSong = song
                                    isPlaying = true
                                    playSong(song)
                                }
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(song.title, color = if (isSelected) BitsGold else Color.White, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                            if (isSelected) Text("PLAYING", color = BitsGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Seek Bar
                Slider(
                    value = progress,
                    onValueChange = {
                        progress = it
                        player?.seekTo((it * duration).toLong())
                    },
                    colors = SliderDefaults.colors(thumbColor = BitsGold, activeTrackColor = BitsGold, inactiveTrackColor = Color.DarkGray)
                )

                // Hardware Effects Grid
                LazyVerticalGrid(columns = GridCells.Fixed(2), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item { EffectCard("EQ", equalizer) }
                    item { EffectCard("BASS", bassBoost) }
                    item { EffectCard("BOOST", loudnessEnhancer) }
                    item { EffectCard("3D VIRT", virtualizer) }
                }

                // Playback Controller
                Box(modifier = Modifier.fillMaxWidth().padding(top = 20.dp), contentAlignment = Alignment.Center) {
                    Button(
                        onClick = {
                            isPlaying = !isPlaying
                            if (isPlaying) player?.play() else player?.pause()
                        },
                        modifier = Modifier.size(65.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = BitsGold)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = BitsBlue, modifier = Modifier.size(30.dp))
                    }
                }
            }
        }
    }

    @Composable
    fun EffectCard(label: String, effect: AudioEffect?) {
        var active by remember { mutableStateOf(false) }
        Card(
            onClick = {
                active = !active
                effect?.enabled = active
            },
            modifier = Modifier.height(65.dp),
            colors = CardDefaults.cardColors(containerColor = if (active) BitsBlue else Color(0xFF151D2C)),
            border = if (active) BorderStroke(1.dp, BitsGold) else null
        ) {
            Box(Modifier.fillMaxSize(), Alignment.Center) {
                Text(label, color = if (active) BitsGold else Color.Gray, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }

    private fun releaseEffectsOnly() {
        equalizer?.release(); equalizer = null
        bassBoost?.release(); bassBoost = null
        loudnessEnhancer?.release(); loudnessEnhancer = null
        virtualizer?.release(); virtualizer = null
    }

    override fun onDestroy() {
        super.onDestroy()
        releaseEffectsOnly()
        player?.release(); player = null
    }
}