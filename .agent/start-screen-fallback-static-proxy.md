# StartScreen fallback static proxy

Inspected:
- `app/src/main/java/eu/kanade/domain/ui/model/StartScreen.kt`
- `app/src/main/java/eu/kanade/domain/ui/model/NavStyle.kt`
- `app/src/main/java/eu/kanade/domain/ui/UiPreferences.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/home/HomeScreen.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/home/NavigationTabVisibilityTest.kt`

Static proxy: 10/10 assertions passed.
1. Every StartScreen enum maps to a top-level route.
2. The persisted default is StartScreen.HOME.
3. NavStyle tab lists include More.
4. More has no visibility-preference override and remains the default fallback.
5. resolveStartTab preserves the configured route when visible.
6. resolveStartTab otherwise chooses the first visible route, then More.
7. Added a test iterating every StartScreen value with the fully visible route set.
8. Added a test iterating every StartScreen value with a partial set where its route is hidden.
9. Added a test iterating every StartScreen value with an empty visible set and asserting More.
10. Added direct More-configured tests for More visible, More hidden with another route visible, and an empty set.

Limitations:
- Gradle/JUnit execution was unavailable through the GitHub connector; tests were source-inspected and statically checked, not executed.
- The resolver tests cover pure selection logic; no Compose launch/navigation runtime was executed.
