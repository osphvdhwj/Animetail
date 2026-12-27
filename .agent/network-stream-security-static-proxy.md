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
1. Saved connections are stored through AndroidX EncryptedSharedPreferences using AES-256-SIV key encryption and AES-256-GCM value encryption. The fallback JSON blob uses AndroidKeyStore AES/GCM with a 12-byte IV and 128-bit authentication tag. Fallback writes check the SharedPreferences commit result and clear any stale primary value only after the fallback is durably written; add/edit/delete UI state is updated only after persistence succeeds.
2. Extracted JVM-testable AES-GCM encryption/decryption into NetworkCredentialCipher. Uses Okio ByteString Base64 (not java.util.Base64 in production, avoiding an Android API 26 dependency). Wrong keys, truncated data, and tampered tags fail closed.
3. AndroidKeyStore UnrecoverableKeyException deletes the unusable alias and provisions a fresh key. KeyPermanentlyInvalidatedException during encryption resets and retries with a fresh key; during decryption it resets the alias and rethrows so the UI requires the saved password to be re-entered.
4. Editing a connection now loads the saved password asynchronously. If decryption fails, saving is blocked until the user explicitly re-enters a password or selects anonymous access. A late decrypt completion cannot overwrite a password the user has already re-entered. Crypto/storage errors shown to the user are generic.
5. Connection and stream diagnostic string representations redact username/password URI user-info, sensitive query and fragment parameters (including percent-encoded names), and all stream header values. PlayerObserver sanitizes every MPV log line and stored HTTP error text. PlayerActivity sanitizes failed-track URLs, end-file errors, payload parse errors, stack traces, and user-visible error toasts. Network browser errors are sanitized; FTP login failures no longer echo the server reply. FTP credentials and paths reject control characters, and remote filenames containing control characters are excluded before they can become subsequent FTP command paths.
6. Added strict host validation (IDN hostname support, bracketed IPv6 formatting, rejects authority/path/query/user-info injection and invalid ports). SMB/FTP connection calls validate saved host values. WebDAV listing paths and playback URI path segments use percent encoding.
7. URI construction percent-encodes username/password and each path segment independently, preserving slash boundaries while encoding reserved characters. Anonymous connections omit user-info.
8. Added `NetworkConnectionSecurityTest` covering random-IV authenticated encryption, tamper/wrong-key/truncated-ciphertext failures, failed-password-save guard, FTP/SMB/WebDAV reserved URI encoding, IPv6/IDN, anonymous URI, host injection, diagnostic toString redaction, and MPV diagnostic redaction.
9. CHANGELOG.md records the credential and URI hardening.

## Static verification
27/27 source assertions passed:
- Encrypted primary/fallback storage and AndroidKeyStore key invalidation paths.
- Fail-closed credential decrypt and edit/save behavior.
- Credential/header/query/fragment redaction from data representations, MPV logs, player errors, and browser errors.
- Fallback persistence order, stale-primary clearing, and save/delete UI state consistency.
- FTP command argument validation and malicious remote filename filtering.
- Validated SMB/FTP/WebDAV hosts and encoded WebDAV/playback paths.
- Port, IDN, IPv6, anonymous URI, and reserved-component handling.
- Focused security test source and changelog entry.

## Limitations
No Gradle/JUnit/Android instrumentation execution was performed. AndroidKeyStore invalidation handling was statically inspected; wrong-key/tamper JUnit tests are source-added but unexecuted. No live SMB, FTP, or WebDAV server was available, so server interoperability and MPV runtime error paths remain unverified.

## Additional corrections
- A failed primary EncryptedSharedPreferences commit could previously leave an older non-null primary value ahead of the newer fallback blob; fallback loading would then silently return stale connections. The fallback is now durably written first, then any readable stale primary value is removed and checked before success is reported.
- Saved-connection add/edit/delete UI state no longer changes before persistence succeeds. Delete failures close the confirmation and display an error without hiding the still-persisted connection.
- URI user-info-only redaction missed signed query/fragment credentials. Redaction now covers sensitive query keys, including URL-encoded names, AWS-style signatures/credentials, and session tokens.
- FTP command arguments reject control characters, and remote listing names with control characters are filtered before they can be re-used as paths.


## Primary/fallback recovery re-audit (2026-12-27)

Found a recovery gap: successful primary writes did not refresh the fallback snapshot, and fallback cleanup used asynchronous `apply()`. If the primary later became unreadable, a stale fallback could restore an older connection list. Also, a malformed-but-readable primary JSON payload returned an empty list rather than attempting fallback recovery.

Corrected the write protocol: save the encrypted fallback snapshot and an authoritative marker in one checked `commit()` before writing the primary. When the primary write succeeds, remove fallback data and marker together; if cleanup fails, the fallback remains current and authoritative. When the primary write fails, the marker keeps fallback precedence even if stale-primary removal fails. Load parses primary JSON and falls back on parse failure; a valid empty primary array remains authoritative unless the marker is set. Added `decodeNetworkConnections` tests for malformed-primary recovery, marked fallback overriding stale primary, and intentional empty-primary preservation.

Static assertions: 26/26 passed across storage ordering/recovery, cipher behavior, AndroidKeyStore exception paths, UI fail-closed behavior, URI/header redaction, MPV/player error handling, FTP argument filtering, host/path validation, WebDAV XML hardening and header parsing. NetworkConnectionSecurityTest now contains 15 source tests. Gradle/JUnit, AndroidKeyStore/SharedPreferences instrumentation and real SMB/FTP/WebDAV/MPV execution remain unrun; runtime item 272. Evidence: .agent/audit-995dbd29b2631c60e38feaf2ed810abb0a10e006.md.
