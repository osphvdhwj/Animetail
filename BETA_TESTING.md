# First beta release checklist

This document describes the first Animetail beta release process. The workflow intentionally creates a **draft pre-release** so the maintainer can review the build before making it available to testers.

## 1. One-time signing setup

A stable signing key is required so later beta APKs can be installed as updates over earlier beta builds. Do not generate a new key for each release and do not commit the keystore or passwords to Git.

Create a dedicated beta keystore locally (keep a secure offline backup):

```bash
keytool -genkeypair -v \
  -keystore animetail-beta-upload.jks \
  -alias animetail-beta \
  -keyalg RSA -keysize 4096 -validity 10000
```

Encode the keystore as a single-line Base64 value:

- Linux: `base64 -w 0 animetail-beta-upload.jks`
- macOS: `base64 < animetail-beta-upload.jks | tr -d '\n'`
- PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("animetail-beta-upload.jks"))`

In the GitHub repository, open **Settings → Secrets and variables → Actions → New repository secret** and add:

| Secret | Value |
| --- | --- |
| `BETA_KEYSTORE_BASE64` | Base64 output of the keystore file |
| `BETA_KEYSTORE_PASSWORD` | Keystore password |
| `BETA_KEY_ALIAS` | `animetail-beta` (or the alias you chose) |
| `BETA_KEY_PASSWORD` | Key password |

Keep the keystore and passwords private. If the signing key is lost, future APKs signed with a replacement key will not update-install over APKs signed with the original key.

## 2. Prepare a beta candidate

Before tagging:

1. Review the changes intended for beta and confirm the working tree/branch is the exact source you want to release.
2. Run the project's CI checks and resolve release-blocking failures.
3. Build and install the release variant on a test device.
4. Check first launch, existing-data upgrade behavior, library and backup/restore, source browsing, reader, player, and each tracking provider you intend to advertise.
5. Record known issues and remove secrets, cookies, account details, and private URLs from all release notes and logs.
6. Confirm the app version in `app/build.gradle.kts`. The current repository value at the time this setup was added is `0.20.4.0` (version code `143`); update it before a later beta if appropriate.

Do not claim a feature or provider is supported in the release notes unless it has been tested in the candidate build.

## 3. Create the beta build

The workflow listens for tags matching `beta-v*`. Create the tag on the commit you intend to test and push it:

```bash
git tag beta-v0.20.4.0-beta.1
git push origin beta-v0.20.4.0-beta.1
```

GitHub Actions then:

- installs the Rust stable toolchain with the `aarch64-linux-android` target required by the native Rust engine;
- checks Kotlin/Rust JNI declaration parity;
- runs unit tests and SQLDelight migration verification;
- builds the release APK with the Rust arm64 Android target;
- signs the APK using the stable beta keystore;
- verifies the APK signature and creates a SHA-256 checksum;
- uploads the APK as a workflow artifact; and
- creates a **draft GitHub pre-release** with the APK and checksum attached.

If the build fails, fix the cause and use a new tag (for example, `beta-v0.20.4.0-beta.2`). Do not move or force-update a tag that has already been distributed.

## 4. Review and publish

Open **GitHub → Actions** and inspect the run for the tag. Confirm all steps passed and download/install the generated APK on a clean test device.

Then open **GitHub → Releases → Draft**:

- check the release title and generated notes;
- add a concise list of tested changes and known issues;
- verify the APK and `SHA256SUMS.txt` are attached;
- confirm the tag and target commit;
- publish the release as a pre-release when ready for testers.

The workflow does not publish the draft automatically.

## 5. Tester feedback template

Ask testers to include:

- Animetail version/tag:
- Device model and Android version:
- ABI (the current beta APK is arm64-v8a):
- What they were doing:
- Steps to reproduce:
- Expected result:
- Actual result:
- Does it happen every time?
- Relevant logs/screenshots (redacted):

Never ask testers to share passwords, OAuth tokens, cookies, private stream URLs, or personal account data.

## Beta release policy

- Beta builds are for testing and may be unstable.
- Back up app data before installing or updating.
- Distribute only APKs from the official Animetail GitHub repository.
- The current build configuration targets arm64-v8a only; other ABIs are not produced by this workflow.
- A GitHub draft pre-release is private to repository collaborators until published. Publishing is a deliberate maintainer action.
