package com.justneel.pickleballtally

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.annotation.RequiresPermission
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.wear.ongoing.OngoingActivity
import androidx.wear.ongoing.Status
import com.justneel.pickleballtally.chooseserver.ChooseServerActivity
import com.justneel.pickleballtally.scorekeeper.ScoreKeeperActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OngoingNotificationState @Inject constructor(@ApplicationContext private val context: Context) {
    enum class OngoingNotificationActivity {
        InGame,
        ChooseServer,
    }
    private val notificationManager: NotificationManagerCompat =
        NotificationManagerCompat.from(context)

    private var chooseServerNotificationBuilder = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.sports_tennis_24px)
        .setOngoing(true)
        .setContentIntent(
            PendingIntent.getActivity(
                context, 1, Intent(context, ScoreKeeperActivity.javaClass),
                PendingIntent.FLAG_UPDATE_CURRENT
            )
        )

    private var inGameNotificationBuilder = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.sports_tennis_24px)
        .setOngoing(true)
        .setContentIntent(
            PendingIntent.getActivity(
                context, 1, Intent(context, ScoreKeeperActivity.javaClass),
                PendingIntent.FLAG_UPDATE_CURRENT
            )
        )

    private val ongoingActivityStatus = Status.Builder()
        // Sets the text used across various surfaces.
        .addTemplate("Pickbleball")
        .build()

    //
    private val inGameOngoingActivity =
        OngoingActivity.Builder(
            context, NOTIFICATION_ID, inGameNotificationBuilder
        )
            // Sets the tap/touch event so users can re-enter your app from the
            // other surfaces.
            // Falls back to Notification's contentIntent if not set.
            // If neither is set, an Exception is thrown.
            .setTouchIntent(
                PendingIntent.getActivity(
                    context, 1, Intent(context, ScoreKeeperActivity.javaClass),
                    PendingIntent.FLAG_UPDATE_CURRENT
                )
            )
            .setStatus(ongoingActivityStatus)
            .build()

    private val chooseServerOngoingActivity =
        OngoingActivity.Builder(
            context, NOTIFICATION_ID, chooseServerNotificationBuilder
        )
            // Sets the tap/touch event so users can re-enter your app from the
            // other surfaces.
            // Falls back to Notification's contentIntent if not set.
            // If neither is set, an Exception is thrown.
            .setTouchIntent(
                PendingIntent.getActivity(
                    context, 1, Intent(
                        context,
                        ChooseServerActivity.javaClass
                    ),
                    PendingIntent.FLAG_UPDATE_CURRENT
                )
            )
            .setStatus(ongoingActivityStatus)
            .build()

    init {
        chooseServerOngoingActivity.apply(context)
        inGameOngoingActivity.apply(context)
    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    fun startOngoingActivity(ongoingNotificationActivity: OngoingNotificationActivity) {
        val notification = when (ongoingNotificationActivity) {
            OngoingNotificationActivity.InGame -> inGameNotificationBuilder
            OngoingNotificationActivity.ChooseServer -> chooseServerNotificationBuilder
        }

        notificationManager.notify(NOTIFICATION_ID, notification.build())
    }

    fun endOngoingActivity() {
        notificationManager.cancel(NOTIFICATION_ID)
    }

    companion object {
        val CHANNEL_ID = "channel"
        val NOTIFICATION_ID = 1
    }
}