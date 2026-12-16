package work.socialhub.kxweb.cli

import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.optional
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.choice
import work.socialhub.kxweb.entity.home.HomeTimelineRequest
import work.socialhub.kxweb.entity.home.HomeTimelineResponse
import work.socialhub.kxweb.entity.search.SearchSearchRequest
import work.socialhub.kxweb.entity.search.SearchSearchResponse
import work.socialhub.kxweb.entity.search.SearchType
import work.socialhub.kxweb.entity.search.SearchUsersRequest
import work.socialhub.kxweb.entity.search.SearchUsersResponse
import work.socialhub.kxweb.entity.timeline.GetLikesRequest
import work.socialhub.kxweb.entity.timeline.GetLikesResponse
import work.socialhub.kxweb.entity.tweet.GetRepliesRequest
import work.socialhub.kxweb.entity.tweet.GetRepliesResponse
import work.socialhub.kxweb.entity.tweet.GetThreadRequest
import work.socialhub.kxweb.entity.tweet.GetThreadResponse
import work.socialhub.kxweb.entity.tweet.TweetDetailRequest
import work.socialhub.kxweb.entity.tweet.TweetDetailResponse
import work.socialhub.kxweb.model.Tweet

class SearchGroup : BaseCliCommand("search", "Search tweets, users, and topics") {
    override fun run() = Unit
}

class SearchTweetsCommand : PagedApiCommand(
    name = "tweets",
    summary = "Search tweets (SearchTimeline)",
) {
    private val query by argument("query", help = "Search query")

    private val type by option(
        "--type",
        metavar = "TYPE",
        help = "Search type: latest, top, media, photos, videos (default: latest). Use `search users` for people.",
    ).choice("latest", "top", "media", "photos", "videos", ignoreCase = true)
        .default("latest")

    override fun run() = runApi { xweb ->
        val request = SearchSearchRequest().also {
            it.query = query
            it.count = count
            it.searchType = SearchType.valueOf(type.uppercase())
            it.cursor = cursor
        }
        val response = xweb.search().searchTweetsBlocking(request)
        emit(response, SearchSearchResponse.serializer())
    }
}

class SearchTopicsCommand : PagedApiCommand(
    name = "topics",
    summary = "Search tweets about a topic (Top results by default)",
) {
    private val query by argument("query", help = "Topic or search query")

    private val type by option(
        "--type",
        metavar = "TYPE",
        help = "Search type: top, latest, media, photos, videos (default: top). Use `search users` for people.",
    ).choice("top", "latest", "media", "photos", "videos", ignoreCase = true)
        .default("top")

    override fun run() = runApi { xweb ->
        val request = SearchSearchRequest().also {
            it.query = query
            it.count = count
            it.searchType = SearchType.valueOf(type.uppercase())
            it.cursor = cursor
        }
        val response = xweb.search().searchTopicsBlocking(request)
        emit(response, SearchSearchResponse.serializer())
    }
}

class SearchUsersCommand : PagedApiCommand(
    name = "users",
    summary = "Search users",
) {
    private val query by argument("query", help = "Search query")

    override fun run() = runApi { xweb ->
        val request = SearchUsersRequest().also {
            it.query = query
            it.count = count
            it.cursor = cursor
        }
        val response = xweb.search().searchUsersBlocking(request)
        emit(response, SearchUsersResponse.serializer())
    }
}

class TweetGroup : BaseCliCommand("tweet", "Fetch tweets, details, replies, and threads") {
    override fun run() = Unit
}

class TweetGetCommand : ApiCommand(
    name = "get",
    summary = "Get a single tweet by ID",
) {
    private val tweetId by argument("tweet-id", help = "Tweet ID")

    private val withArticle by option(
        "--with-article",
        help = "Request embedded X Article content",
    ).flag()

    override fun run() = runApi { xweb ->
        val response = xweb.tweet().getTweetBlocking(tweetId, withArticle)
        emit(response, Tweet.serializer())
    }
}

class TweetDetailCommand : ApiCommand(
    name = "detail",
    summary = "Get a tweet conversation detail timeline",
) {
    private val tweetId by argument("tweet-id", help = "Tweet ID")

    private val cursor by option(
        "--cursor",
        metavar = "CURSOR",
        help = "Pagination cursor from a previous response",
    )

    override fun run() = runApi { xweb ->
        val request = TweetDetailRequest().also {
            it.tweetId = tweetId
            it.cursor = cursor
        }
        val response = xweb.tweet().getTweetDetailBlocking(request)
        emit(response, TweetDetailResponse.serializer())
    }
}

class TweetRepliesCommand : ApiCommand(
    name = "replies",
    summary = "Get replies to a tweet",
) {
    private val tweetId by argument("tweet-id", help = "Tweet ID")

    private val cursor by option(
        "--cursor",
        metavar = "CURSOR",
        help = "Pagination cursor from a previous response",
    )

    override fun run() = runApi { xweb ->
        val request = GetRepliesRequest().also {
            it.tweetId = tweetId
            it.cursor = cursor
        }
        val response = xweb.tweet().getRepliesBlocking(request)
        emit(response, GetRepliesResponse.serializer())
    }
}

class TweetThreadCommand : ApiCommand(
    name = "thread",
    summary = "Get a conversation thread",
) {
    private val tweetId by argument("tweet-id", help = "Tweet ID")

    private val cursor by option(
        "--cursor",
        metavar = "CURSOR",
        help = "Pagination cursor from a previous response",
    )

    override fun run() = runApi { xweb ->
        val request = GetThreadRequest().also {
            it.tweetId = tweetId
            it.cursor = cursor
        }
        val response = xweb.tweet().getThreadBlocking(request)
        emit(response, GetThreadResponse.serializer())
    }
}

class HomeGroup : BaseCliCommand("home", "Fetch the home timeline") {
    override fun run() = Unit
}

class HomeTimelineCommand : PagedApiCommand(
    name = "timeline",
    summary = "Get the home timeline",
) {
    override fun run() = runApi { xweb ->
        val request = HomeTimelineRequest().also {
            it.count = count
            it.cursor = cursor
        }
        val response = xweb.home().getHomeTimelineBlocking(request)
        emit(response, HomeTimelineResponse.serializer())
    }
}

class HomeLatestCommand : PagedApiCommand(
    name = "latest",
    summary = "Get the latest home timeline",
) {
    override fun run() = runApi { xweb ->
        val request = HomeTimelineRequest().also {
            it.count = count
            it.cursor = cursor
        }
        val response = xweb.home().getHomeLatestTimelineBlocking(request)
        emit(response, HomeTimelineResponse.serializer())
    }
}

class TimelineGroup : BaseCliCommand("timeline", "Fetch user timelines") {
    override fun run() = Unit
}

class TimelineLikesCommand : PagedApiCommand(
    name = "likes",
    summary = "Get tweets liked by a user (defaults to the current account)",
) {
    private val userId by argument(
        "user-id",
        help = "User ID (defaults to the current account)",
    ).optional()

    override fun run() = runApi { xweb ->
        val request = GetLikesRequest().also {
            it.userId = userId ?: xweb.currentUserId()
            it.count = count
            it.cursor = cursor
        }
        val response = xweb.timeline().getLikesBlocking(request)
        emit(response, GetLikesResponse.serializer())
    }
}
