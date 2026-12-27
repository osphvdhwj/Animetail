# Hold-for-2× player control static proxy

## Inspected
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/HoldFor2xButton.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/BottomLeftPlayerControls.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/PlayerControls.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/components/SpeedControlSlider.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/components/PlayerUpdates.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/GestureHandler.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerViewModel.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerEnums.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/settings/PlayerPreferences.kt`
- `app/src/main/java/eu/kanade/presentation/more/settings/screen/player/PlayerSettingsPlayerScreen.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/player/controls/HoldFor2xSpeedPolicyTest.kt`
- `CHANGELOG.md`

## Finding
The accessible `HoldFor2xButton`, expanded `SpeedControlSlider`, compact `CompactSpeedIndicator`, `SpeedPlayerUpdate`, and the persisted `holdSpeedSliderExpanded` preference existed without a player-controls callsite. `PlayerUpdates.DoubleSpeed` was only referenced by a commented-out UI branch and the auto-dismiss exception; there was no producer.

## Implementation
1. Added the hold button to the bottom-left player controls. A short tap invokes the existing player-button visibility reset; a long press saves the exact current MPV speed, applies 2×, and restores the captured speed on pointer release/cancel.
2. Added an accessibility custom action to start/release 2×, with haptic feedback. A disposal cleanup restores speed if the composable leaves composition while an accessibility or pointer hold is active.
3. The expanded/compact preference is now collected by PlayerControls. Expanded mode shows the full read-only speed card using the saved speed presets; compact mode shows the compact pill. The preference copy now calls it an expanded HUD, not an interactive slider.
4. Added a generic `PlayerUpdates.Speed` state, emitted during hold and rendered through `SpeedPlayerUpdate`. It stays visible while speed lock is active and clears on unlock.
5. Added transient speed-lock state to PlayerViewModel. Tapping the speed HUD locks/unlocks horizontal speed-swipe changes; the GestureHandler keys and guards its speed pointer input on that state.
6. Added `validHoldRestoreSpeed` to reject zero, negative, NaN, and infinite restore values. Added `holdRestoreSpeed` to refuse a second pointer/accessibility start while a restore speed is already captured, preventing an overlapping input from replacing the original speed. Added unit-test source for 2× target, exact fractional restore values, invalid values, and duplicate-start rejection.
7. Updated CHANGELOG.md.

## Static verification
19/19 assertions passed:
- Pointer release/cancel and composition disposal release the temporary speed.
- A second accessibility/pointer start is rejected while a saved restore speed exists, preserving the original speed for the single release callback.
- Accessibility start/release action exists.
- Short tap invokes the existing control visibility event.
- Restore speed validation accepts only finite positive values.
- Bottom-left row invokes the hold-button slot.
- PlayerControls applies 2× and restores the captured prior speed.
- Expanded/compact preference selects the intended component.
- Speed stops are parsed from saved presets with a safe fallback.
- `PlayerUpdates.Speed` has an actual emission and rendered `SpeedPlayerUpdate` callsite.
- Speed lock toggles, remains visible after release while locked, and clears on unlock.
- Locked state blocks horizontal speed swipe input.
- Settings copy accurately describes the expanded HUD.
- Unit test source covers 2×, exact fractional restoration, invalid speeds, and overlapping-start rejection.
- Changelog records the feature.

## Limitations
Gradle/JUnit/Compose/device playback tests were not run. The test file is source-added but unexecuted. MPV property timing, pointer cancellation under real Android input dispatch, accessibility-service behavior, and visual layout on small screens remain runtime verification targets.

## Additional finding and correction
A pointer long-press and accessibility custom action share the same `speedBeforeHold` state. Without a guard, a second start could capture the temporary 2× speed and overwrite the original restore speed. `holdRestoreSpeed(existingRestoreSpeed, currentSpeed)` now returns null while a prior restore value is active; both activation paths therefore reject duplicate starts. Static assertions after the correction: 19/19.


## Current session re-audit (2026-12-27)

19/19 assertions passed across pointer release/cancel, disposal cleanup, duplicate-start guard, accessibility start/release, short-tap behavior, finite-positive restore validation, bottom-left placement, exact speed restoration, expanded/compact preference, speed preset fallback, Speed HUD emission/rendering, speed lock behavior, settings copy, Jupiter tests and changelog. No source change was required.

Gradle/JUnit/Compose/device playback remains unverified; runtime item 267.
