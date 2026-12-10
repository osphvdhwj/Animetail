# Animetail UI Architecture

## Single source of truth

The shared UI foundation lives in `:presentation-core`, under
`tachiyomi.presentation.core`. The app module consumes this foundation and must not
create parallel design-token implementations.

### Ownership

| Concern | Canonical owner |
| --- | --- |
| Theme colors and theme selection | `:app` `eu.kanade.presentation.theme.TachiyomiTheme` and color-scheme providers |
| Shapes, spacing, dimensions, opacity, elevation, motion | `:presentation-core` `tachiyomi.presentation.core.design.DS` |
| Shared Compose primitives | `:presentation-core` `tachiyomi.presentation.core.components` |
| Reusable entry widgets | `:presentation-widget` |
| App compatibility facade | `:app` `eu.kanade.presentation.design.DS`, forwarding to CoreDS |
| Screen state and business behavior | The owning feature/screen |

## Rules for every screen

1. Use `MaterialTheme.colorScheme` for semantic colors. Do not hard-code colors for normal app surfaces, text, borders, or selected states.
2. Use `DS.Spacing`, `DS.Size`, `DS.radius*`, `DS.stroke*`, and `DS.elevation*` for geometry. New one-off dp values need a documented reason.
3. Use `DS.Motion` for transitions, springs, and interaction feedback. Avoid page-local timing/easing duplicates unless an interaction genuinely requires it.
4. Reuse or extend a shared component in `:presentation-core` before creating a screen-local copy of a button, chip, row, section, sheet, dialog, or empty/loading state.
5. Keep feature logic, navigation, data loading, and preferences inside their existing owners. The design system owns presentation, not business logic.
6. Keep player HUD controls legible over video; use the dedicated player overlay treatment rather than app-surface treatments.
7. Respect accessibility: minimum 48dp touch targets, meaningful icon descriptions, scalable text, and adequate contrast.
8. Preserve existing behavior and persisted preferences when replacing local styling with shared components.

## How future updates should work

- **New UI style:** update semantic theme colors or shared components once, then adopt them through the shared layer.
- **New animation:** add a named preset to `DS.Motion`; screens reference that preset.
- **New background/surface:** add a semantic surface helper in the shared design layer instead of duplicating modifier chains.
- **Global layout change:** adjust shared tokens or components, not dozens of screen files.
- **Feature-specific exception:** keep it local only when it is genuinely unique and document why.

## Migration checklist

When a screen is touched, migrate duplicated styling to shared tokens/components as part of that change. Do not use blind repository-wide replacements: verify each call site and preserve interaction semantics. Track remaining local styles by feature and retire them progressively.

## Non-goals

- No visual redesign is implied by this architecture change.
- No remote theme downloads or runtime code injection.
- No replacement of feature modules, navigation, data sources, or Rust engine.
- No forced animation or surface effect on screens that do not need it.
