package work.socialhub.kxweb.entity.list

import kotlinx.serialization.Serializable
import work.socialhub.kxweb.model.Tweet
import kotlin.js.JsExport

@Serializable
@JsExport
data class ListTimelineResponse(
    var tweets: List<Tweet> = emptyList(),
    var cursor: String? = null,
)
