package com.example.twin

data class WebClonePreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val url: String,
    val badgeColorHex: Long,
    val defaultDesktopMode: Boolean = false,
    val packageHints: List<String> = emptyList()
)

object WebClonePresets {
    val presets: List<WebClonePreset> = listOf(
        WebClonePreset(
            id = "whatsapp",
            name = "WhatsApp",
            subtitle = "WhatsApp Web Twin (Desktop Mode)",
            url = "https://web.whatsapp.com",
            badgeColorHex = 0xFF10B981,
            defaultDesktopMode = true,
            packageHints = listOf("com.whatsapp", "whatsapp")
        ),
        WebClonePreset(
            id = "facebook",
            name = "Facebook",
            subtitle = "2nd Facebook Account",
            url = "https://m.facebook.com",
            badgeColorHex = 0xFF3B82F6,
            packageHints = listOf("com.facebook.katana", "com.facebook.lite", "facebook")
        ),
        WebClonePreset(
            id = "instagram",
            name = "Instagram",
            subtitle = "2nd Instagram Feed & DMs",
            url = "https://www.instagram.com",
            badgeColorHex = 0xFFEC4899,
            packageHints = listOf("com.instagram.android", "instagram")
        ),
        WebClonePreset(
            id = "telegram",
            name = "Telegram",
            subtitle = "Telegram Web Twin",
            url = "https://web.telegram.org/k/",
            badgeColorHex = 0xFF00D2FF,
            packageHints = listOf("org.telegram.messenger", "telegram")
        ),
        WebClonePreset(
            id = "messenger",
            name = "Messenger",
            subtitle = "2nd Messenger Chat",
            url = "https://www.messenger.com",
            badgeColorHex = 0xFF6366F1,
            defaultDesktopMode = true,
            packageHints = listOf("com.facebook.orca", "messenger")
        ),
        WebClonePreset(
            id = "x",
            name = "X (Twitter)",
            subtitle = "2nd X / Twitter Feed",
            url = "https://x.com",
            badgeColorHex = 0xFF94A3B8,
            packageHints = listOf("com.twitter.android", "twitter")
        ),
        WebClonePreset(
            id = "discord",
            name = "Discord",
            subtitle = "2nd Discord Server Account",
            url = "https://discord.com/app",
            badgeColorHex = 0xFF818CF8,
            defaultDesktopMode = true,
            packageHints = listOf("com.discord", "discord")
        ),
        WebClonePreset(
            id = "gmail",
            name = "Gmail",
            subtitle = "2nd Google Mail Inbox",
            url = "https://mail.google.com",
            badgeColorHex = 0xFFEF4444,
            packageHints = listOf("com.google.android.gm", "gmail")
        )
    )

    fun findMatchingUrl(packageName: String, appName: String): String? {
        val pkgLower = packageName.lowercase()
        val nameLower = appName.lowercase()
        return presets.firstOrNull { preset ->
            preset.packageHints.any { hint -> pkgLower.contains(hint) || nameLower.contains(hint) }
        }?.url
    }
}
