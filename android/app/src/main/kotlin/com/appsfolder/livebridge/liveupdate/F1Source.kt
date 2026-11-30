package com.appsfolder.livebridge.liveupdate

import android.service.notification.StatusBarNotification

/**
 * F1 fork: the F1 feed posts an ordinary progress notification on [CHANNEL] from this app's own package.
 * Upstream LiveBridge ignores its own package (to avoid mirroring its mirrors). This marker lets exactly that
 * channel through, so the normal conversion path turns it into the Live Update. Mirror channels stay excluded.
 */
object F1Source {
    const val CHANNEL = "f1_status"

    fun isSource(sbn: StatusBarNotification): Boolean =
        sbn.notification?.channelId == CHANNEL
}
