// SPDX-FileCopyrightText: 2025 Neel B Parekh
// SPDX-License-Identifier: GPL-3.0-or-later

package com.justneel.pickleballtally

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresPermission
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationChannelCompat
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
class OngoingNotificationManager @Inject constructor(@ApplicationContext private val context: Context) {
    enum class OngoingNotificationActivity {
        None,
        InGame,
        ChooseServer,
    }
    private var currentOngoingActivity = OngoingNotificationActivity.None

    private val notificationManager: NotificationManagerCompat =
        NotificationManagerCompat.from(context)

    private val chooseServerPendingIntent = PendingIntent.getActivity(
        context, 2, returnToActivityIntent(ChooseServerActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE
    )
    private val chooseServerNotificationBuilder = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.sports_tennis_24px)
        .setOngoing(true)
        .setCategory(NotificationCompat.CATEGORY_WORKOUT)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setContentIntent(
            chooseServerPendingIntent
        )

    private val inGamePendingIntent = PendingIntent.getActivity(
        context, 1, returnToActivityIntent(ScoreKeeperActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE
    )
    private val inGameNotificationBuilder = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.sports_tennis_24px)
        .setOngoing(true)
        .setCategory(NotificationCompat.CATEGORY_WORKOUT)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setContentIntent(inGamePendingIntent)

    private val ongoingActivityStatus = Status.Builder()
        // Sets the text used across various surfaces.
        .addTemplate(context.getString(R.string.app_name))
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
                inGamePendingIntent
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
                chooseServerPendingIntent
            )
            .setStatus(ongoingActivityStatus)
            .build()

    init {
        // Android drops notifications that are posted to a channel that doesn't exist.
        notificationManager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName(context.getString(R.string.notification_channel_ongoing_game))
                .build()
        )
        chooseServerOngoingActivity.apply(context)
        inGameOngoingActivity.apply(context)
    }

    fun startOngoingActivity(ongoingNotificationActivity: OngoingNotificationActivity) {
        val notification = when (ongoingNotificationActivity) {
            OngoingNotificationActivity.InGame -> inGameNotificationBuilder
            OngoingNotificationActivity.ChooseServer -> chooseServerNotificationBuilder
            else -> return
        }

        if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            Log.w(TAG, "Notification permission not granted")
            return
        }
        notificationManager.notify(NOTIFICATION_ID, notification.build())
        currentOngoingActivity = ongoingNotificationActivity
    }

    /** Brings back the existing activity, along with its game, instead of creating another one. */
    private fun returnToActivityIntent(activity: Class<out Activity>) =
        Intent(context, activity)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)

    fun endOngoingActivity() {
        notificationManager.cancel(NOTIFICATION_ID)
        currentOngoingActivity = OngoingNotificationActivity.None
    }

    fun getCurrentOngoingActivity() : OngoingNotificationActivity {
        return currentOngoingActivity
    }

    companion object {
        private const val TAG = "OngoingNotification"
        val CHANNEL_ID = "channel"
        val NOTIFICATION_ID = 1
    }
}
