package work.socialhub.kxweb.entity.bookmark

import kotlinx.serialization.Serializable
import work.socialhub.kxweb.model.Tweet
import kotlin.js.JsExport

@Serializable
@JsExport
data class GetBookmarksResponse(
    var tweets: List<Tweet> = emptyList(),
    var cursor: String? = null,
)
