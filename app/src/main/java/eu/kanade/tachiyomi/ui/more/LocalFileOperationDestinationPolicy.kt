package eu.kanade.tachiyomi.ui.more

/** Destination-specific recovery rules for the durable SAF operation journal. */
internal object LocalFileOperationDestinationPolicy {
    /**
     * Source completion and reserved destination names are only valid for the folder
     * they were produced in. URI strings are compared exactly; distinct document-tree
     * grants must never share progress accidentally.
     */
    fun requiresProgressReset(previousTreeUri: String, newTreeUri: String): Boolean =
        previousTreeUri != newTreeUri
}
