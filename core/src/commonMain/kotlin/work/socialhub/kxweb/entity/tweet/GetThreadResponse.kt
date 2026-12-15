package work.socialhub.kxweb.entity.tweet

import kotlinx.serialization.Serializable
import work.socialhub.kxweb.model.Tweet
import kotlin.js.JsExport

@Serializable
@JsExport
data class GetThreadResponse(
    var tweets: List<Tweet> = emptyList(),
    var cursor: String? = null,
)
