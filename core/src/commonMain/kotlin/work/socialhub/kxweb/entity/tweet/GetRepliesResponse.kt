package work.socialhub.kxweb.entity.tweet

import kotlinx.serialization.Serializable
import work.socialhub.kxweb.model.Tweet
import kotlin.js.JsExport

@Serializable
@JsExport
data class GetRepliesResponse(
    var replies: List<Tweet> = emptyList(),
    var cursor: String? = null,
)
