package com.urii.app.core.network

import com.urii.app.BuildConfig

object NetworkConfig {
    val apiBaseUrl: String = BuildConfig.API_BASE_URL
    val envName: String = BuildConfig.ENV_NAME
    val googleWebClientId: String = BuildConfig.GOOGLE_WEB_CLIENT_ID
    val enableFacebookLogin: Boolean = BuildConfig.ENABLE_FACEBOOK_LOGIN
    val enableMomoPayment: Boolean = BuildConfig.ENABLE_MOMO_PAYMENT

    /**
     * Socket.IO server shares the same host/port as the Express API, under `/user` namespace.
     */
    val userSocketUrl: String
        get() = "${apiBaseUrl.trimEnd('/')}/user"
}
