# External repository migration static proxy

Audited commit: 8dc67842c547af91a0d36b9c943ce7d218bf5098

## Assertions

1. Migration maps every preference entry through normalizeExternalRepoUrl.
2. Existing HTTPS raw.githubusercontent.com URLs are unchanged.
3. Existing HTTP raw.githubusercontent.com URLs are unchanged.
4. Legacy owner/repo identifiers become https://raw.githubusercontent.com/owner/repo/repo.
5. Already-suffixed owner/repo/repo paths do not receive another suffix.
6. GitHub web URLs are converted to raw GitHub URLs.
7. Blank values remain unchanged.
8. Tests cover raw URL preservation, suffix behavior, and consecutive runs.
9. SourcePreferences stores legacy extensionRepos as a Set<String>.

Static proxy result: 9/9 assertions passed. JUnit tests were added but not executed.

## Limitations

No local shell or Gradle/JUnit runner was available. This is static source verification, not a live preference migration.
