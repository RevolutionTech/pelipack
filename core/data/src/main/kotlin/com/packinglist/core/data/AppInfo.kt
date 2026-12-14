package com.packinglist.core.data

/** Facts about the installed app. Bound in `app`, the only module that sees its BuildConfig. */
interface AppInfo {
    val versionName: String
}
