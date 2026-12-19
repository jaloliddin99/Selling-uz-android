package uz.promo.selling.ui.auth.prompt

import androidx.annotation.StringRes
import uz.promo.selling.R
import uz.promo.selling.ui.NavItems

/** Why the app is asking for an account, and where to take the user once they have one. */
enum class LoginReason(@param:StringRes val title: Int, val destination: NavItems? = null) {
    Account(R.string.login_reason_account),
    MyStuff(R.string.login_reason_my_stuff, NavItems.SavedPosts),
    PostAd(R.string.login_reason_post, NavItems.AddProduct),
    Chats(R.string.login_reason_chats, NavItems.Chat),
    Notifications(R.string.login_reason_notifications, NavItems.Notifications),
    MessageSeller(R.string.login_reason_message),
    SaveListing(R.string.login_reason_save_listing),
    SaveSearch(R.string.login_reason_save_search),
    SessionExpired(R.string.login_reason_expired);

    companion object {
        /** Null when a guest may open the destination. */
        fun forDestination(item: NavItems): LoginReason? = when (item) {
            NavItems.SavedPosts, NavItems.Saved, NavItems.MyPosts -> MyStuff
            NavItems.AddProduct -> PostAd
            NavItems.Chat -> Chats
            NavItems.Notifications -> Notifications
            else -> null
        }
    }
}
