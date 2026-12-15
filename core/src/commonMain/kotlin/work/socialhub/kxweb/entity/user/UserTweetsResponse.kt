package work.socialhub.kxweb.entity.user

import kotlinx.serialization.Serializable
import work.socialhub.kxweb.model.Tweet
import kotlin.js.JsExport

@Serializable
@JsExport
data class UserTweetsResponse(
    var tweets: List<Tweet> = emptyList(),
    var cursor: String? = null,
)
