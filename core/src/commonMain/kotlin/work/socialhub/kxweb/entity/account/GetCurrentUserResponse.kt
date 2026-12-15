package work.socialhub.kxweb.entity.account

import kotlinx.serialization.Serializable
import work.socialhub.kxweb.model.User
import kotlin.js.JsExport

@Serializable
@JsExport
data class GetCurrentUserResponse(
    var userId: String? = null,
    var screenName: String? = null,
    var name: String? = null,
    var user: User? = null,
)
