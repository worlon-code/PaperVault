package com.worloncode.papervault.feature.lock

import android.app.Activity
import android.app.Application
import android.os.Bundle

/** Counts the app's activities on screen. A rotation is not a trip away. */
internal class Visibility(private val onHidden: () -> Unit, private val onShown: () -> Unit) {
    private var count = 0

    fun started() {
        if (count++ == 0) onShown()
    }

    fun stopped(changingConfiguration: Boolean) {
        if (--count == 0 && !changingConfiguration) onHidden()
    }

    fun watch(app: Application) = app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
        override fun onActivityStarted(activity: Activity) = started()
        override fun onActivityStopped(activity: Activity) = stopped(activity.isChangingConfigurations)
        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
        override fun onActivityResumed(activity: Activity) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit
    })
}
