# Beta testing and manual release checklist

## Automation policy

This repository intentionally has **no GitHub Actions workflows or CI jobs**. Pushing a commit or tag does not run checks, build APKs, sign packages, calculate checksums, upload artifacts, or publish releases.

Do not add an automated workflow or trigger an APK build on every push. APK creation is a separate, explicit maintainer request.

## Source-level verification

When code verification is requested, prefer the narrowest relevant checks. Examples for the standard flavor include:

```bash
./gradlew :app:testStandardDebugUnitTest
./gradlew :app:compileStandardDebugKotlin
```

These commands run unit tests or compile Kotlin sources; they are not APK assembly tasks. Confirm the exact task names with `./gradlew :app:tasks` if the Android Gradle Plugin or flavor configuration changes.

Do not claim a test, compile, device check, or release validation passed unless it was actually run and observed.

## Before a manual beta test

Only after a maintainer explicitly requests a test APK:

1. Confirm the exact `master` commit to test.
2. Back up app data before installing or changing builds.
3. Review the changelog and known issues.
4. Configure any required local-only credentials. For Trakt, see [TRAKT_OAUTH.md](docs/development/TRAKT_OAUTH.md). Never commit secrets or share them in logs.
5. Build only the requested variant and ABI.
6. Install on a test device and check first launch, upgrade behavior, library management, backup/restore, source browsing, reader, player, and the tracking providers being tested.
7. Record reproducible issues with app version, Android version, device/ABI, steps, expected behavior, and actual behavior. Redact access tokens, cookies, personal information, and private URLs.

## Manual release

APK signing and publication are manual maintainer actions. Do not create release tags expecting automation, and do not publish an APK or checksum unless explicitly requested. If a release is requested, agree on the variant, ABI, signing configuration, version, and distribution destination before producing it.

## Tester feedback template

- Animetail version/commit:
- Device model and Android version:
- ABI:
- What they were doing:
- Steps to reproduce:
- Expected result:
- Actual result:
- Does it happen every time?
- Relevant logs/screenshots (redacted):

Never ask testers to share passwords, OAuth tokens, cookies, private stream URLs, or personal account data.
