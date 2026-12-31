# Design system and global appearance

## Current foundation

Animetail currently has a shared design system in:

- `presentation-core/src/main/java/tachiyomi/presentation/core/design/Design.kt`
- `app/src/main/java/eu/kanade/presentation/design/Design.kt` (app-facing facade)

The shared design system already defines semantic groups such as spacing, sizes, opacity, typography, motion, surfaces, glass treatments, and shape/elevation tokens. The app facade forwards shared design APIs for app-level use.

Theme composition currently lives in `app/src/main/java/eu/kanade/presentation/theme/TachiyomiTheme.kt`. Theme color selection is represented by `AppTheme` and color-scheme implementations. Global UI preferences are defined in `app/src/main/java/eu/kanade/domain/ui/UiPreferences.kt`.

These files are the current starting points. Inspect their latest contents before extending them.

## Target architecture: appearance configuration

A future app-wide visual mode should resolve into one semantic configuration rather than a collection of unrelated booleans and local modifiers.

The configuration should describe independent but coordinated concerns:

- **Palette:** light/dark/system behavior, dynamic color, custom colors, AMOLED.
- **Surface material:** flat, tonal, or frosted-glass treatment.
- **Shape and depth:** semantic corner roles, borders, elevation, layering.
- **Effects:** blur, tint, translucency, highlights, reflections, refraction-like treatment where supported.
- **Motion:** transition and interaction profiles.
- **Accessibility/performance:** reduced transparency, reduced motion, effect quality, and fallback behavior.

Do not introduce this full model as unused scaffolding. Add it when implementing a real appearance-mode workflow, and connect it to persisted settings, theme resolution, shared components, and previews.

## iOS Mode (fluid motion + liquid glass)

An app-wide iOS Mode is resolved once in `TachiyomiTheme` into `tachiyomi.presentation.core.design.IosModeConfig` and provided through `LocalIosMode`. Every new animation or glass treatment must read that configuration. When iOS Mode is off, all base design-system behavior stays exactly as before.

- **Motion tokens:** all spring parameters, durations, easing, and press scale live in `DS.Motion` in `presentation-core` (tap, standard, shared-element, and thumb springs; tap, standard, large, and stagger durations; `easingIos`; `pressScale`). Do not add screen-local animation constants. Use the speed-aware helpers in `IosMode.kt` (`iosTapSpec`, `iosStandardSpec`, `iosSharedElementSpec`, `iosThumbSpec`, `iosMotionTween`) and the shared modifiers (`iosPressScale`, `iosStaggerEntrance`, `iosBadgeBump`).
- **iOS Mode setting:** Settings > Appearance > "iOS Mode" is backed by `pref_ios_mode_choice` (`AUTO`/`ON`/`OFF`). `AUTO` turns the mode on only on Tier 2 devices. Advanced settings live in `IosModeSettingsScreen` and cover motion, glass and blur, haptics, staggered entrances, parallax, animation speed, and force enable. All changes apply live. Shared-element morphs and header collapse are not implemented in this pass.
- **Capability tiers:** Tier 2 = API 31+ (RenderEffect blur), not low-RAM, battery saver off: full motion plus one-pass glass blur. Tier 1 = motion on, glass blur off. Tier 0 = minimal fades only. System reduced motion (animator duration scale 0), reduced transparency, and battery saver are checked at runtime and disable motion and blur.
- **Glass rules:** only one backdrop blur pass per surface. A header backdrop already blurs, so children skip their own pass. AMOLED keeps a true black glass base and drops the white rim and haze. Dynamic color tint is derived from `MaterialTheme.colorScheme`. Unsupported devices fall back to the existing translucent flat surfaces.
- **Haptics:** use `rememberIosHaptics()` and pair light taps with selection and toggles. The Haptics toggle and the system haptic setting are respected.

## Component contract

Shared components should consume semantic roles rather than deciding their own global styling. Examples include:

- App bars and navigation surfaces
- Cards, list rows, chips, and buttons
- Dialogs, menus, bottom sheets, and popovers
- Search fields and segmented controls
- Reader/player overlays and controls
- Empty, loading, and error surfaces

A component should use the same semantic roles in each appearance mode, while the resolved appearance configuration determines how those roles render.

## Migration rules

- Prefer adding a semantic token or improving an existing shared component over copying a modifier into many screens.
- Keep app-specific facade APIs aligned with core APIs.
- Avoid hardcoding visual-mode checks throughout feature screens.
- Migrate consumers in groups and keep behavior stable.
- Keep preview support for each mode and light/dark variant where practical.
- Do not force glass onto content where it reduces legibility, such as dense text, artwork, or media controls.
- Tab and pager strips below a top bar use the shared `PillTabRow` component (`eu.kanade.presentation.components`) so every screen matches the Telegram-style pill track: one rounded track, an accent pill with white content for the selected tab, and small count badges. Tab pills are wide and thin. Do not add new Material `PrimaryTabRow`, `PrimaryScrollableTabRow`, or `ScrollableTabRow` tab strips.
- Top bars use the shared `AppBar`/`SearchToolbar`/`FloatingTopBarPill` presentation. `AppBar` provides `LocalAppearanceSurfaceCategory = TOP_BAR` so every control in the bar follows the Top bar blur setting. When a top bar carries the Anime/Manga switcher or a tab strip, wrap the bar and the strip in `TopBarBackdrop`: one full-width flat frosted header with straight edges (`DS.radiusHeaderFlat`) that blurs scrolling content once, while child surfaces skip their own blur pass through `LocalAppearanceBackdropBlur`. Use `compact = true` on the bar and put the `PillTabRow` in the backdrop `tabs` slot so the strip no longer overlays content and the rows stay separated by `DS.Spacing.switcherTabsGap`. When adapting a screen so content scrolls behind its top bar, pass the header inset as content padding to the scrolling list instead of outer padding.
- `PillTabRow` draws no full-width capsule track. Tabs are wide, thin pills (`DS.Size.pillTabMinWidth`), count badges use the shared `PillCountBadge`, and the selected tab scrolls to the horizontal center of the row while clamping at the list ends. Shared Anime/Manga switchers use `LibraryMediaSwitcher` from `eu.kanade.presentation.components`.

## Performance and fallback

Blur and layered compositing can increase GPU load, memory bandwidth, battery use, and thermal pressure. A global mode must have quality tiers or reduced-effect fallbacks and must avoid unnecessary recomposition or continuously animated shader work.

The non-glass baseline must remain first-class. Respect system accessibility preferences and provide a clear way to reduce or disable motion and transparency effects.

### iOS Mode visual baseline
- On large surfaces (header backdrop, bottom navigation, switcher tracks, category background), iOS Mode uses neutral charcoal on dark themes and true black on AMOLED. Dynamic color is reserved for small selected pills, badges, active switches, and progress accents.
- Top bar titles use plain text in iOS Mode instead of a floating title capsule. `SegmentedPillSwitcher` uses a transparent track with a hairline border in iOS Mode and keeps the accent on the selected inner pill. Media switcher options are text plus count badge with a `DS.Size.segmentedOptionMinWidth` (84dp) minimum so labels never truncate mid-word on 360dp screens.
- `PillTabRow` applies its horizontal padding as `LazyRow` content padding and centers the selected pill by scrolling with a delta that the lazy list clamps to `0..maxScroll`, so edge pills stay fully visible.
- Search fields use a rounded 12dp neutral filled surface in iOS Mode. History title cards use a flat neutral card surface with no blurred artwork banner. Switches use `iosSwitchColors()` for a consistent neutral off track and white thumb.
- Bottom navigation in iOS Mode is a slimmer neutral floating bar with a clean selected pill; the count badge sits above the selected indicator.

### iOS Mode pass 2 helpers
- `iosPressScale` now uses `IosModeConfig.pressActive` so press feedback works on Tier 1 and Tier 2.
- `iosBadgeBump` bumps on first appearance and on every value change; used by count badges and switches.
- `iosSharedMorphEntrance` gives destination surfaces a shared-element spring scale+fade (lightweight equivalent; Compose shared transitions need an AnimatedVisibilityScope across Voyager screens).
- `iosAnimatedProgress` animates progress fills with the standard iOS spring.
- Switcher drag, search morph, dropdown origin, and player control slide reuse the existing `DS.Motion` tokens; no new tokens were added. Header collapse is not implemented in this pass.
