package com.justneel.pickleballtally

import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.wear.ongoing.OngoingActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class OngoingNotificationState @Inject constructor(@ApplicationContext context : Context) {
    var notificationBuilder = NotificationCompat.Builder(context, CHANNEL_ID)
//    .setSmallIcon(..)
    .setOngoing(true)
//
//    val ongoingActivityStatus = Status.Builder()
//        // Sets the text used across various surfaces.
//        .addTemplate(mainText)
//        .build()
//
//    val ongoingActivity =
//        OngoingActivity.Builder(
//            context, NOTIFICATION_ID, notificationBuilder
//        )
//            // Sets the icon that will appear on the watch face in ambient mode.
//            // Falls back to Notification's smallIcon if not set.
//            // If neither is set, an Exception is thrown.
//            .setStaticIcon(android.R.drawable.ic_menu_compass)
//            // Sets the tap/touch event so users can re-enter your app from the
//            // other surfaces.
//            // Falls back to Notification's contentIntent if not set.
//            // If neither is set, an Exception is thrown.
//            .setTouchIntent(activityPendingIntent)
//            // Here, sets the text used for the Ongoing Activity (more
//            // options are available for timers and stopwatches).
//            .setStatus(ongoingActivityStatus)
//            .build()
//
//    ongoingActivity.apply(applicationContext)
//
//    notificationManager.notify(NOTIFICATION_ID, notificationBuilder.build())

    companion object {
        val CHANNEL_ID = "channel"
        val NOTIFICATION_ID = 1
    }
}