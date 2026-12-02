package com.pilldev.zenith.data

/**
 * Loads and renders the modern, branded HTML response page for the local desktop loopback server.
 * Uses the standalone template file from resources (oauth/oauth_redirect.html).
 */
internal fun generateOAuthFeedbackHtml(
    success: Boolean,
    errorMessage: String? = null,
): String {
    val template =
        JvmGoogleOAuthServer::class.java
            .getResourceAsStream("/oauth/oauth_redirect.html")
            ?.bufferedReader(Charsets.UTF_8)
            ?.use { it.readText() }
            ?: fallbackHtml(success, errorMessage)

    val pageTitle = if (success) "Вход выполнен успешно" else "Ошибка авторизации"
    val title = if (success) "Вход выполнен успешно" else "Ошибка авторизации"
    val badgeClass = if (success) "badge-success" else "badge-error"
    val badgeText = if (success) "Google Drive подключен" else "Требуется действие"
    val description =
        if (success) {
            "Ваш аккаунт успешно синхронизирован с Zenith. Теперь закладки и история будут обновляться автоматически."
        } else {
            errorMessage ?: "Не удалось подтвердить вход в Google. Закройте эту вкладку и повторите попытку в приложении."
        }
    val buttonText = if (success) "Закрыть вкладку" else "Закрыть окно"
    val buttonClass = if (success) "btn-primary" else "btn-secondary"
    val rectFill = if (success) "#72FF30" else "#222222"
    val boltColor = if (success) "#000000" else "#FF5252"

    return template
        .replace("{{PAGE_TITLE}}", pageTitle)
        .replace("{{TITLE}}", title)
        .replace("{{BADGE_CLASS}}", badgeClass)
        .replace("{{BADGE_TEXT}}", badgeText)
        .replace("{{DESCRIPTION}}", description)
        .replace("{{BUTTON_TEXT}}", buttonText)
        .replace("{{BUTTON_CLASS}}", buttonClass)
        .replace("{{RECT_FILL}}", rectFill)
        .replace("{{BOLT_COLOR}}", boltColor)
}

private fun fallbackHtml(
    success: Boolean,
    errorMessage: String?,
): String {
    val title = if (success) "Zenith: Вход выполнен успешно!" else "Zenith: Ошибка авторизации"
    val desc =
        errorMessage
            ?: if (success) {
                "Вы можете закрыть эту вкладку (Ctrl+W) и вернуться в приложение."
            } else {
                "Повторите попытку в приложении."
            }
    return "<!DOCTYPE html><html><body style='background:#080808;color:#fff;text-align:center;padding:50px;font-family:sans-serif;'><h2>$title</h2><p>$desc</p></body></html>"
}
