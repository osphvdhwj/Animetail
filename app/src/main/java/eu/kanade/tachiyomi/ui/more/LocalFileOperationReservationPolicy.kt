package eu.kanade.tachiyomi.ui.more

/** Pure rules for keeping destination filenames unique within one journaled batch. */
internal object LocalFileOperationReservationPolicy {
    fun isAvailable(
        sourceUri: String,
        destinationName: String,
        reservations: Map<String, String>,
    ): Boolean {
        if (sourceUri.isBlank() || destinationName.isBlank()) return false
        return reservations.none { (reservedSource, reservedName) ->
            reservedSource != sourceUri && reservedName.equals(destinationName, ignoreCase = true)
        }
    }

    fun canKeepReservation(existingName: String?, requestedName: String): Boolean =
        existingName.isNullOrBlank() || existingName == requestedName
}
