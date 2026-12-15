package work.socialhub.kxweb.entity.user

import kotlinx.serialization.Serializable
import work.socialhub.kxweb.model.User
import kotlin.js.JsExport

@Serializable
@JsExport
data class FollowingResponse(
    var users: List<User> = emptyList(),
    var cursor: String? = null,
)
