package work.socialhub.kxweb.entity.user

import kotlinx.serialization.Serializable
import work.socialhub.kxweb.model.AboutAccount
import kotlin.js.JsExport

@Serializable
@JsExport
data class AboutAccountResponse(
    var aboutAccount: AboutAccount? = null,
)
