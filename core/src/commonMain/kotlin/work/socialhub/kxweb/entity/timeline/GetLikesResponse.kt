package work.socialhub.kxweb.entity.timeline

import kotlinx.serialization.Serializable
import work.socialhub.kxweb.model.Tweet
import kotlin.js.JsExport

@Serializable
@JsExport
data class GetLikesResponse(
    var tweets: List<Tweet> = emptyList(),
    var cursor: String? = null,
)
