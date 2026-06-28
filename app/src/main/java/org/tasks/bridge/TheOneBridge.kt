package org.tasks.bridge

/**
 * Constants for the bridge to **The One** (`com.commitment.agent`, a self-hosted commitment
 * device). The One owns dwell/geofence detection and the place registry; this fork only fires
 * the "remind me here" notification. See `docs/the-one-bridge.md` and the sender,
 * `com.commitment.agent.location.PlaceBridge`.
 *
 * The broadcast is package-targeted at us (`org.tasks`), so the receiver below is delivered even
 * though it is implicit. Identity keys are snake_case, matching The One's place schema. We match
 * places by **proximity** (lat/lng within radius), never by trusting arbitrary payload text.
 */
object TheOneBridge {
    const val ACTION_ARRIVAL = "com.commitment.agent.action.PLACE_ARRIVAL"
    const val ACTION_VISIT = "com.commitment.agent.action.PLACE_VISIT"

    const val EXTRA_PLACE_ID = "place_id"
    const val EXTRA_NAME = "name"
    const val EXTRA_TAG = "tag"
    const val EXTRA_LAT = "lat"
    const val EXTRA_LNG = "lng"
    const val EXTRA_RADIUS_M = "radius_m"
    const val EXTRA_TIER = "tier"
    const val EXTRA_DWELL_SECONDS = "dwell_seconds"

    /**
     * When set, this fork stops registering its own OS geofences and relies entirely on The One's
     * arrival broadcasts — the owner's "no second geofence engine" decision. Off by default so a
     * standalone install keeps its native geofencing.
     */
    const val PREF_THE_ONE_MANAGES_GEOFENCES = "the_one_manages_geofences"
}
