package work.socialhub.kxweb.model

import kotlinx.serialization.Serializable
import kotlin.js.JsExport

/**
 * A URL entity extracted from a tweet or its note_tweet entities.
 */
@Serializable
@JsExport
data class TweetUrl(
    /** Wrapped t.co URL. */
    var url: String? = null,

    /** Destination URL (X GraphQL expanded_url). */
    var expandedUrl: String? = null,

    /** Display URL shown by X. */
    var displayUrl: String? = null,

    /** Character index range in the tweet text. */
    var indices: List<Int> = emptyList(),
)
