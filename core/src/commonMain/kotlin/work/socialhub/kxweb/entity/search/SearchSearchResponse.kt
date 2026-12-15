package work.socialhub.kxweb.entity.search

import kotlinx.serialization.Serializable
import work.socialhub.kxweb.model.Tweet
import kotlin.js.JsExport

@Serializable
@JsExport
data class SearchSearchResponse(
    var tweets: List<Tweet> = emptyList(),
    var cursor: String? = null,
)
