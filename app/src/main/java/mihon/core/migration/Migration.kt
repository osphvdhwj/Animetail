package mihon.core.migration

interface Migration {
    val version: Float

    /** Returns true when this migration applied a change, false when it was skipped or had no work. */
    suspend operator fun invoke(migrationContext: MigrationContext): Boolean

    val isAlways: Boolean
        get() = version == ALWAYS

    companion object {
        const val ALWAYS = -1f

        fun of(version: Float, action: suspend (MigrationContext) -> Boolean): Migration = object : Migration {
            override val version: Float = version

            override suspend operator fun invoke(migrationContext: MigrationContext): Boolean {
                return action(migrationContext)
            }
        }
    }
}
