package com.pilldev.zenith.data.service

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.pilldev.zenith.domain.service.ClipboardService
import me.tatarka.inject.annotations.Inject

@Inject
public class AndroidClipboardService(
    private val context: Context,
) : ClipboardService {
    override fun copyText(
        text: String,
        label: String
    ) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        clipboard?.setPrimaryClip(clip)
    }
}
