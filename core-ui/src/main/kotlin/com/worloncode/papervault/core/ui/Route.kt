package com.worloncode.papervault.core.ui

import android.net.Uri

/**
 * Every top-level destination. A feature adds its own sub-routes inside its graph, as
 * "library/folder/{id}". Arguments go through [Uri.encode].
 */
object Route {
    const val Welcome = "welcome"
    const val Settings = "settings"
    const val Home = "home"
    const val Library = "library"
    const val Passwords = "passwords"
    const val Files = "files"
    const val Reader = "reader"
    const val Tools = "tools"
    const val Scan = "scan"
    const val Office = "office"
    const val Backup = "backup"
    /** Screen A03, "Bring your data" (track 01). */
    const val BackupWelcome = "backup/welcome"
    /** Screen J07, "Lock and privacy" (track 03). */
    const val LockSettings = "lock/settings"
    const val Extras = "extras"
    const val OnPhone = "onphone"

    // Answering screens, see Request.
    const val PickFiles = "pickFiles?ext={ext}&many={many}&action={action}"
    const val PickFolder = "pickFolder"
    const val PickSaveTarget = "pickSaveTarget?name={name}"
    const val Unlock = "unlock?path={path}"

    fun reader(path: String) = "$Reader?path=${Uri.encode(path)}"
    fun office(path: String) = "$Office?path=${Uri.encode(path)}"
    fun tool(name: String, path: String) = "$Tools?tool=${Uri.encode(name)}&path=${Uri.encode(path)}"
}
