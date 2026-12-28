package com.yenaly.han1meviewer.SitesHub.PornHoarder.common

/**
 * Which PornHoarder login page the web login flow should open.
 *
 * The site keeps sign-up and password reset on the same `/login/` endpoint with a query flag,
 * so the flow only has to change [PornHoarderWebLogin.startUrl].
 */
enum class PornHoarderLoginMode {
    LOGIN,
    SIGNUP,
    RESET,
}