package it.pixelsounds

import android.content.Intent
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.content.ContextCompat

class SoundTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        qsTile?.state = if (SoundService.active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        qsTile?.label = if (SoundService.active) "Suoni attivi" else "Pixel Sounds"
        qsTile?.updateTile()
    }
    override fun onClick() {
        super.onClick()
        if (SoundService.active) {
            startService(Intent(this, SoundService::class.java).setAction(SoundService.ACTION_STOP))
        } else {
            val i = Intent(this, SoundService::class.java).apply {
                action = SoundService.ACTION_PLAY
                putExtra(SoundService.EXTRA_SOUND, SoundService.currentSound)
                putExtra(SoundService.EXTRA_VOLUME, .65f)
            }
            ContextCompat.startForegroundService(this, i)
        }
        qsTile?.state = if (SoundService.active) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
        qsTile?.updateTile()
    }
}
