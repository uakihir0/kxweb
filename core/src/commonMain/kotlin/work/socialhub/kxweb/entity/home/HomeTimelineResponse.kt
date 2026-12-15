package work.socialhub.kxweb.entity.home

import kotlinx.serialization.Serializable
import work.socialhub.kxweb.model.Tweet
import kotlin.js.JsExport

@Serializable
@JsExport
data class HomeTimelineResponse(
    var tweets: List<Tweet> = emptyList(),
    var cursor: String? = null,
)
