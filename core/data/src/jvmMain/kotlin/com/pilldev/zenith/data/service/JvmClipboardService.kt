package com.pilldev.zenith.data.service

import com.pilldev.zenith.domain.service.ClipboardService
import me.tatarka.inject.annotations.Inject
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

@Inject
public class JvmClipboardService : ClipboardService {
    override fun copyText(
        text: String,
        label: String
    ) {
        runCatching {
            val selection = StringSelection(text)
            Toolkit.getDefaultToolkit().systemClipboard.setContents(selection, selection)
        }.let { }
    }
}
