package com.pilldev.zenith.data.notification

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.pilldev.zenith.domain.model.NotificationActions

public object NotificationIntentFactory {
    public fun createPlayIntent(
        context: Context,
        animeId: Int,
        episode: Int,
        title: String,
    ): PendingIntent? {
        val intent =
            context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                action = NotificationActions.ACTION_PLAY_EPISODE
                putExtra(NotificationActions.EXTRA_MEDIA_ID, animeId)
                putExtra(NotificationActions.EXTRA_EPISODE_NUMBER, episode)
                putExtra(NotificationActions.EXTRA_ANIME_TITLE, title)
            } ?: return null

        return PendingIntent.getActivity(
            context,
            animeId * 1000 + episode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    public fun createDetailsIntent(
        context: Context,
        animeId: Int,
        title: String,
    ): PendingIntent? {
        val intent =
            context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                action = NotificationActions.ACTION_OPEN_DETAILS
                putExtra(NotificationActions.EXTRA_MEDIA_ID, animeId)
                putExtra(NotificationActions.EXTRA_ANIME_TITLE, title)
            } ?: return null

        return PendingIntent.getActivity(
            context,
            animeId * 1000 + 999,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    public fun createBookmarksIntent(
        context: Context,
        notificationId: Int,
    ): PendingIntent? {
        val intent =
            context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                action = NotificationActions.ACTION_OPEN_BOOKMARKS
            } ?: return null

        return PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
