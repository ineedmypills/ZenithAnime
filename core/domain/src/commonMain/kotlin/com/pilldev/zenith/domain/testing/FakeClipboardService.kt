package com.pilldev.zenith.domain.testing

import com.pilldev.zenith.domain.service.ClipboardService

public class FakeClipboardService : ClipboardService {
    public var lastCopiedText: String? = null
    public var lastCopiedLabel: String? = null

    override fun copyText(
        text: String,
        label: String
    ) {
        lastCopiedText = text
        lastCopiedLabel = label
    }
}
