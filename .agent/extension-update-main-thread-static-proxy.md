# First-composition update checks

## Item 301
Inspected MainActivity.CheckForUpdates, AppUpdateChecker, Anime/Manga ExtensionManagers, extension-store repositories and network services.

Findings and repairs:
- AppUpdateChecker already wraps release retrieval in withIOContext; its Compose LaunchedEffect now rethrows CancellationException rather than logging cancellation as an ordinary failure.
- Anime/Manga ExtensionManager.checkForUpdates runs from Compose Main. Its fetchExtensions calls were already dispatched to IO, but updateExtensionStores/refreshAll ran on the caller context. Those refreshes call OkHttp awaitSuccess and decode JSON/Protobuf after suspension, so parsing could resume on Main.
- Anime and Manga extension-store repository refreshAll and fetchExtensions now run their complete database/network/parse work inside withIOContext. Manager state publication and notification prompting still resume on the original caller context.
- Repository refreshAll catches now rethrow CancellationException. Replaced Result.mapCatching around database transactions with Result.fold plus explicit cancellation rethrow; mapCatching would otherwise convert a cancellation thrown during the transaction into a normal failed Result and continue.
- Extension service fetch methods already rethrow cancellation; that contract is now preserved through repositories and managers.

Static source proxy: 12/12:
- App update check uses IO.
- Compose App update catch rethrows cancellation.
- Both extension managers rethrow cancellation.
- Both extension-store refresh and list-fetch paths use IO.
- Both refresh transactions use fold rather than cancellation-swallowing mapCatching.
- Both extension services rethrow cancellation.
- CHANGELOG records off-main update work.

No Gradle/JUnit, network fixture, extension store migration, extension APK installation, notification prompt, first-frame Perfetto or device test was run. Static source verification only.
