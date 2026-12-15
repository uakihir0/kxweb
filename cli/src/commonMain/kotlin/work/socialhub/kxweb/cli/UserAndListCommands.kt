package work.socialhub.kxweb.cli

import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.choice
import com.github.ajalt.clikt.parameters.types.long
import work.socialhub.kxweb.entity.explore.ExploreTab
import work.socialhub.kxweb.entity.explore.GetNewsRequest
import work.socialhub.kxweb.entity.explore.GetNewsResponse
import work.socialhub.kxweb.entity.list.GetListsRequest
import work.socialhub.kxweb.entity.list.ListTimelineRequest
import work.socialhub.kxweb.entity.list.ListTimelineResponse
import work.socialhub.kxweb.entity.trend.GetTrendLocationsResponse
import work.socialhub.kxweb.entity.trend.GetTrendsRequest
import work.socialhub.kxweb.entity.trend.GetTrendsResponse
import work.socialhub.kxweb.entity.user.AboutAccountResponse
import work.socialhub.kxweb.entity.user.FollowingRequest
import work.socialhub.kxweb.entity.user.FollowingResponse
import work.socialhub.kxweb.entity.user.GetUserAboutAccountRequest
import work.socialhub.kxweb.entity.user.GetUserIdByUsernameRequest
import work.socialhub.kxweb.entity.user.UserByScreenNameRequest
import work.socialhub.kxweb.entity.user.UserTweetsRequest
import work.socialhub.kxweb.entity.user.UserTweetsResponse
import work.socialhub.kxweb.model.User

class UserGroup : BaseCliCommand("user", "Fetch user profiles and social graph") {
    override fun run() = Unit
}

class UserGetCommand : ApiCommand(
    name = "get",
    summary = "Get a user profile by screen name",
) {
    private val screenName by argument("screen-name", help = "X screen name without @")

    override fun run() = runApi { xweb ->
        val request = UserByScreenNameRequest().also {
            it.screenName = screenName.trimStart('@')
        }
        val response = xweb.user().getUserByScreenNameBlocking(request)
        emit(response, User.serializer())
    }
}

class UserIdCommand : ApiCommand(
    name = "id",
    summary = "Get user information (including ID) by username",
) {
    private val username by argument("username", help = "X screen name without @")

    override fun run() = runApi { xweb ->
        val request = GetUserIdByUsernameRequest().also {
            it.username = username.trimStart('@')
        }
        val response = xweb.user().getUserIdByUsernameBlocking(request)
        emit(response, User.serializer())
    }
}

class UserAboutCommand : ApiCommand(
    name = "about",
    summary = "Get account metadata (AboutAccountQuery)",
) {
    private val screenName by argument("screen-name", help = "X screen name without @")

    override fun run() = runApi { xweb ->
        val request = GetUserAboutAccountRequest().also {
            it.screenName = screenName.trimStart('@')
        }
        val response = xweb.user().getUserAboutAccountBlocking(request)
        emit(response, AboutAccountResponse.serializer())
    }
}

class UserTweetsCommand : PagedApiCommand(
    name = "tweets",
    summary = "Get tweets posted by a user",
) {
    private val userId by argument("user-id", help = "User ID")

    override fun run() = runApi { xweb ->
        val request = UserTweetsRequest().also {
            it.userId = userId
            it.count = count
            it.cursor = cursor
        }
        val response = xweb.user().getUserTweetsBlocking(request)
        emit(response, UserTweetsResponse.serializer())
    }
}

class UserFollowingCommand : PagedApiCommand(
    name = "following",
    summary = "Get users followed by a user",
) {
    private val userId by argument("user-id", help = "User ID")

    override fun run() = runApi { xweb ->
        val request = FollowingRequest().also {
            it.userId = userId
            it.count = count
            it.cursor = cursor
        }
        val response = xweb.user().getFollowingBlocking(request)
        emit(response, FollowingResponse.serializer())
    }
}

class UserFollowersCommand : PagedApiCommand(
    name = "followers",
    summary = "Get followers of a user",
) {
    private val userId by argument("user-id", help = "User ID")

    override fun run() = runApi { xweb ->
        val request = FollowingRequest().also {
            it.userId = userId
            it.count = count
            it.cursor = cursor
        }
        val response = xweb.user().getFollowersBlocking(request)
        emit(response, FollowingResponse.serializer())
    }
}

class ListGroup : BaseCliCommand("list", "Fetch lists and list timelines") {
    override fun run() = Unit
}

class ListOwnedCommand : PagedApiCommand(
    name = "owned",
    summary = "Get lists owned by a user (defaults to the current account)",
) {
    private val userId by option(
        "--user-id",
        metavar = "ID",
        help = "User ID (defaults to the current account)",
    )

    override fun run() = runApi { xweb ->
        val request = GetListsRequest().also {
            it.userId = userId ?: xweb.currentUserId()
            it.count = count
            it.cursor = cursor
        }
        val response = xweb.list().getOwnedListsBlocking(request)
        emit(response, ListTimelineResponse.serializer())
    }
}

class ListMembershipsCommand : PagedApiCommand(
    name = "memberships",
    summary = "Get lists a user is a member of (defaults to the current account)",
) {
    private val userId by option(
        "--user-id",
        metavar = "ID",
        help = "User ID (defaults to the current account)",
    )

    override fun run() = runApi { xweb ->
        val request = GetListsRequest().also {
            it.userId = userId ?: xweb.currentUserId()
            it.count = count
            it.cursor = cursor
        }
        val response = xweb.list().getListMembershipsBlocking(request)
        emit(response, ListTimelineResponse.serializer())
    }
}

class ListTimelineCommand : PagedApiCommand(
    name = "timeline",
    summary = "Get the latest tweets from a list",
) {
    private val listId by argument("list-id", help = "List ID")

    override fun run() = runApi { xweb ->
        val request = ListTimelineRequest().also {
            it.listId = listId
            it.count = count
            it.cursor = cursor
        }
        val response = xweb.list().getListTimelineBlocking(request)
        emit(response, ListTimelineResponse.serializer())
    }
}

class ExploreGroup : BaseCliCommand("explore", "Fetch explore timelines") {
    override fun run() = Unit
}

class ExploreNewsCommand : PagedApiCommand(
    name = "news",
    summary = "Get the explore timeline (news, trends, etc.)",
) {
    private val tab by option(
        "--tab",
        metavar = "TAB",
        help = "Explore tab: for-you, trending, news, sports, entertainment",
    ).choice("for-you", "trending", "news", "sports", "entertainment", ignoreCase = true)

    override fun run() = runApi { xweb ->
        val exploreTab = when (tab?.lowercase()) {
            "for-you" -> ExploreTab.FOR_YOU
            "trending" -> ExploreTab.TRENDING
            "news" -> ExploreTab.NEWS
            "sports" -> ExploreTab.SPORTS
            "entertainment" -> ExploreTab.ENTERTAINMENT
            else -> null
        }
        val request = GetNewsRequest().also {
            it.count = count
            it.cursor = cursor
            it.tab = exploreTab
        }
        val response = xweb.explore().getNewsBlocking(request)
        emit(response, GetNewsResponse.serializer())
    }
}

class TrendGroup : BaseCliCommand("trend", "Fetch trending topics") {
    override fun run() = Unit
}

class TrendLocationsCommand : ApiCommand(
    name = "locations",
    summary = "Get locations for which trends are available",
) {
    override fun run() = runApi { xweb ->
        val response = xweb.trend().getTrendLocationsBlocking()
        emit(response, GetTrendLocationsResponse.serializer())
    }
}

class TrendListCommand : ApiCommand(
    name = "list",
    summary = "Get trends for a location (WOEID)",
) {
    private val woeid by option(
        "--woeid",
        metavar = "WOEID",
        help = "Location WOEID (default: 1 = Worldwide)",
    ).long().default(1L)

    override fun run() = runApi { xweb ->
        val request = GetTrendsRequest().also { it.woeid = woeid }
        val response = xweb.trend().getTrendsBlocking(request)
        emit(response, GetTrendsResponse.serializer())
    }
}
