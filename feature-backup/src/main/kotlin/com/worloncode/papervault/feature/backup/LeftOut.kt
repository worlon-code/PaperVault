package com.worloncode.papervault.feature.backup

/** What to say beside a backup that does not hold every saved password. */
internal fun leftOutMessage(count: Int): String? = when (count) {
    0 -> null
    1 -> "1 saved password could not be read on this phone and is not in the backup just made."
    else -> "$count saved passwords could not be read on this phone and are not in the backup just made."
}

/** Why no password backup was made. */
internal fun nothingToBackUpMessage(leftOut: Int): String = when (leftOut) {
    0 -> "No saved passwords to back up"
    1 -> "Your saved password could not be read on this phone, so there is nothing to back up"
    else -> "None of your $leftOut saved passwords could be read on this phone, so there is nothing to back up"
}
