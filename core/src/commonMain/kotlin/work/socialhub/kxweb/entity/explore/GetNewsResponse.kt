package work.socialhub.kxweb.entity.explore

import kotlinx.serialization.Serializable
import work.socialhub.kxweb.model.Tweet
import kotlin.js.JsExport

@Serializable
@JsExport
data class GetNewsResponse(
    var tweets: List<Tweet> = emptyList(),
    var cursor: String? = null,
)
