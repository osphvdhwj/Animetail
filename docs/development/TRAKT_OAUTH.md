# Trakt OAuth configuration

Animetail reads the Trakt OAuth client secret from build configuration. The secret is no longer stored in Kotlin source.

## Local development

Add the following to your user-level Gradle properties file (`~/.gradle/gradle.properties`):

```properties
TRAKT_CLIENT_SECRET=your-trakt-client-secret
```

Alternatively, set the `TRAKT_CLIENT_SECRET` environment variable before running Gradle. A Gradle project property takes precedence when both are set.

Do not commit the secret to this repository, place it in a tracked properties file, or print it in build logs.

## Distribution security

Build-time configuration only removes the secret from tracked source. Android application packages are inspectable, so a client secret embedded in an APK is not confidential. A production deployment should exchange OAuth authorization codes through a trusted backend and keep the client secret on that backend.

The previously committed credential may remain visible in Git history and existing clones. Revoke or rotate it in the Trakt developer settings; removing it from the current source tree does not invalidate it.
