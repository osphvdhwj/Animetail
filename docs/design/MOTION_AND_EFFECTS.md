# Motion, physics, and visual effects

## Existing motion foundation

The shared design system in `presentation-core/.../design/Design.kt` defines motion specifications and reusable interaction modifiers, including spring-based motion and bouncy press/click behavior. The app-level facade in `app/.../presentation/design/Design.kt` forwards selected APIs.

Use and extend these shared definitions rather than adding independent spring constants and gesture animations throughout screens.

## Motion principles

- Motion communicates hierarchy, continuity, state change, and direct manipulation.
- Prefer spring motion for interruptible interactions and gesture-driven movement.
- Use duration-based transitions for predictable, non-interactive state changes where appropriate.
- Keep animations interruptible and avoid competing animations for the same property.
- Respect Android animator duration scale and reduced-motion settings.
- Do not block input or navigation while decorative animations run.

## Physics and gestures

For draggable, swipeable, or physically responsive surfaces:

- Define one shared interaction contract for velocity, bounds, settling, cancellation, and nested scrolling.
- Use established Compose gesture and nested-scroll APIs where possible.
- Ensure gestures remain compatible with accessibility actions and alternative input.
- Avoid custom physics engines unless Compose primitives cannot satisfy a measured requirement.
- Keep state ownership explicit and avoid storing transient gesture state in persistent preferences.

## Frosted-glass effects

The shared design source already contains glass-related APIs such as `appearanceSurface`, `glassSurface`, and `playerFrostedGlass`. Treat these as implementation primitives, not proof that every screen already supports a complete global frosted-glass mode.

When expanding them:

- Centralize blur radius, tint, opacity, border, highlight, and depth roles.
- Use backdrop-aware rendering only where the underlying content and platform implementation support it.
- Avoid stacking multiple expensive blur layers.
- Keep text and icons at accessible contrast.
- Do not apply translucent surfaces to every pixel; use material selectively to preserve content hierarchy.
- Provide static or low-cost fallbacks for low-end devices, battery saver, reduced transparency, and unsupported rendering paths.
- Keep effects deterministic in previews and tests.

The current Blur implementation uses Haze with a 24 dp default radius (0–48 dp slider range) and a lighter tint (76% default). `playerFrostedGlass` applies the same Haze source to player HUD pills, sliders, the autoplay card, and the skip pill, and keeps its dark scrim when blur is off or unavailable. Fallbacks: intensity 0, API < 31, the system "Remove animations" setting, the Android 16 QPR2+/17 "Reduce blur effects" setting (`Settings.Global` key `disable_window_blurs`), or Samsung's reduce-transparency toggle (`accessibility_reduce_transparency`) disable backdrop blur and keep translucent/scrim surfaces; AUTO mode caps radius at 16 dp on low-memory devices and in battery saver. Haze effects cannot sample an ancestor `hazeSource`, so the player places its source on a sibling backdrop layer behind the HUD with `zIndex = -1f` (below the enclosing overlay source). The shared `Scaffold` applies the same pattern to main content: its content wrapper is a `hazeSource` at `zIndex = -1f`, so floating top-bar controls and bottom navigation can sample the screen behind them. Shell scaffolds that already enclose nested bar screens (`MainActivity`, `HomeScreen`) set `provideHazeSource = false` so they do not become an ancestor source that blocks the nested content source.

## Performance checks

For expensive effects, inspect overdraw, offscreen layers, blur cost, frame pacing, and recomposition. Prefer profiling representative screens on real devices before enabling high-cost effects globally. Never assume that a visual effect is free because it is expressed as a Compose modifier.
