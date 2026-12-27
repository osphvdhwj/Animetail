// Provide a checked-in fallback for the retired JitPack FlexibleAdapter artifact.
settingsEvaluated { settings ->
    settings.dependencyResolutionManagement.repositories.maven {
        url = settings.settingsDir.resolve("ci/maven").toURI()
    }
}
