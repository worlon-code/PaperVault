package com.worloncode.papervault.core.ui

import androidx.fragment.app.FragmentActivity
import java.lang.ref.WeakReference

/** The activity on screen, for prompts that need one. Null in the background. */
object CurrentActivity {
    private var held = WeakReference<FragmentActivity>(null)
    var activity: FragmentActivity?
        get() = held.get()
        set(value) { held = WeakReference(value) }
}
