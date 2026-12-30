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
