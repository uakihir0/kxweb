package work.socialhub.kxweb.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.main
import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.parameters.options.versionOption

class XWebCli : BaseCliCommand(
    name = "xweb",
    summary = "Native CLI for the kxweb X (Twitter) web API client",
) {
    init {
        versionOption(
            version = CLI_VERSION,
            names = setOf("--version", "-V"),
            help = "Show the version and exit",
        ) { version -> "xweb $version" }
    }

    override fun run() = Unit
}

fun buildCli(): CliktCommand {
    val search = SearchGroup().subcommands(
        SearchTweetsCommand(),
        SearchTopicsCommand(),
        SearchUsersCommand(),
    )
    val tweet = TweetGroup().subcommands(
        TweetGetCommand(),
        TweetDetailCommand(),
        TweetRepliesCommand(),
        TweetThreadCommand(),
    )
    val home = HomeGroup().subcommands(
        HomeTimelineCommand(),
        HomeLatestCommand(),
    )
    val user = UserGroup().subcommands(
        UserGetCommand(),
        UserIdCommand(),
        UserAboutCommand(),
        UserTweetsCommand(),
        UserFollowingCommand(),
        UserFollowersCommand(),
    )
    val timeline = TimelineGroup().subcommands(
        TimelineLikesCommand(),
    )
    val post = PostGroup().subcommands(
        PostCreateCommand(),
        PostDeleteCommand(),
    )
    val engagement = EngagementGroup().subcommands(
        EngagementLikeCommand(),
        EngagementUnlikeCommand(),
        EngagementRetweetCommand(),
        EngagementUnretweetCommand(),
    )
    val follow = FollowGroup().subcommands(
        FollowAddCommand(),
        FollowRemoveCommand(),
    )
    val bookmark = BookmarkGroup().subcommands(
        BookmarkListCommand(),
        BookmarkSearchCommand(),
        BookmarkAddCommand(),
        BookmarkRemoveCommand(),
        BookmarkFolderCommand(),
    )
    val list = ListGroup().subcommands(
        ListOwnedCommand(),
        ListMembershipsCommand(),
        ListTimelineCommand(),
    )
    val media = MediaGroup().subcommands(
        MediaUploadCommand(),
    )
    val explore = ExploreGroup().subcommands(
        ExploreNewsCommand(),
    )
    val trend = TrendGroup().subcommands(
        TrendLocationsCommand(),
        TrendListCommand(),
    )

    return XWebCli().subcommands(
        LoginCommand(),
        LogoutCommand(),
        StatusCommand(),
        AccountCommand(),
        search,
        tweet,
        home,
        user,
        timeline,
        post,
        engagement,
        follow,
        bookmark,
        list,
        media,
        explore,
        trend,
    )
}

fun main(args: Array<String>) {
    buildCli().main(args)
}
