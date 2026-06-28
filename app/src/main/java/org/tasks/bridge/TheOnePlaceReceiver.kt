package org.tasks.bridge

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import androidx.work.workDataOf
import timber.log.Timber

/**
 * Receives place-transition broadcasts from **The One** and turns an arrival at a known place into
 * this fork's existing location-reminder notification.
 *
 * The receiver stays deliberately dumb: it validates the action, pulls the coordinates, and hands
 * off to [TheOnePlaceArrivalWork] (which does the DB-side proximity match off the main thread).
 * This mirrors how the app's own geofencing works — `AndroidGeofenceTransitionIntentService`
 * likewise just enqueues a worker. The payload is treated as untrusted: we only ever resolve it to
 * a local place by coordinates, never by executing or trusting its text.
 */
class TheOnePlaceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TheOneBridge.ACTION_ARRIVAL) {
            // PLACE_VISIT (retrospective) is not actionable yet; ignore anything else.
            return
        }
        val lat = intent.getDoubleExtra(TheOneBridge.EXTRA_LAT, Double.NaN)
        val lng = intent.getDoubleExtra(TheOneBridge.EXTRA_LNG, Double.NaN)
        if (lat.isNaN() || lng.isNaN()) {
            Timber.e("The One arrival missing coordinates")
            return
        }
        val radiusM = intent.getFloatExtra(TheOneBridge.EXTRA_RADIUS_M, 0f)
        Timber.d("The One arrival lat=%f lng=%f radius=%f", lat, lng, radiusM)

        WorkManager.getInstance(context).enqueue(
            OneTimeWorkRequest.Builder(TheOnePlaceArrivalWork::class.java)
                .setInputData(
                    workDataOf(
                        TheOnePlaceArrivalWork.EXTRA_LAT to lat,
                        TheOnePlaceArrivalWork.EXTRA_LNG to lng,
                        TheOnePlaceArrivalWork.EXTRA_RADIUS_M to radiusM,
                    )
                )
                .build()
        )
    }
}
