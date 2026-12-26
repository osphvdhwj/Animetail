# Player decoder quick-cycle static proxy

## Inspected source
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerEnums.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerViewModel.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/PlayerControls.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/TopRightPlayerControls.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/player/DecoderCycleTest.kt`

## Verified assertions
1. PlayerControls observes currentDecoder.
2. PlayerControls passes decoder.title to TopRightPlayerControls.
3. Tapping the decoder badge calls updateDecoder(decoder.next()).
4. TopRightPlayerControls displays a non-blank decoderTitle and invokes onDecoderClick.
5. Long-press continues to open More.
6. Declared cycle order is Auto Copy, Auto, SW, HW, HW+.
7. Decoder.next wraps from the final entry to the first.
8. Unit test source covers the declared order and wraparound.

Static proxy result: 8/8 assertions passed.

## Finding and correction
TopRightPlayerControls defaulted decoderTitle to null and onDecoderClick to an empty lambda, while PlayerControls omitted both arguments. The decoder badge therefore did not render and the advertised quick-cycle tap was inert. PlayerControls now collects currentDecoder, passes its title, and advances through Decoder.entries via Decoder.next(). CHANGELOG.md records the correction.

## Limitations
DecoderCycleTest was added but not run; no Gradle/JUnit or device playback verification is claimed.
