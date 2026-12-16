package work.socialhub.kxweb.model

import kotlinx.serialization.Serializable
import kotlin.js.JsExport

@Serializable
@JsExport
data class Tweet(
    var id: String? = null,
    var text: String? = null,
    /** Full text from note_tweet when this is a long-form post. */
    var noteText: String? = null,
    /** True when the entry was promoted/advertised by X. */
    var isAd: Boolean = false,
    var createdAt: String? = null,
    var user: User? = null,
    var replyCount: Int? = null,
    var retweetCount: Int? = null,
    var favoriteCount: Int? = null,
    var bookmarkCount: Int? = null,
    var quoteCount: Int? = null,
    var media: List<Media> = emptyList(),
    /** URL entities with expanded destination URLs. */
    var urls: List<TweetUrl> = emptyList(),
    var viewCount: Long? = null,
    var inReplyToStatusId: String? = null,
    var conversationId: String? = null,
    var lang: String? = null,
    var article: Article? = null,
    var retweetedTweet: Tweet? = null,
    var quotedTweet: Tweet? = null,
)
