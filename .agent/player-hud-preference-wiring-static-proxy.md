# Player HUD preference wiring static proxy

Inspected:
- PlayerControls.kt
- SeekBar.kt
- ControlsButton.kt
- PlayerPreferences.kt
- PlayerSettingsPlayerScreen.kt

Finding:
- PlayerPreferences exposed `seekbarStyle()` and `hidePlayerButtonsBackground()`, and PlayerSettingsPlayerScreen exposed both settings.
- PlayerControls did not collect either preference. SeekbarWithTimers was called without its `seekbarStyle` argument, so it always used the default Wavy renderer. The LocalHidePlayerButtonsBackground composition local was never provided by the player controls tree, so ControlsSurface kept its default background behavior.

Fix:
- PlayerControls now collects both preferences as state.
- It passes the selected SeekbarStyle into SeekbarWithTimers.
- It provides LocalHidePlayerButtonsBackground around the entire player control tree so all ControlsSurface consumers react to the preference.

Static assertions to run after commit:
1. Both preference flows are collected in PlayerControls.
2. SeekbarWithTimers receives the selected seekbarStyle.
3. The composition local receives the hide-background preference.
4. The preference controls remain exposed in PlayerSettingsPlayerScreen.
5. ControlsSurface defaults to LocalHidePlayerButtonsBackground.
6. Changelog records the behavior fix.
7. The seekbar renderer handles Wavy, Standard, and Thick.

Static proxy result: 7/7 assertions passed. JUnit/Compose UI tests were not run; no local Gradle runner or Android runtime was available.
