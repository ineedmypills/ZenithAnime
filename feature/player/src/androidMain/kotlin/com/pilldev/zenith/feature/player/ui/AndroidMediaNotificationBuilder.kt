package com.pilldev.zenith.feature.player.ui

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.media.session.MediaSession
import android.os.Build
import com.pilldev.zenith.feature.player.session.MediaSessionMetadata
import com.pilldev.zenith.feature.player.session.MediaSessionPlaybackState

internal object AndroidMediaNotificationBuilder {
    fun build(
        context: Context,
        token: MediaSession.Token,
        metadata: MediaSessionMetadata,
        state: MediaSessionPlaybackState,
        artwork: Bitmap?,
        subtitleText: String,
        playPauseAction: String,
        previousAction: String,
        nextAction: String,
        stopAction: String,
    ): Notification {
        val style = Notification.MediaStyle().setMediaSession(token)
        val builder =
            createBuilder(context)
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle(metadata.title)
                .setContentText(subtitleText)
                .setOngoing(state.isPlaying)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setContentIntent(createContentIntent(context))
                .setDeleteIntent(broadcastPendingIntent(context, stopAction, 13))

        val compactIndices = addActions(context, builder, state, playPauseAction, previousAction, nextAction)
        style.setShowActionsInCompactView(*compactIndices)
        builder.setStyle(style)
        artwork?.let(builder::setLargeIcon)
        return builder.build()
    }

    private fun createBuilder(context: Context): Notification.Builder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, ZenithMediaPlaybackService.CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }

    private fun createContentIntent(context: Context): PendingIntent? =
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { launchIntent ->
            PendingIntent.getActivity(
                context,
                0,
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

    private fun addActions(
        context: Context,
        builder: Notification.Builder,
        state: MediaSessionPlaybackState,
        playPauseAction: String,
        previousAction: String,
        nextAction: String,
    ): IntArray {
        var index = 0
        val compact = mutableListOf<Int>()
        if (state.canGoPrevious) {
            builder.addAction(makeAction(context, android.R.drawable.ic_media_previous, "Previous", previousAction, 11))
            compact += index++
        }
        val playPauseIcon =
            if (state.isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        val playPauseTitle = if (state.isPlaying) "Pause" else "Play"
        builder.addAction(makeAction(context, playPauseIcon, playPauseTitle, playPauseAction, 10))
        compact += index++
        if (state.canGoNext) {
            builder.addAction(makeAction(context, android.R.drawable.ic_media_next, "Next", nextAction, 12))
            compact += index
        }
        return compact.toIntArray()
    }

    private fun makeAction(
        context: Context,
        iconRes: Int,
        title: String,
        action: String,
        requestCode: Int,
    ): Notification.Action =
        Notification.Action
            .Builder(
                Icon.createWithResource(context, iconRes),
                title,
                broadcastPendingIntent(context, action, requestCode),
            ).build()

    private fun broadcastPendingIntent(
        context: Context,
        action: String,
        requestCode: Int,
    ): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(action).setPackage(context.packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}
