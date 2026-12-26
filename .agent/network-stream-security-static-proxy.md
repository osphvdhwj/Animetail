# Network Stream credential and URI security static proxy

## Inspected
- `app/src/main/java/eu/kanade/tachiyomi/ui/more/NetworkConnections.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/more/NetworkConnectionSecurity.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/network/NetworkStreamRequest.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerObserver.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerActivity.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/NetworkConnectionSecurityTest.kt`
- Okio 3.18.2 dependency declaration in `gradle/libs.versions.toml`

## Findings and corrections
1. Saved connections are stored through AndroidX EncryptedSharedPreferences using AES-256-SIV key encryption and AES-256-GCM value encryption. The fallback JSON blob uses AndroidKeyStore AES/GCM with a 12-byte IV and 128-bit authentication tag. Fallback writes now check the SharedPreferences commit result.
2. Extracted JVM-testable AES-GCM encryption/decryption into NetworkCredentialCipher. Uses Okio ByteString Base64 (not java.util.Base64 in production, avoiding an Android API 26 dependency). Wrong keys, truncated data, and tampered tags fail closed.
3. AndroidKeyStore UnrecoverableKeyException deletes the unusable alias and provisions a fresh key. KeyPermanentlyInvalidatedException during encryption resets and retries with a fresh key; during decryption it resets the alias and rethrows so the UI requires the saved password to be re-entered.
4. Editing a connection now loads the saved password asynchronously. If decryption fails, saving is blocked until the user explicitly re-enters a password or selects anonymous access. A late decrypt completion cannot overwrite a password the user has already re-entered. Crypto/storage errors shown to the user are generic.
5. Connection and stream diagnostic string representations redact username/password URI user-info; all stream header values are redacted. PlayerObserver sanitizes every MPV log line and stored HTTP error text. PlayerActivity sanitizes failed-track URLs, end-file errors, payload parse errors, stack traces, and user-visible error toasts. Network browser errors are sanitized; FTP login failures no longer echo the server reply.
6. Added strict host validation (IDN hostname support, bracketed IPv6 formatting, rejects authority/path/query/user-info injection and invalid ports). SMB/FTP connection calls validate saved host values. WebDAV listing paths and playback URI path segments use percent encoding.
7. URI construction percent-encodes username/password and each path segment independently, preserving slash boundaries while encoding reserved characters. Anonymous connections omit user-info.
8. Added `NetworkConnectionSecurityTest` covering random-IV authenticated encryption, tamper/wrong-key/truncated-ciphertext failures, failed-password-save guard, FTP/SMB/WebDAV reserved URI encoding, IPv6/IDN, anonymous URI, host injection, diagnostic toString redaction, and MPV diagnostic redaction.
9. CHANGELOG.md records the credential and URI hardening.

## Static verification
18/18 source assertions passed:
- Encrypted primary/fallback storage and AndroidKeyStore key invalidation paths.
- Fail-closed credential decrypt and edit/save behavior.
- Credential/header redaction from data representations, MPV logs, player errors, and browser errors.
- Validated SMB/FTP/WebDAV hosts and encoded WebDAV/playback paths.
- Port, IDN, IPv6, anonymous URI, and reserved-component handling.
- Focused security test source and changelog entry.

## Limitations
No Gradle/JUnit/Android instrumentation execution was performed. AndroidKeyStore invalidation handling was statically inspected; wrong-key/tamper JUnit tests are source-added but unexecuted. No live SMB, FTP, or WebDAV server was available, so server interoperability and MPV runtime error paths remain unverified.
