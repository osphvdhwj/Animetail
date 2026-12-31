# Animetail UI Architecture

## Single source of truth

The shared UI foundation lives in `:presentation-core`, under
`tachiyomi.presentation.core.design.DS`. The app module consumes this foundation through
`eu.kanade.presentation.design.DS`; that facade forwards to the core and must not grow
independent token values.

### Ownership

| Concern | Canonical owner |
| --- | --- |
| Theme selection and color schemes | `:app` `eu.kanade.presentation.theme.TachiyomiTheme` |
| Semantic surfaces, shapes, spacing, dimensions, opacity, elevation, motion | `:presentation-core` `DS` |
| Shared Compose primitives | `:presentation-core` `tachiyomi.presentation.core.components` |
| Reusable launcher widgets | `:presentation-widget` |
| App compatibility facade | `:app` `eu.kanade.presentation.design.DS` |
| Screen state, navigation, data and business behavior | The owning feature/screen |

## Shared design API

- **Theme colors:** use `MaterialTheme.colorScheme`; theme variants remain selected centrally by `TachiyomiTheme`.
- **Surfaces:** use `DS.Surface.screen()`, `content()`, `container()`, `raised()`, `highest()`, `overlay()`, and the shared outline helpers for semantic Material 3 colors. Shared component surfaces must apply `Modifier.appearanceSurface(...)` so Standard, Frosted Glass, and Liquid Glass treatments remain centrally controlled. The glass-named modifiers are compatibility APIs; new shared components should use the semantic entry point.
- **Geometry:** use `DS.Spacing`, `DS.Size`, `DS.radius*`, `DS.stroke*`, and `DS.elevation*`.
- **Motion:** use `DS.Motion` presets for transitions and interaction feedback. Shared clickable modifiers use the same spring press response. iOS Mode motion uses the `DS.Motion` iOS spring tokens (tap, standard, shared-element, thumb), durations, and `easingIos` through the speed-aware helpers in `tachiyomi.presentation.core.design.IosMode.kt` and the resolved `LocalIosMode` configuration; never add screen-local animation constants. All iOS motion, glass, haptics, stagger, and parallax are gated by `LocalIosMode` so the mode can be turned off without changing the baseline UI. Shared-element morphs and header collapse are not implemented in this pass. Capability tiers (Tier 2 full, Tier 1 motion without blur, Tier 0 minimal fades) and system reduced motion / reduced transparency / battery saver are resolved centrally in `TachiyomiTheme`.
- **Components:** extend or reuse `:presentation-core` components before creating screen-local copies of buttons, chips, rows, section headers, sheets, dialogs, and loading/empty states.
- **Player HUD and settings controls:** player button geometry, HUD spacing, slider dimensions, switch-row spacing, overlay opacity, and speed-indicator timing are owned by shared `DS` tokens; keep player-specific interaction and media behavior in the player feature.

## Rules for every screen

1. Do not hard-code colors for normal app surfaces, text, borders, or selected states.
2. Do not duplicate spacing, sizing, corner radii, stroke widths, or animation timing without a documented reason.
3. Prefer semantic surface names over legacy visual-effect names. Existing `DS.Glass` and glass modifier APIs remain compatibility shims; new code should use `DS.Surface`.
4. Keep feature logic, navigation, data loading, and preferences in their existing owners. The design system owns presentation, not business logic.
5. Keep player HUD controls legible over video; use the dedicated player overlay treatment rather than app-page surfaces.
6. Respect accessibility: minimum 48dp touch targets, meaningful icon descriptions, scalable text, and adequate contrast.
7. Preserve existing behavior and persisted preferences when migrating local styling to shared components.

## Future update workflow

- **New UI style:** change semantic theme colors or shared components once.
- **New animation:** add a named preset to `DS.Motion`, then use it from screens.
- **New background/surface treatment:** add a semantic helper to `DS.Surface`, not duplicated modifier chains.
- **Global layout change:** adjust shared tokens or shared components rather than editing every screen.
- **New reusable component:** implement it in `:presentation-core` and expose it through the existing shared package.
- **Feature-specific exception:** keep it local only when genuinely unique and document why.

## Shared components already connected

- Settings preference rows use the core spacing and press-motion tokens.
- The Anime/Manga segmented pill uses shared spacing, icon sizing, semantic surfaces, and motion.
- App bars use semantic Material 3 surfaces.
- The shared clickable Material `Surface` and custom button wrappers route through `Modifier.appearanceSurface(...)`, so button and interactive-surface treatments inherit the active app-wide appearance style without changing click, long-press, ripple, elevation, or border APIs.
- Floating navigation bars, quick-action tiles, and contextual/Speed Dial FABs use shared dimensions, spacing, elevation, surfaces, and motion.
- Library category tabs, tabbed screens, and tabbed dialogs use shared tab and dialog spacing.
- Badges, labeled checkboxes, link buttons, adaptive sheets, action footers, collapsible headers, two-panel layouts, fast scrollers, and wheel pickers consume shared spacing and sizing tokens. Badge surfaces and wheel-picker selection surfaces also use the canonical appearance treatment; checkbox hit areas use shared shape tokens.
- Player HUD buttons, control groups, brightness/volume sliders, hold-to-speed indicators, player setting sliders, and player switch rows consume shared dimensions, spacing, opacity, typography, and motion tokens.

## Progressive migration

Migrate duplicated styling whenever a screen is already being changed. Avoid blind repository-wide replacements: inspect each call site and preserve its interaction semantics. Track remaining local styles by feature and retire them progressively.

## Non-goals

- No visual redesign is implied by this architecture work.
- No remote theme downloads or runtime code injection.
- No replacement of feature modules, navigation, data sources, or Rust engine.
- No forced animation, blur, or surface effect on screens that do not need it.

## App-wide Animetail language contract

Animetail is the single visual and interaction language for the entire application. This applies to every feature surface, including Tracker, Library, Browse, Anime and Manga details, History, Player, Reader, Settings, dialogs, sheets, menus, and future screens. The app may retain its Aniyomi Plus product identity; that does not create a second UI language.

All new and updated UI must extend the existing foundation rather than introduce a parallel token set or component library:

- Use `:presentation-core` `DS` as the canonical source for semantic spacing, sizing, shape, surface, opacity, elevation, and motion values.
- Use the `:app` `eu.kanade.presentation.design.DS` facade from app features. The facade forwards to core and must not define independent values.
- Use `MaterialTheme.colorScheme` and semantic `DS.Surface` roles for surfaces, text, borders, and selected states. Avoid hardcoded palette values.
- Reuse shared components from `:presentation-core` before creating feature-local controls. A feature-local component is acceptable only when its behavior is genuinely unique; its visual treatment must still use Animetail tokens.
- Keep provider/source colors as restrained identity accents. Do not use them to recolor whole page headers, large cards, or ordinary text.
- Preserve the compact, flat, content-first Animetail character. Do not introduce oversized hero cards, decorative bento layouts, or forced blur/gradients as a feature-specific visual system.
- Route global appearance changes through the shared tokens, components, and appearance configuration so one update can affect the whole app consistently.
- Migrate existing screens progressively when they are touched. Do not perform blind repository-wide replacements that can alter interaction semantics or feature behavior.

This contract is a rule for all future UI work, not a claim that every legacy screen has already completed migration.

iOS Mode layout baseline: `TabbedScreen` uses zero window insets and adds the bottom bar overlay clearance plus a 16dp gap to page content, so nested Library, History, and Browse lists clear the floating navigation bar. `DS.appearanceSurface` neutralizes large glass surfaces to charcoal/black when iOS Mode is enabled, and `iosSwitchColors()` keeps switch styling consistent. `PillTabRow` padding is `LazyRow` content padding and its centering uses a clamped scroll delta; `SegmentedPillSwitcher` has an 84dp option minimum and optional icon.

iOS Mode pass 2: `SegmentedPillSwitcher` handles horizontal drag selection with spring settle, `PillTabRow` keeps its selected-pill animation, `AppBar`/`SearchToolbar` keep the search morph from existing scroll state, `DropdownMenu` scales from the anchor, and `PlayerControls` adds an iOS-gated slide to the fade. All read `LocalIosMode` and fall back to the baseline when iOS Mode is off. Header collapse and shared-element morphs are not implemented in this pass; search morph is the only scroll-driven top-bar effect.
