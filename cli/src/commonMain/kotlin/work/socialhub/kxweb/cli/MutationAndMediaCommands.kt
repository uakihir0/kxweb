package work.socialhub.kxweb.cli

import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.options.multiple
import com.github.ajalt.clikt.parameters.options.option
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import work.socialhub.kxweb.entity.bookmark.BookmarkFolderTimelineRequest
import work.socialhub.kxweb.entity.bookmark.BookmarkRequest
import work.socialhub.kxweb.entity.bookmark.GetBookmarksRequest
import work.socialhub.kxweb.entity.bookmark.GetBookmarksResponse
import work.socialhub.kxweb.entity.bookmark.SearchBookmarksRequest
import work.socialhub.kxweb.entity.engagement.LikeRequest
import work.socialhub.kxweb.entity.engagement.RetweetRequest
import work.socialhub.kxweb.entity.follow.FollowRequest
import work.socialhub.kxweb.entity.media.UploadMediaRequest
import work.socialhub.kxweb.entity.post.CreateTweetRequest
import work.socialhub.kxweb.entity.post.DeleteTweetRequest
import work.socialhub.kxweb.entity.search.SearchSearchResponse
import work.socialhub.kxweb.model.MutationResult
import work.socialhub.kxweb.model.Tweet
import work.socialhub.kxweb.model.UploadMediaResult

class PostGroup : BaseCliCommand("post", "Create and delete tweets") {
    override fun run() = Unit
}

class PostCreateCommand : ApiCommand(
    name = "create",
    summary = "Post a new tweet",
) {
    private val text by argument("text", help = "Tweet text")

    private val mediaIds by option(
        "--media-id",
        metavar = "ID",
        help = "Media ID to attach (repeatable)",
    ).multiple()

    private val replyTo by option(
        "--reply-to",
        metavar = "TWEET-ID",
        help = "Tweet ID to reply to",
    )

    override fun run() = runApi { xweb ->
        val request = CreateTweetRequest().also {
            it.text = text
            it.mediaIds = mediaIds
            it.replyToTweetId = replyTo
        }
        val response = xweb.post().createTweetBlocking(request)
        emit(response, Tweet.serializer())
    }
}

class PostDeleteCommand : ApiCommand(
    name = "delete",
    summary = "Delete a tweet",
) {
    private val tweetId by argument("tweet-id", help = "Tweet ID")

    override fun run() = runApi { xweb ->
        val request = DeleteTweetRequest().also { it.tweetId = tweetId }
        val response = xweb.post().deleteTweetBlocking(request)
        emit(response, MutationResult.serializer())
    }
}

class EngagementGroup : BaseCliCommand("engagement", "Like, unlike, retweet, and unretweet") {
    override fun run() = Unit
}

class EngagementLikeCommand : ApiCommand(
    name = "like",
    summary = "Like a tweet",
) {
    private val tweetId by argument("tweet-id", help = "Tweet ID")

    override fun run() = runApi { xweb ->
        val request = LikeRequest().also { it.tweetId = tweetId }
        val response = xweb.engagement().likeBlocking(request)
        emit(response, MutationResult.serializer())
    }
}

class EngagementUnlikeCommand : ApiCommand(
    name = "unlike",
    summary = "Unlike a tweet",
) {
    private val tweetId by argument("tweet-id", help = "Tweet ID")

    override fun run() = runApi { xweb ->
        val request = LikeRequest().also { it.tweetId = tweetId }
        val response = xweb.engagement().unlikeBlocking(request)
        emit(response, MutationResult.serializer())
    }
}

class EngagementRetweetCommand : ApiCommand(
    name = "retweet",
    summary = "Retweet a tweet",
) {
    private val tweetId by argument("tweet-id", help = "Tweet ID")

    override fun run() = runApi { xweb ->
        val request = RetweetRequest().also { it.tweetId = tweetId }
        val response = xweb.engagement().retweetBlocking(request)
        emit(response, MutationResult.serializer())
    }
}

class EngagementUnretweetCommand : ApiCommand(
    name = "unretweet",
    summary = "Undo a retweet",
) {
    private val tweetId by argument("tweet-id", help = "Tweet ID")

    override fun run() = runApi { xweb ->
        val request = RetweetRequest().also { it.tweetId = tweetId }
        val response = xweb.engagement().unretweetBlocking(request)
        emit(response, MutationResult.serializer())
    }
}

class FollowGroup : BaseCliCommand("follow", "Follow and unfollow users") {
    override fun run() = Unit
}

class FollowAddCommand : ApiCommand(
    name = "add",
    summary = "Follow a user",
) {
    private val userId by argument("user-id", help = "User ID")

    override fun run() = runApi { xweb ->
        val request = FollowRequest().also { it.userId = userId }
        val response = xweb.follow().followBlocking(request)
        emit(response, MutationResult.serializer())
    }
}

class FollowRemoveCommand : ApiCommand(
    name = "remove",
    summary = "Unfollow a user",
) {
    private val userId by argument("user-id", help = "User ID")

    override fun run() = runApi { xweb ->
        val request = FollowRequest().also { it.userId = userId }
        val response = xweb.follow().unfollowBlocking(request)
        emit(response, MutationResult.serializer())
    }
}

class BookmarkGroup : BaseCliCommand("bookmark", "Bookmarks and bookmark folders") {
    override fun run() = Unit
}

class BookmarkListCommand : PagedApiCommand(
    name = "list",
    summary = "Get bookmarked tweets",
) {
    override fun run() = runApi { xweb ->
        val request = GetBookmarksRequest().also {
            it.count = count
            it.cursor = cursor
        }
        val response = xweb.bookmark().getBookmarksBlocking(request)
        emit(response, GetBookmarksResponse.serializer())
    }
}

class BookmarkSearchCommand : PagedApiCommand(
    name = "search",
    summary = "Search bookmarked tweets",
) {
    private val query by argument("query", help = "Search query")

    override fun run() = runApi { xweb ->
        val request = SearchBookmarksRequest().also {
            it.query = query
            it.count = count
            it.cursor = cursor
        }
        val response = xweb.bookmark().searchBookmarksBlocking(request)
        emit(response, SearchSearchResponse.serializer())
    }
}

class BookmarkAddCommand : ApiCommand(
    name = "add",
    summary = "Bookmark a tweet",
) {
    private val tweetId by argument("tweet-id", help = "Tweet ID")

    override fun run() = runApi { xweb ->
        val request = BookmarkRequest().also { it.tweetId = tweetId }
        val response = xweb.bookmark().bookmarkBlocking(request)
        emit(response, MutationResult.serializer())
    }
}

class BookmarkRemoveCommand : ApiCommand(
    name = "remove",
    summary = "Remove a tweet from bookmarks",
) {
    private val tweetId by argument("tweet-id", help = "Tweet ID")

    override fun run() = runApi { xweb ->
        val request = BookmarkRequest().also { it.tweetId = tweetId }
        val response = xweb.bookmark().unbookmarkBlocking(request)
        emit(response, MutationResult.serializer())
    }
}

class BookmarkFolderCommand : PagedApiCommand(
    name = "folder",
    summary = "Get bookmarks in a bookmark folder",
) {
    private val folderId by argument("folder-id", help = "Bookmark folder ID")

    override fun run() = runApi { xweb ->
        val request = BookmarkFolderTimelineRequest().also {
            it.folderId = folderId
            it.count = count
            it.cursor = cursor
        }
        val response = xweb.bookmark().getBookmarkFolderTimelineBlocking(request)
        emit(response, GetBookmarksResponse.serializer())
    }
}

class MediaGroup : BaseCliCommand("media", "Upload media") {
    override fun run() = Unit
}

class MediaUploadCommand : ApiCommand(
    name = "upload",
    summary = "Upload a media file",
) {
    private val file by argument("file", help = "Path to the media file")

    private val mimeType by option(
        "--mime-type",
        metavar = "MIME",
        help = "MIME type (inferred from the file extension when omitted)",
    )

    private val altText by option(
        "--alt-text",
        metavar = "TEXT",
        help = "Alternative text for the uploaded media",
    )

    override fun run() = runApi { xweb ->
        val path = Path(file)
        val data = try {
            if (!SystemFileSystem.exists(path)) {
                throw IllegalArgumentException("File not found: $file")
            }
            SystemFileSystem.source(path).buffered().use { it.readByteArray() }
        } catch (e: Exception) {
            fail(e.message ?: "Failed to read file '$file'")
        }

        val request = UploadMediaRequest().also {
            it.data = data
            it.mimeType = mimeType ?: guessMimeType(file)
            it.altText = altText
        }
        val response = xweb.media().uploadMediaBlocking(request)
        emit(response, UploadMediaResult.serializer())
    }

    private fun guessMimeType(fileName: String): String {
        val lower = fileName.lowercase()
        return when {
            lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> "image/jpeg"
            lower.endsWith(".png") -> "image/png"
            lower.endsWith(".gif") -> "image/gif"
            lower.endsWith(".webp") -> "image/webp"
            lower.endsWith(".mp4") -> "video/mp4"
            lower.endsWith(".mov") -> "video/quicktime"
            else -> "application/octet-stream"
        }
    }
}
