# Player decoder runtime request — static proxy

Rewrote the unavailable Gradle/MPV/device runtime request as source-level verification.

Static source proxy: 14/14:
- enum order is AutoCopy, Auto, SW, HW, HW+.
- enum maps each mode to its MPV hwdec value.
- next advances and wraps by enum order.
- tests cover each transition and wraparound.
- test imports JUnit Jupiter.
- ViewModel initializes and exposes current decoder flow.
- ViewModel writes selected mode to MPV hwdec.
- ViewModel reads actual hwdec-current value.
- Activity observes both hwdec properties.
- PlayerControls collects current decoder.
- PlayerControls passes decoder title and cycles on tap.
- badge is shown only with nonblank title.
- long press still routes to More.
- changelog records quick-cycle wiring.

Reviewed Decoder enum and MPV mapping, PlayerViewModel state/property wiring, PlayerActivity observer, PlayerControls state/callback wiring, TopRightPlayerControls badge and long-press behavior, DecoderCycleTest, and CHANGELOG.

No Gradle/JUnit execution, MPV property acceptance, actual hardware-decoder selection, or device playback was executed. This is static source verification only.
