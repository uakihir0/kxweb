package work.socialhub.kxweb.internal.entity

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

@Serializable
data class GraphQLUserTweetsRoot(
    val data: GraphQLUserTweetsData? = null,
)

@Serializable
data class GraphQLUserTweetsData(
    val user: GraphQLUserTweetsUser? = null,
)

@Serializable
data class GraphQLUserTweetsUser(
    val result: GraphQLUserTweetsResult? = null,
)

@Serializable
data class GraphQLUserTweetsResult(
    @SerialName("timeline_v2")
    val timelineV2: GraphQLUserTimeline? = null,
    val timeline: GraphQLUserTimeline? = null,
)

@Serializable
data class GraphQLUserTimeline(
    val timeline: Timeline? = null,
)
