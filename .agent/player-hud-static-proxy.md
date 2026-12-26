# Player HUD component static proxy

## Inspected source
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/PlayerControls.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/TopLeftPlayerControls.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/TopRightPlayerControls.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/MiddlePlayerControls.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/BottomLeftPlayerControls.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/BottomRightPlayerControls.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/components/ControlsButton.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/components/SeekBar.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/components/sheets/MoreSheet.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/settings/PlayerPreferences.kt`

## Verified assertions
1. ControlsSurface supports optional frosted surface; ControlsGroup and FilledControlsButton exist.
2. MpvExSeekbar uses Canvas, Wavy/Standard/Thick styles, A-B markers, and chapter dots.
3. SeekbarWithTimers and monospace VideoTimer are implemented.
4. TopLeft has circular back and marquee/monospace title pill.
5. TopRight decoder badge/quick-cycle callback is wired after item 188.
6. TopRight includes autoplay, Cast, Audio, Subtitle, Quality, and More controls.
7. Middle controls use 56dp previous/next and 64dp play/pause with loading indicator.
8. BottomLeft includes lock, rotation, speed, repeat, A-B, and chapter actions.
9. BottomRight includes frame step, camera, aspect, zoom, and pan controls.
10. PlayerControls shows brightness, volume, and gesture speed overlays.
11. MoreSheet provides time picker/input and timer start/cancel affordances.
12. PlayerPreferences persist Wavy as the seekbar default and hide-button-background false.

Static proxy result: 12/12 assertions passed.

## Limitations
No Compose UI, Gradle, JUnit, or device interaction checks were run. This verifies source wiring and declarations, not visual/runtime behavior.
