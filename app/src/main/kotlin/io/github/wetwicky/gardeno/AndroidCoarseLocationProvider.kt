package io.github.wetwicky.gardeno

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import io.github.wetwicky.gardeno.core.Coordinates
import io.github.wetwicky.gardeno.core.LocationProvider

/**
 * ADR 0003: one coarse fix, 10 s at most, then the last known fix. Called only after the gardener taps
 * « Utiliser ma position » and grants ACCESS_COARSE_LOCATION. The coordinate is handed on once and not kept.
 */
class AndroidCoarseLocationProvider(private val context: Context) : LocationProvider {
    @SuppressLint("MissingPermission") // checked first
    override fun currentCoarse(onResult: (Coordinates?) -> Unit) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val manager = context.getSystemService(LocationManager::class.java)
        val provider = PROVIDERS.firstOrNull { manager?.isProviderEnabled(it) == true }
        if (!granted || manager == null || provider == null) return onResult(null)

        val handler = Handler(Looper.getMainLooper())
        val signal = CancellationSignal()
        var answered = false
        fun answer(location: Location?) {
            if (answered) return
            answered = true
            handler.removeCallbacksAndMessages(null)
            signal.cancel()
            val fix = location ?: PROVIDERS.firstNotNullOfOrNull { manager.getLastKnownLocation(it) }
            onResult(fix?.let { Coordinates(it.latitude, it.longitude) })
        }
        handler.postDelayed({ answer(null) }, TIMEOUT_MS)
        LocationManagerCompat.getCurrentLocation(manager, provider, signal, ContextCompat.getMainExecutor(context)) { answer(it) }
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
        val PROVIDERS = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
    }
}
