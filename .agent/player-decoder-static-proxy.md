# Player decoder quick-cycle static proxy

## Inspected source
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerEnums.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerViewModel.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerActivity.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/PlayerControls.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/TopRightPlayerControls.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/player/DecoderCycleTest.kt`
- `CHANGELOG.md`

## Verified assertions
1. Decoder order is Auto Copy, Auto, SW, HW, HW+ with the matching MPV `hwdec` values.
2. Decoder.next advances in declared order and wraps from HW+ to Auto Copy.
3. PlayerControls collects currentDecoder and passes the selected title to TopRightPlayerControls.
4. Tapping the badge calls updateDecoder(decoder.next()); long-press continues to open More.
5. The badge renders only when enabled and its decoder title is nonblank.
6. PlayerViewModel writes the selected value to MPV's `hwdec` property.
7. PlayerActivity observes both `hwdec` and `hwdec-current`, then refreshes the displayed value from `hwdec-current`.
8. DecoderCycleTest source covers declared order and wraparound.
9. CHANGELOG.md records the decoder badge quick-cycle wiring.

Static proxy result: 9/9 assertions passed.

## Finding and correction
TopRightPlayerControls originally defaulted decoderTitle to null and onDecoderClick to an empty lambda, while PlayerControls omitted both arguments. The decoder badge therefore did not render and the advertised quick-cycle tap was inert. PlayerControls now collects currentDecoder, passes its title, and advances through Decoder.entries via Decoder.next(). The MPV hwdec/hwdec-current observer path refreshes the badge from the actual selected mode.

## Limitations
DecoderCycleTest was added but not run; MPV property acceptance, actual hardware-decoder selection, and device playback were not verified. Runtime/device verification is tracked in backlog item 218.


## Current session re-audit (2026-12-27)

14/14 assertions passed for enum order/wrap, badge visibility, tap and long-press actions, PlayerControls collection/wiring, MPV hwdec writes, hwdec-current refresh, preferences, changelog and JUnit Jupiter test imports. DecoderCycleTest has been migrated from JUnit4 to the configured JUnit Jupiter runtime; no org.junit.Test/Assert imports remain.

Gradle/JUnit and actual MPV/device playback were not run. Runtime verification remains backlog item 259.
