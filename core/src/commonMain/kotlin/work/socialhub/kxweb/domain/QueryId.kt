package work.socialhub.kxweb.domain

/**
 * GraphQL Query IDs for X (Twitter) web API.
 *
 * These query IDs are extracted from X's frontend bundles and may change
 * without notice. When the API breaks, these IDs may need to be updated.
 *
 * Reference: https://github.com/steipete/bird (query-ids.json)
 * Reference: https://github.com/taelin-app/twitter-cli (client.py)
 */
object QueryId {
    // Search
    const val SEARCH_TIMELINE = "WcMk5GS1l9BTv_pVWxqS8A"

    // Tweet
    const val TWEET_DETAIL = "JSFuBgYJEe9FMyB4P9XwwA"
    const val TWEET_RESULT_BY_REST_ID = "U8lc5aomF5krJzZ9vJ9wxg"

    // Home Timeline
    const val HOME_TIMELINE = "x_pyAlrvLS_gpSMHQGEoLQ"
    const val HOME_LATEST_TIMELINE = "OU8f68yfaJlbpTNIeZc33Q"

    // User
    const val VIEWER = "TpQxQtWMTMnIAMPlMGMqNw"
    const val USER_BY_SCREEN_NAME = "AMIBMjtxEEATh4z8V9GtRg"
    const val ABOUT_ACCOUNT_QUERY = "zs_jFPFT78rBpXv9Z3U2YQ"
    const val USER_TWEETS = "E7eWBVGTMe_rk9nrEymkCQ"

    // Social Graph
    const val FOLLOWING = "To8B9SokqBxBqbWbu-57wA"
    const val FOLLOWERS = "gBGQix4qa0rHBnd_q-XP_g"

    // Engagement (Mutations)
    const val FAVORITE_TWEET = "lI07N6Otwv1PhnEgXILM7A"
    const val UNFAVORITE_TWEET = "ZYKSe-w7KEslx3JhSIk5LA"
    const val CREATE_RETWEET = "mbRO74GrOvSfRcJnlMapnQ"
    const val DELETE_RETWEET = "ZyZigVsNiFO6v1dEks1eWg"

    // Post (Mutations)
    const val CREATE_TWEET = "l4hk8uVGvR-a8kzQ4nOhPA"
    const val DELETE_TWEET = "nxpZCY2K-I6QoFHAHeojFQ"

    // Follow (Mutations)
    const val CREATE_FRIENDSHIP = "OPwKc1HXnBT_bWXfAlo-9g"
    const val DESTROY_FRIENDSHIP = "ppXWuagMNXgvzx6WoXBW0Q"

    // Bookmarks
    const val BOOKMARKS = "lOC7IY-FjEHCVWOFbsvcUg"
    const val CREATE_BOOKMARK = "aoDbu3RHznuiSkQ9aNM67Q"
    const val DELETE_BOOKMARK = "Wlmlj2-xzyS1GN3a6cj-mQ"
    const val BOOKMARK_FOLDER_TIMELINE = "bzYbbelCVfNfg373ps5Zpw"

    // Likes
    const val LIKES = "WIrAdWTIpcDHsB3xuQbHCQ"

    // Lists
    const val LIST_OWNERSHIPS = "8D-dnHD-K-cvlTwACRgdGw"
    const val LIST_MEMBERSHIPS = "vhwjJJtn6z2L039o-JByWQ"
    const val LIST_LATEST_TWEETS_TIMELINE = "nw_39EewhGYUhqzNkxURYw"

    // Explore
    const val GENERIC_TIMELINE_BY_ID = "024KOjUWTgmG_4ryu-UrAQ"
}
