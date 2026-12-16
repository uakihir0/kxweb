package work.socialhub.kxweb.internal.share

import work.socialhub.kxweb.internal.entity.ListEntry
import work.socialhub.kxweb.internal.entity.TimelineEntry
import work.socialhub.kxweb.internal.entity.TimelineModuleItem
import work.socialhub.kxweb.internal.entity.TweetResult
import work.socialhub.kxweb.internal.entity.TimelineInstruction
import work.socialhub.kxweb.internal.entity.UserResult
import work.socialhub.kxweb.model.Article
import work.socialhub.kxweb.model.Media
import work.socialhub.kxweb.model.Tweet
import work.socialhub.kxweb.model.TweetUrl
import work.socialhub.kxweb.model.TwitterList
import work.socialhub.kxweb.model.User

object TweetParser {

    fun parseTweetResult(tweetResult: TweetResult, isAd: Boolean = false): Tweet {
        val source = unwrapTweetResult(tweetResult)
        val legacy = source.legacy

        val user = source.core?.userResults?.result?.let { parseUserResult(it) }

        val mediaEntities = legacy?.extendedEntities?.media
            ?: legacy?.entities?.media
            ?: emptyList()

        val mediaList = mediaEntities.map { entity ->
            Media(
                type = entity.type,
                url = entity.mediaUrlHttps,
                width = entity.originalInfo?.width,
                height = entity.originalInfo?.height,
            )
        }

        val noteTweetResult = source.noteTweet?.noteTweetResults?.result
        val noteText = noteTweetResult?.text?.takeIf { it.isNotBlank() }
        val urlEntities = noteTweetResult?.entitySet?.urls
            ?.takeIf { it.isNotEmpty() }
            ?: legacy?.entities?.urls
            ?: emptyList()
        val urls = urlEntities.map {
            TweetUrl(
                url = it.url,
                expandedUrl = it.expandedUrl,
                displayUrl = it.displayUrl,
                indices = it.indices,
            )
        }

        val viewCount = source.views?.count?.toLongOrNull()

        val article = source.article?.articleResults?.result?.let {
            Article(
                id = it.restId,
                title = it.title,
                previewText = it.previewText,
                plainText = it.plainText,
                coverImageUrl = it.coverMedia?.mediaInfo?.originalImgUrl,
            )
        }

        val retweetedResult = legacy?.retweetedStatusResult?.result
            ?.let(::unwrapTweetResult)
        val quotedResult = (source.quotedStatusResult ?: legacy?.quotedStatusResult)
            ?.result
            ?.let(::unwrapTweetResult)

        return Tweet(
            id = source.restId,
            text = noteText ?: legacy?.fullText,
            noteText = noteText,
            isAd = isAd,
            createdAt = legacy?.createdAt,
            user = user,
            replyCount = legacy?.replyCount,
            retweetCount = legacy?.retweetCount,
            favoriteCount = legacy?.favoriteCount,
            bookmarkCount = legacy?.bookmarkCount,
            quoteCount = legacy?.quoteCount,
            media = mediaList,
            urls = urls,
            viewCount = viewCount,
            inReplyToStatusId = legacy?.inReplyToStatusIdStr,
            conversationId = legacy?.conversationIdStr,
            lang = legacy?.lang,
            article = article,
            retweetedTweet = retweetedResult
                ?.takeIf { it.restId != null && it.legacy != null }
                ?.let(::parseTweetResult),
            quotedTweet = quotedResult
                ?.takeIf { it.restId != null && it.legacy != null }
                ?.let(::parseTweetResult),
        )
    }

    private fun unwrapTweetResult(tweetResult: TweetResult): TweetResult {
        var current = tweetResult
        while (true) {
            current = current.tweet ?: break
        }
        return current
    }

    fun parseUserResult(userResult: UserResult): User {
        val userLegacy = userResult.legacy
        val userCore = userResult.core
        return User(
            id = userResult.restId,
            screenName = userCore?.screenName ?: userLegacy?.screenName,
            name = userCore?.name ?: userLegacy?.name,
            description = userResult.profileBio?.description ?: userLegacy?.description,
            profileImageUrl = userResult.avatar?.imageUrl ?: userLegacy?.profileImageUrlHttps,
            profileBannerUrl = userLegacy?.profileBannerUrl,
            followersCount = userResult.relationshipCounts?.followers ?: userLegacy?.followersCount,
            followingCount = userResult.relationshipCounts?.following ?: userLegacy?.friendsCount,
            statusesCount = userResult.tweetCounts?.tweets ?: userLegacy?.statusesCount,
            listedCount = userLegacy?.listedCount,
            verified = listOfNotNull(
                userResult.verification?.verified,
                userResult.isBlueVerified,
                userLegacy?.verified,
            ).takeIf { it.isNotEmpty() }?.any { it },
            createdAt = userCore?.createdAt ?: userLegacy?.createdAt,
            location = userResult.location?.location ?: userLegacy?.location,
            url = userLegacy?.url,
        )
    }

    data class TimelineParseResult(
        val tweets: List<Tweet>,
        val cursor: String? = null,
    )

    fun parseTimelineInstructions(instructions: List<TimelineInstruction>): TimelineParseResult {
        val tweets = mutableListOf<Tweet>()
        val seenTweetIds = mutableSetOf<String>()
        var cursor: String? = null

        fun appendTweet(tweetResult: TweetResult?, isAd: Boolean = false) {
            if (tweetResult == null) return
            val tweet = parseTweetResult(tweetResult, isAd)
            val tweetId = tweet.id ?: return
            if (seenTweetIds.add(tweetId)) {
                tweets.add(tweet)
            }
        }

        fun appendModuleItem(moduleItem: TimelineModuleItem) {
            val moduleContent = moduleItem.item?.itemContent
            val modulePromoted = moduleContent?.promotedMetadata != null ||
                moduleItem.entryId?.contains("promoted", ignoreCase = true) == true
            appendTweet(
                moduleContent?.tweetResults?.result,
                isAd = modulePromoted,
            )
        }

        fun appendEntry(entry: TimelineEntry?) {
            val content = entry?.content ?: return

            val cursorType = content.cursorType
            if (cursorType != null) {
                if (
                    cursorType.equals("Bottom", ignoreCase = true) ||
                    cursorType.equals("ShowMoreThreads", ignoreCase = true)
                ) {
                    content.value?.takeIf { it.isNotBlank() }?.let { cursor = it }
                }
                return
            }

            // Single-item entry (TimelineTimelineItem)
            val itemContent = content.itemContent
            val entryPromoted = entry.entryId?.contains("promoted", ignoreCase = true) == true
            appendTweet(
                itemContent?.tweetResults?.result,
                isAd = itemContent?.promotedMetadata != null ||
                    (entryPromoted && itemContent != null),
            )

            // Module entry (TimelineTimelineModule), e.g. conversation
            // replies / related tweets in TweetDetail or grouped results.
            content.items?.forEach(::appendModuleItem)
        }

        for (instruction in instructions) {
            instruction.entry?.let(::appendEntry)
            instruction.entries?.forEach(::appendEntry)
            instruction.moduleItems?.forEach(::appendModuleItem)
        }

        return TimelineParseResult(tweets, cursor)
    }

    /**
     * Sort tweets chronologically using X's created_at format
     * (e.g. "Wed Dec 16 03:15:00 +0000 2026"). Entries without a parseable
     * timestamp keep their original relative order at the end.
     */
    fun sortTweetsChronologically(tweets: List<Tweet>): List<Tweet> {
        return tweets.withIndex()
            .sortedWith(
                compareBy(
                    { parseTwitterTimestamp(it.value.createdAt) ?: Long.MAX_VALUE },
                    { it.index },
                )
            )
            .map { it.value }
    }

    private val twitterDateRegex = Regex(
        """^[A-Za-z]{3} ([A-Za-z]{3}) +(\d{1,2}) (\d{2}):(\d{2}):(\d{2}) ([+-])(\d{2})(\d{2}) (\d{4})$"""
    )

    private val twitterMonths = mapOf(
        "Jan" to 1, "Feb" to 2, "Mar" to 3, "Apr" to 4,
        "May" to 5, "Jun" to 6, "Jul" to 7, "Aug" to 8,
        "Sep" to 9, "Oct" to 10, "Nov" to 11, "Dec" to 12,
    )

    internal fun parseTwitterTimestamp(value: String?): Long? {
        val match = twitterDateRegex.matchEntire(value?.trim() ?: return null) ?: return null
        val month = twitterMonths[match.groupValues[1]] ?: return null
        val day = match.groupValues[2].toIntOrNull() ?: return null
        val hour = match.groupValues[3].toIntOrNull() ?: return null
        val minute = match.groupValues[4].toIntOrNull() ?: return null
        val second = match.groupValues[5].toIntOrNull() ?: return null
        val offsetSign = if (match.groupValues[6] == "-") -1 else 1
        val offsetHour = match.groupValues[7].toIntOrNull() ?: return null
        val offsetMinute = match.groupValues[8].toIntOrNull() ?: return null
        val year = match.groupValues[9].toIntOrNull() ?: return null

        val days = daysFromCivil(year, month, day)
        val offsetSeconds = offsetSign * (offsetHour * 3600 + offsetMinute * 60)
        return days * 86400L + hour * 3600L + minute * 60L + second - offsetSeconds
    }

    private fun daysFromCivil(year: Int, month: Int, day: Int): Long {
        val adjustedYear = if (month <= 2) year - 1 else year
        val era = (if (adjustedYear >= 0) adjustedYear else adjustedYear - 399) / 400
        val yearOfEra = adjustedYear - era * 400
        val dayOfYear = (153 * (month + if (month > 2) -3 else 9) + 2) / 5 + day - 1
        val dayOfEra = yearOfEra * 365 + yearOfEra / 4 - yearOfEra / 100 + dayOfYear
        return era * 146097L + dayOfEra - 719468L
    }

    data class UserTimelineParseResult(
        val users: List<User>,
        val cursor: String? = null,
    )

    fun parseUserTimelineInstructions(instructions: List<TimelineInstruction>): UserTimelineParseResult {
        val users = mutableListOf<User>()
        var cursor: String? = null

        fun appendEntry(entry: TimelineEntry) {
            val content = entry.content ?: return
            if (content.cursorType == "Bottom") {
                cursor = content.value
                return
            }

            // Single-item entry (TimelineItem)
            content.itemContent?.userResults?.result?.let {
                users.add(parseUserResult(it))
            }

            // Module entry (TimelineModule with grouped items), e.g. the
            // "People" tab of search results.
            content.items?.forEach { moduleItem ->
                moduleItem.item?.itemContent?.userResults?.result?.let {
                    users.add(parseUserResult(it))
                }
            }
        }

        for (instruction in instructions) {
            instruction.entry?.let(::appendEntry)
            instruction.entries?.forEach(::appendEntry)
            instruction.moduleItems?.forEach { moduleItem ->
                moduleItem.item?.itemContent?.userResults?.result?.let {
                    users.add(parseUserResult(it))
                }
            }
        }

        return UserTimelineParseResult(users, cursor)
    }

    data class ListTimelineParseResult(
        val lists: List<TwitterList>,
        val cursor: String? = null,
    )

    fun parseListTimelineInstructions(
        instructions: List<TimelineInstruction>
    ): ListTimelineParseResult {
        val lists = mutableListOf<TwitterList>()
        var cursor: String? = null

        fun appendEntry(entry: TimelineEntry) {
            val content = entry.content ?: return
            if (content.cursorType == "Bottom") {
                cursor = content.value
                return
            }

            content.itemContent?.list?.let { lists.add(parseListEntry(it)) }
            content.items?.forEach { moduleItem ->
                moduleItem.item?.itemContent?.list?.let { lists.add(parseListEntry(it)) }
            }
        }

        for (instruction in instructions) {
            instruction.entry?.let(::appendEntry)
            instruction.entries?.forEach(::appendEntry)
            instruction.moduleItems?.forEach { moduleItem ->
                moduleItem.item?.itemContent?.list?.let { lists.add(parseListEntry(it)) }
            }
        }

        return ListTimelineParseResult(lists, cursor)
    }

    private fun parseListEntry(entry: ListEntry): TwitterList {
        return TwitterList(
            id = entry.idStr ?: entry.id,
            name = entry.name,
            description = entry.description,
            memberCount = entry.memberCount,
            subscriberCount = entry.subscriberCount,
            isPrivate = entry.mode?.let { !it.equals("Public", ignoreCase = true) },
            createdAt = entry.createdAt,
        )
    }
}
