# The One ↔ Tasks bridge (this fork)

This fork is integrated with **The One** (`com.commitment.agent`), a self-hosted personal
commitment device. The One owns dwell/geofence detection and the place registry; **this app only
fires the "remind me here" notification.** No second geofence engine.

## How an arrival becomes a reminder

1. The One detects an arrival at a known place and sends a **package-targeted** broadcast to
   `org.tasks`: `com.commitment.agent.action.PLACE_ARRIVAL`, with snake_case extras
   (`place_id`, `name`, `tag`, `lat`, `lng`, `radius_m`).
2. `org.tasks.bridge.TheOnePlaceReceiver` (manifest-declared, exported) receives it and enqueues
   `TheOnePlaceArrivalWork`.
3. `TheOnePlaceArrivalWork` resolves the coordinate to a local `Place` by **proximity**
   (`nearestPlaceWithinRadius`: nearest place-with-reminders within `radius_m`, falling back to the
   place's own radius), then enqueues the app's existing `AndroidGeofenceTransitionWork` with
   `arrival=true`. From there the normal notification path runs unchanged.

`PLACE_VISIT` (a retrospective "you were at X for 34m") is received but not yet actionable.

## Why proximity, not shared ids

The two apps keep independent place tables, so a stable shared id would need a provisioning step.
Proximity matching needs no manual linking and survives either app re-creating a place. The payload
is treated as untrusted: it is only ever resolved to a local place by coordinates.

## Turning off this app's own geofencing

Set the `the_one_manages_geofences` preference to `true` to make `RegisterGeofencesWork` a no-op, so
only The One's arrival broadcasts drive reminders (the owner's "no second geofence engine"
decision). Default is `false`, so a standalone install keeps native geofencing.

## If the applicationId changes

The sender targets `org.tasks` (see The One's `PlaceBridge.TASKS_PACKAGE`). This fork's
`applicationId` is `org.tasks`, so no change is needed. If you rebrand, update both sides.
