package it.pixelsounds

import android.app.*
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import kotlin.math.*
import kotlin.random.Random

class SoundService : Service() {
    companion object {
        const val ACTION_PLAY = "it.pixelsounds.PLAY"
        const val ACTION_STOP = "it.pixelsounds.STOP"
        const val EXTRA_SOUND = "sound"
        const val EXTRA_VOLUME = "volume"
        const val CHANNEL = "pixel_sounds_playback"
        @Volatile var active = false
        @Volatile var currentSound = "rain"
        private var timerThread: Thread? = null
        fun setTimer(context: Context, minutes: Int) {
            timerThread?.interrupt()
            if (minutes > 0) {
                timerThread = Thread {
                    try { Thread.sleep(minutes * 60_000L); context.startService(Intent(context, SoundService::class.java).setAction(ACTION_STOP)) }
                    catch (_: InterruptedException) {}
                }.also { it.start() }
            }
        }
    }
    private var audioTrack: AudioTrack? = null
    private var audioThread: Thread? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var volume = .65f

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Pixel Sounds", NotificationManager.IMPORTANCE_LOW))
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopAudio()
            ACTION_PLAY -> {
                currentSound = intent.getStringExtra(EXTRA_SOUND) ?: "rain"
                volume = intent.getFloatExtra(EXTRA_VOLUME, .65f).coerceIn(0f,1f)
                startForeground(7, notification(currentSound))
                startAudio()
            }
        }
        return START_STICKY
    }
    private fun notification(id: String): Notification {
        val stop = PendingIntent.getService(this, 2, Intent(this, SoundService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val open = PendingIntent.getActivity(this, 3, Intent(this, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
            .setContentTitle("Pixel Sounds").setContentText("In riproduzione: $id")
            .setContentIntent(open).addAction(android.R.drawable.ic_media_pause, "Ferma", stop)
            .setOngoing(true).setOnlyAlertOnce(true).build()
    }
    private fun startAudio() {
        stopTrackOnly()
        val sampleRate = 44100
        val min = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val bufferSize = max(min, 4096)
        audioTrack = AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(sampleRate).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(bufferSize).setTransferMode(AudioTrack.MODE_STREAM).build()
        audioTrack?.play()
        val track = audioTrack ?: return
        val sound = currentSound
        active = true
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PixelSounds:Audio").apply { acquire() }
        audioThread = Thread {
            val random = Random(System.nanoTime())
            val data = ShortArray(2048)
            var brown = 0.0
            var pink1 = 0.0; var pink2 = 0.0; var pink3 = 0.0
            var phase = 0.0
            var slow = 0.0
            while (active && !Thread.currentThread().isInterrupted) {
                for (i in data.indices) {
                    val white = random.nextDouble(-1.0, 1.0)
                    brown = (brown + 0.02 * white).coerceIn(-1.0,1.0)
                    pink1 = 0.99765*pink1 + white*0.0990460
                    pink2 = 0.96300*pink2 + white*0.2965164
                    pink3 = 0.57000*pink3 + white*1.0526913
                    val pink = (pink1 + pink2 + pink3 + white*0.1848) * 0.12
                    phase += 2.0 * Math.PI * 0.08 / sampleRate
                    slow = 0.9995*slow + 0.0005*white
                    val wave = sin(phase)
                    val value = when(sound) {
                        "white" -> white * .28
                        "pink" -> pink * 2.0
                        "brown" -> brown * 1.8
                        "ocean" -> (white*.12 + pink*.5) * (0.25 + 0.75*(0.5+0.5*sin(phase*0.18)))
                        "fan" -> (sin(phase*180)*.12 + white*.10)
                        "wind" -> (pink*.65 + white*.10) * (0.45 + 0.55*(0.5+0.5*sin(phase*.07)))
                        "fire" -> (white*.10 + if (random.nextDouble() < .008) random.nextDouble(-.8,.8) else 0.0)
                        "thunder" -> (pink*.55 + white*.12 + if (random.nextDouble() < .0008) sin(phase*2)*.7 else 0.0)
                        "forest" -> (pink*.25 + white*.10 + sin(phase*34)*.015)
                        else -> (pink*.55 + white*.14) * (0.65 + 0.35*(0.5+0.5*sin(phase*.11)))
                    }
                    data[i] = (value * volume * 22000).toInt().coerceIn(-32767,32767).toShort()
                }
                try { track.write(data, 0, data.size) } catch (_: Exception) { break }
            }
        }.also { it.start() }
    }
    private fun stopTrackOnly() {
        active = false
        audioThread?.interrupt()
        try { audioTrack?.pause(); audioTrack?.flush(); audioTrack?.stop(); audioTrack?.release() } catch (_: Exception) {}
        audioTrack = null
    }
    private fun stopAudio() {
        stopTrackOnly()
        try { wakeLock?.release() } catch (_: Exception) {}
        wakeLock = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }
    override fun onDestroy() { stopAudio(); super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null
}
