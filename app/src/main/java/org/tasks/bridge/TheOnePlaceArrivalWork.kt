package org.tasks.bridge

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import org.tasks.analytics.Firebase
import org.tasks.data.dao.LocationDao
import org.tasks.data.entity.Place
import org.tasks.injection.BaseWorker
import org.tasks.location.AndroidGeofenceTransitionWork
import timber.log.Timber

/**
 * Resolves a coordinate from a [TheOnePlaceReceiver] arrival to a local [Place] by **proximity**,
 * then reuses the app's existing geofence-notification path ([AndroidGeofenceTransitionWork]) so a
 * "remind me here" reminder fires exactly as it would for a native geofence.
 *
 * Proximity, not shared ids: the two apps keep independent place tables, so we match the incoming
 * fix to the nearest place that actually has reminders, within The One's reported radius (falling
 * back to the place's own radius). No manual linking, robust to either app re-creating a place.
 */
@HiltWorker
class TheOnePlaceArrivalWork @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    firebase: Firebase,
    private val locationDao: LocationDao,
) : BaseWorker(context, workerParams, firebase) {

    override suspend fun run(): Result {
        val lat = inputData.getDouble(EXTRA_LAT, Double.NaN)
        val lng = inputData.getDouble(EXTRA_LNG, Double.NaN)
        if (lat.isNaN() || lng.isNaN()) {
            return Result.failure()
        }
        val radiusM = inputData.getFloat(EXTRA_RADIUS_M, 0f)

        val match = nearestPlaceWithinRadius(locationDao.getPlacesWithGeofences(), lat, lng, radiusM)
        if (match == null) {
            Timber.d("The One arrival matched no place with reminders")
            return Result.success()
        }
        Timber.d("The One arrival resolved to place %d (%s)", match.id, match.name)

        WorkManager.getInstance(applicationContext).enqueue(
            OneTimeWorkRequest.Builder(AndroidGeofenceTransitionWork::class.java)
                .setInputData(
                    workDataOf(
                        AndroidGeofenceTransitionWork.EXTRA_ARRIVAL to true,
                        AndroidGeofenceTransitionWork.EXTRA_PLACE_ID to match.id,
                    )
                )
                .build()
        )
        return Result.success()
    }

    companion object {
        const val EXTRA_LAT = "lat"
        const val EXTRA_LNG = "lng"
        const val EXTRA_RADIUS_M = "radius_m"

        /**
         * Nearest [place][Place] (from those with reminders) whose distance to the fix is within
         * The One's reported [radiusM] — or the place's own radius when none is reported. Pure so it
         * is unit-testable without a database. Returns null when nothing is close enough.
         */
        fun nearestPlaceWithinRadius(
            places: List<Place>,
            lat: Double,
            lng: Double,
            radiusM: Float,
        ): Place? =
            places
                .map { it to Place.distanceBetween(lat, lng, it.latitude, it.longitude) }
                .filter { (place, distance) ->
                    val threshold = if (radiusM > 0f) radiusM.toDouble() else place.radius.toDouble()
                    distance <= threshold
                }
                .minByOrNull { it.second }
                ?.first
    }
}
