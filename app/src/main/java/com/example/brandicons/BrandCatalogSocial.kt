package com.example.brandicons

internal object BrandCatalogSocial {

    val brands: List<BrandIconSpec> = listOf(
        BrandIconSpec(
            id = "discord",
            displayName = "Discord",
            brandColorArgb = 0xFF5865F2,
            aliases = listOf("discord", "ديسكورد"),
            domainKeywords = listOf("discord.com", "discordapp.com", "discord.gg"),
            layers = listOf(
                BrandVectorLayer(
                    "M19.3 6.2A15.8 15.8 0 0 0 15.3 5l-.5 1.1a14.4 14.4 0 0 0-5.6 0L8.7 5a15.8 15.8 0 0 0-4 1.2C2.2 10 1.5 13.7 1.8 17.3a16 16 0 0 0 4.9 2.5l1-1.6a10.4 10.4 0 0 1-1.6-.8l.4-.3a11.4 11.4 0 0 0 11 0l.4.3c-.5.3-1.1.6-1.6.8l1 1.6a16 16 0 0 0 4.9-2.5c.4-4.2-.6-7.8-2.9-11.1zM8.7 15c-1 0-1.8-.9-1.8-2s.8-2 1.8-2 1.8.9 1.8 2-.8 2-1.8 2zm6.6 0c-1 0-1.8-.9-1.8-2s.8-2 1.8-2 1.8.9 1.8 2-.8 2-1.8 2z",
                    0xFF7289DA,
                    isEvenOdd = true
                )
            )
        ),
        BrandIconSpec(
            id = "x",
            displayName = "X",
            brandColorArgb = 0xFFE5E5EA,
            aliases = listOf("x", "x.com", "twitter", "تويتر", "إكس"),
            domainKeywords = listOf("x.com", "twitter.com"),
            layers = listOf(
                BrandVectorLayer(
                    "M18.2 4H21l-6.1 7 7.2 9h-5.6l-4.4-5.7L7 20H4.2l6.5-7.4L3.8 4h5.7l4 5.3L18.2 4zm-1 14.3h1.6L8.7 5.6H7l10.2 12.7z",
                    0xFFF6EDE4
                )
            )
        ),
        BrandIconSpec(
            id = "facebook",
            displayName = "Facebook",
            brandColorArgb = 0xFF1877F2,
            aliases = listOf("facebook", "fb", "meta", "فيسبوك", "ميتا"),
            domainKeywords = listOf("facebook.com", "fb.com", "meta.com"),
            layers = listOf(
                BrandVectorLayer("M12 2.5a9.5 9.5 0 1 0 0 19 9.5 9.5 0 0 0 0-19z", 0xFF1877F2),
                BrandVectorLayer("M14.7 13.5l.4-2.6h-2.5V9.2c0-.7.3-1.4 1.4-1.4h1.1V5.6s-1-.2-2-.2c-2 0-3.3 1.2-3.3 3.4v2H7.6v2.6h2.2v6.6h2.8v-6.6h2.1z", 0xFFFFFFFF)
            )
        ),
        BrandIconSpec(
            id = "instagram",
            displayName = "Instagram",
            brandColorArgb = 0xFFE4405F,
            aliases = listOf("instagram", "ig", "insta", "انستقرام", "إنستغرام", "انستغرام"),
            domainKeywords = listOf("instagram.com"),
            layers = listOf(
                BrandVectorLayer("M7 3h10a4 4 0 0 1 4 4v10a4 4 0 0 1-4 4H7a4 4 0 0 1-4-4V7a4 4 0 0 1 4-4z", 0xFFE4405F, isStroke = true, strokeWidth = 2.1f),
                BrandVectorLayer("M12 8.2a3.8 3.8 0 1 0 0 7.6 3.8 3.8 0 0 0 0-7.6z", 0xFFF77737, isStroke = true, strokeWidth = 2f),
                BrandVectorLayer("M17.2 6.8a1 1 0 1 0 0 2 1 1 0 0 0 0-2z", 0xFFFCAF45)
            )
        ),
        BrandIconSpec(
            id = "whatsapp",
            displayName = "WhatsApp",
            brandColorArgb = 0xFF25D366,
            aliases = listOf("whatsapp", "واتساب", "واتس اب"),
            domainKeywords = listOf("whatsapp.com"),
            layers = listOf(
                BrandVectorLayer("M12 2.5A9.3 9.3 0 0 0 3.9 16.5L2.7 21l4.6-1.2A9.3 9.3 0 1 0 12 2.5z", 0xFF25D366),
                BrandVectorLayer("M15.8 14.3c-.2-.1-1.3-.7-1.5-.7-.2-.1-.4-.1-.5.1-.2.2-.6.7-.7.9-.1.1-.3.2-.5.1-1-.5-1.9-1.2-2.6-2.2-.2-.2 0-.4.1-.5l.5-.6c.1-.2.1-.3.1-.5l-.7-1.6c-.2-.4-.4-.3-.6-.3h-.5c-.2 0-.5.1-.7.3-.8.8-1 1.9-.5 3.1.8 1.9 2.3 3.4 4.3 4.2 1.2.5 2.1.4 2.8.2.8-.2 1.3-.9 1.5-1.5.1-.5.1-.9-.1-1z", 0xFFFFFFFF)
            )
        ),
        BrandIconSpec(
            id = "telegram",
            displayName = "Telegram",
            brandColorArgb = 0xFF26A5E4,
            aliases = listOf("telegram", "تيليجرام", "تليجرام"),
            domainKeywords = listOf("telegram.org", "t.me"),
            layers = listOf(
                BrandVectorLayer("M12 2.5a9.5 9.5 0 1 0 0 19 9.5 9.5 0 0 0 0-19z", 0xFF26A5E4),
                BrandVectorLayer("M17.2 8.1l-1.9 9c-.1.6-.5.8-1 .5l-2.9-2.1-1.4 1.3c-.2.2-.3.3-.6.3l.2-2.9 5.3-4.8c.2-.2-.1-.3-.4-.1l-6.6 4.1-2.8-.9c-.6-.2-.6-.6.1-.9l11-4.2c.5-.2 1 .1.8.8z", 0xFFFFFFFF)
            )
        ),
        BrandIconSpec(
            id = "signal",
            displayName = "Signal",
            brandColorArgb = 0xFF3A76F0,
            aliases = listOf("signal", "سيجنال"),
            domainKeywords = listOf("signal.org"),
            layers = listOf(
                BrandVectorLayer("M12 4.5a7.5 7.5 0 0 0-6.5 11.2l-1 3.3 3.4-1A7.5 7.5 0 1 0 12 4.5z", 0xFF3A76F0),
                BrandVectorLayer("M12 2a10 10 0 0 1 10 10", 0xFF7CA7FF, isStroke = true, strokeWidth = 1.6f)
            )
        ),
        BrandIconSpec(
            id = "snapchat",
            displayName = "Snapchat",
            brandColorArgb = 0xFFFFFC00,
            aliases = listOf("snapchat", "snap", "سناب", "سناب شات"),
            domainKeywords = listOf("snapchat.com"),
            layers = listOf(
                BrandVectorLayer(
                    "M12 3.5c-2.6 0-4.4 1.9-4.4 4.5v1.6c-.5-.2-1.1 0-1.2.5-.1.4.2.9.7 1.1.3.1.4.3.3.6-.5 1.3-1.8 2.4-3.1 2.9-.3.1-.4.4-.2.7.5.5 1.4.9 2.5 1.1.2 0 .3.2.4.4.1.4.4.6.8.5 1.1-.2 1.8-.1 2.6.4.5.3 1 .6 1.6.6s1.1-.3 1.6-.6c.8-.5 1.5-.6 2.6-.4.4.1.7-.1.8-.5.1-.2.2-.4.4-.4 1.1-.2 2-.6 2.5-1.1.2-.3.1-.6-.2-.7-1.3-.5-2.6-1.6-3.1-2.9-.1-.3 0-.5.3-.6.5-.2.8-.7.7-1.1-.1-.5-.7-.7-1.2-.5V8c0-2.6-1.8-4.5-4.4-4.5z",
                    0xFFFFFC00
                )
            )
        ),
        BrandIconSpec(
            id = "tiktok",
            displayName = "TikTok",
            brandColorArgb = 0xFFEE1D52,
            aliases = listOf("tiktok", "tik tok", "تيك توك"),
            domainKeywords = listOf("tiktok.com"),
            layers = listOf(
                BrandVectorLayer("M15.8 4.2c.6 1.4 1.8 2.4 3.4 2.6v2.7c-1.3 0-2.5-.4-3.4-1v6.2a4.9 4.9 0 1 1-4.9-4.9c.3 0 .6 0 .9.1v2.7a2.2 2.2 0 1 0 1.4 2.1V4.2h2.6z", 0xFF25F4EE),
                BrandVectorLayer("M16.5 4.8c.6 1.4 1.8 2.4 3.4 2.6v2.7c-1.3 0-2.5-.4-3.4-1v6.2a4.9 4.9 0 1 1-4.9-4.9c.3 0 .6 0 .9.1v2.7a2.2 2.2 0 1 0 1.4 2.1V4.8h2.6z", 0xFFFE2C55),
                BrandVectorLayer("M16.1 4.5c.6 1.4 1.8 2.4 3.4 2.6v2.7c-1.3 0-2.5-.4-3.4-1v6.2a4.9 4.9 0 1 1-4.9-4.9c.3 0 .6 0 .9.1v2.7a2.2 2.2 0 1 0 1.4 2.1V4.5h2.6z", 0xFFFFFFFF)
            )
        ),
        BrandIconSpec(
            id = "reddit",
            displayName = "Reddit",
            brandColorArgb = 0xFFFF4500,
            aliases = listOf("reddit", "ريديت"),
            domainKeywords = listOf("reddit.com"),
            layers = listOf(
                BrandVectorLayer("M12 2.5a9.5 9.5 0 1 0 0 19 9.5 9.5 0 0 0 0-19z", 0xFFFF4500),
                BrandVectorLayer("M17.5 12.2a1.3 1.3 0 0 0-2.2-.9c-.9-.6-2.1-.9-3.3-1l.6-2.7 1.9.4a1 1 0 1 0 .2-.9l-2.4-.5c-.2 0-.4.1-.5.3l-.7 3.3c-1.3 0-2.5.4-3.4 1a1.3 1.3 0 1 0-1.4 2.1c0 .2 0 .4 0 .6 0 2.3 2.5 4.2 5.7 4.2s5.7-1.9 5.7-4.2c0-.2 0-.4 0-.6.3-.3.5-.7.5-1.1z", 0xFFFFFFFF),
                BrandVectorLayer("M9.8 13.8a.9.9 0 1 1 0-1.8.9.9 0 0 1 0 1.8zm4.4 0a.9.9 0 1 1 0-1.8.9.9 0 0 1 0 1.8z", 0xFFFF4500)
            )
        ),
        BrandIconSpec(
            id = "linkedin",
            displayName = "LinkedIn",
            brandColorArgb = 0xFF0A66C2,
            aliases = listOf("linkedin", "لينكدإن", "لينكد ان"),
            domainKeywords = listOf("linkedin.com"),
            layers = listOf(
                BrandVectorLayer("M4.5 3h15A1.5 1.5 0 0 1 21 4.5v15a1.5 1.5 0 0 1-1.5 1.5h-15A1.5 1.5 0 0 1 3 19.5v-15A1.5 1.5 0 0 1 4.5 3z", 0xFF0A66C2),
                BrandVectorLayer("M6.5 10h2.6v7.5H6.5V10zm1.3-4a1.5 1.5 0 1 1 0 3 1.5 1.5 0 0 1 0-3zM11 10h2.5v1c.5-.8 1.4-1.2 2.4-1.2 2 0 3.1 1.3 3.1 3.5v4.2h-2.6v-3.7c0-1-.4-1.7-1.3-1.7-.9 0-1.5.6-1.5 1.7v3.7H11V10z", 0xFFFFFFFF)
            )
        ),
        BrandIconSpec(
            id = "pinterest",
            displayName = "Pinterest",
            brandColorArgb = 0xFFE60023,
            aliases = listOf("pinterest", "بنترست"),
            domainKeywords = listOf("pinterest.com"),
            layers = listOf(
                BrandVectorLayer("M12 2.5a9.5 9.5 0 1 0 0 19 9.5 9.5 0 0 0 0-19z", 0xFFE60023),
                BrandVectorLayer("M12.3 6.5c-3 0-4.8 2-4.8 4.1 0 1 .5 1.9 1.3 2.2.1.1.2 0 .3-.2l.2-.9c0-.1 0-.2-.1-.3-.3-.3-.4-.8-.4-1.3 0-1.5 1.2-2.7 3-2.7 1.6 0 2.6 1 2.6 2.4 0 1.8-.9 3.2-2.1 3.2-.7 0-1.2-.5-1-1.2.2-.8.5-1.6.5-2.1 0-.5-.3-.9-.8-.9-.7 0-1.2.7-1.2 1.6 0 .6.2 1 .2 1l-.8 3.5c-.2.9-.1 2 0 2.2l1.4-1.8.6-2.2c.3.5 1 .9 1.8.9 2.3 0 3.9-2 3.9-4.7 0-2.5-2.1-4.6-4.6-4.6z", 0xFFFFFFFF)
            )
        ),
        BrandIconSpec(
            id = "tumblr",
            displayName = "Tumblr",
            brandColorArgb = 0xFF36465D,
            aliases = listOf("tumblr"),
            domainKeywords = listOf("tumblr.com"),
            layers = listOf(
                BrandVectorLayer("M14 19.5c-2.6 0-4.5-1.4-4.5-4.3v-4.7H7.2V8c2.2-.6 3.3-2.2 3.5-4h2.5v3.8h3.4v2.7h-3.4v4.3c0 1.2.6 1.7 1.6 1.7.6 0 1.2-.2 1.7-.4v2.5c-.7.4-1.5.9-2.5.9z", 0xFFF6EDE4)
            )
        ),
        BrandIconSpec(
            id = "mastodon",
            displayName = "Mastodon",
            brandColorArgb = 0xFF6364FF,
            aliases = listOf("mastodon"),
            domainKeywords = listOf("mastodon.social", "mastodon.online"),
            layers = listOf(
                BrandVectorLayer("M19.8 14.3c-.3 1.4-2.4 2.9-4.9 3.2-1.3.2-2.6.3-3.9.2-2.2-.1-3.9-.6-3.9-.6v.8c.3 2 2 2.1 3.7 2.2 1.7.1 3.2-.4 3.2-.4l.1 1.6s-1.2.6-3.3.7c-1.2.1-2.6 0-4.3-.5-3.6-1-4.2-4.8-4.3-8.6v-2.6c0-4 2.6-5.2 2.6-5.2 1.3-.6 3.6-.8 5.9-.8h.1c2.3 0 4.6.2 5.9.8 0 0 2.6 1.2 2.6 5.2 0 0 0 3-.5 4z", 0xFF6364FF),
                BrandVectorLayer("M17.2 14.2h-2.1v-4c0-.9-.4-1.3-1.1-1.3-.8 0-1.2.5-1.2 1.5v2.2h-2v-2.2c0-1-.4-1.5-1.2-1.5-.7 0-1.1.4-1.1 1.3v4H6.4v-4.2c0-1.9 1.2-3 2.9-3 1 0 1.8.4 2.2 1.2l.5.8.5-.8c.4-.8 1.2-1.2 2.2-1.2 1.7 0 2.9 1.1 2.9 3v4.2z", 0xFFFFFFFF)
            )
        ),
        BrandIconSpec(
            id = "bluesky",
            displayName = "Bluesky",
            brandColorArgb = 0xFF0085FF,
            aliases = listOf("bluesky", "bsky"),
            domainKeywords = listOf("bsky.app", "bsky.social"),
            layers = listOf(
                BrandVectorLayer("M6.5 5.2c2.2 1.7 4.5 5 5.5 7 1-2 3.3-5.3 5.5-7 1.6-1.2 4.2-2.2 4.2.8 0 .6-.3 4.8-.6 5.5-.7 2.4-3.1 3-5.3 2.6 3.8.7 4.8 2.8 2.7 5-4 4.1-5.8-1-6.5-2.6-.7 1.6-2.5 6.7-6.5 2.6-2.1-2.2-1.1-4.3 2.7-5-2.2.4-4.6-.2-5.3-2.6-.3-.7-.6-4.9-.6-5.5 0-3 2.6-2 4.2-.8z", 0xFF1185FE)
            )
        ),
        BrandIconSpec(
            id = "threads",
            displayName = "Threads",
            brandColorArgb = 0xFFE5E5EA,
            aliases = listOf("threads", "threads.net"),
            domainKeywords = listOf("threads.net"),
            layers = listOf(
                BrandVectorLayer("M12.3 15.8c1.9 0 3.2-1.2 3.2-3 0-1.6-1.1-2.8-2.8-2.8-1.4 0-2.4.9-2.4 2.1 0 1 .7 1.7 1.7 1.7.8 0 1.4-.4 1.6-1.1", 0xFFF6EDE4, isStroke = true, strokeWidth = 1.9f),
                BrandVectorLayer("M17.2 12c0 3.6-2.1 6-5.2 6-3.4 0-5.8-2.5-5.8-6s2.4-6 5.8-6c2.6 0 4.6 1.3 5.3 3.5", 0xFFF6EDE4, isStroke = true, strokeWidth = 1.9f)
            )
        ),
        BrandIconSpec(
            id = "twitch",
            displayName = "Twitch",
            brandColorArgb = 0xFF9146FF,
            aliases = listOf("twitch", "تويتش"),
            domainKeywords = listOf("twitch.tv"),
            layers = listOf(
                BrandVectorLayer("M4.5 3L3 6.8v12.7h4.5V22l2.8-2.5h3.7l5.5-5.5V3H4.5zm13.2 10l-3 3h-3.8l-2.7 2.5V16H5.8V4.8h11.9V13z", 0xFF9146FF),
                BrandVectorLayer("M14.3 7.5h1.8v4.8h-1.8zM10.2 7.5H12v4.8h-1.8z", 0xFFF6EDE4)
            )
        ),
        BrandIconSpec(
            id = "kick",
            displayName = "Kick",
            brandColorArgb = 0xFF53FC18,
            aliases = listOf("kick", "kick.com"),
            domainKeywords = listOf("kick.com"),
            layers = listOf(
                BrandVectorLayer("M4 3h5v4.5h2V5.2h2V3h5v6.5h-2v5h2V21h-5v-2.2h-2v-2.3H9V21H4V3z", 0xFF53FC18)
            )
        ),
        BrandIconSpec(
            id = "youtube",
            displayName = "YouTube",
            brandColorArgb = 0xFFFF0000,
            aliases = listOf("youtube", "yt", "يوتيوب"),
            domainKeywords = listOf("youtube.com", "youtu.be"),
            layers = listOf(
                BrandVectorLayer("M21.6 7.2a2.8 2.8 0 0 0-2-2C17.9 4.7 12 4.7 12 4.7s-5.9 0-7.6.5a2.8 2.8 0 0 0-2 2C2 8.9 2 12 2 12s0 3.1.4 4.8a2.8 2.8 0 0 0 2 2c1.7.5 7.6.5 7.6.5s5.9 0 7.6-.5a2.8 2.8 0 0 0 2-2c.4-1.7.4-4.8.4-4.8s0-3.1-.4-4.8z", 0xFFFF0000),
                BrandVectorLayer("M10 15.2V8.8l5.5 3.2L10 15.2z", 0xFFFFFFFF)
            )
        ),
        BrandIconSpec(
            id = "spotify",
            displayName = "Spotify",
            brandColorArgb = 0xFF1DB954,
            aliases = listOf("spotify", "سبوتيفاي"),
            domainKeywords = listOf("spotify.com"),
            layers = listOf(
                BrandVectorLayer("M12 2.5a9.5 9.5 0 1 0 0 19 9.5 9.5 0 0 0 0-19z", 0xFF1DB954),
                BrandVectorLayer("M6.8 9.6c3.5-1 7.6-.8 10.6.8M7.6 12.6c2.9-.8 6.2-.6 8.8.7M8.5 15.4c2.2-.6 4.7-.4 6.7.6", 0xFF0A0A0A, isStroke = true, strokeWidth = 1.7f)
            )
        ),
        BrandIconSpec(
            id = "netflix",
            displayName = "Netflix",
            brandColorArgb = 0xFFE50914,
            aliases = listOf("netflix", "نتفليكس"),
            domainKeywords = listOf("netflix.com"),
            layers = listOf(
                BrandVectorLayer("M6.5 3.5h3.2v17H6.5z", 0xFFB1060F),
                BrandVectorLayer("M14.3 3.5h3.2v17h-3.2z", 0xFFB1060F),
                BrandVectorLayer("M6.5 3.5h3.2l7.8 17h-3.2L6.5 3.5z", 0xFFE50914)
            )
        ),
        BrandIconSpec(
            id = "patreon",
            displayName = "Patreon",
            brandColorArgb = 0xFFFF424D,
            aliases = listOf("patreon", "باتريون"),
            domainKeywords = listOf("patreon.com"),
            layers = listOf(
                BrandVectorLayer("M4.5 4h3.2v16H4.5z", 0xFFF6EDE4),
                BrandVectorLayer("M14.5 4a5.5 5.5 0 1 0 0 11 5.5 5.5 0 0 0 0-11z", 0xFFFF424D)
            )
        ),
        BrandIconSpec(
            id = "substack",
            displayName = "Substack",
            brandColorArgb = 0xFFFF6719,
            aliases = listOf("substack"),
            domainKeywords = listOf("substack.com"),
            layers = listOf(
                BrandVectorLayer("M4.5 4h15v2.2h-15zM4.5 8h15v2.2h-15zM4.5 12h15v8.5L12 16.3l-7.5 4.2V12z", 0xFFFF6719)
            )
        ),
        BrandIconSpec(
            id = "medium",
            displayName = "Medium",
            brandColorArgb = 0xFFE5E5EA,
            aliases = listOf("medium"),
            domainKeywords = listOf("medium.com"),
            layers = listOf(
                BrandVectorLayer("M7.5 6.5a5.5 5.5 0 1 0 0 11 5.5 5.5 0 0 0 0-11z", 0xFFF6EDE4),
                BrandVectorLayer("M16.2 7a2.6 5 0 1 0 0 10 2.6 5 0 0 0 0-10z", 0xFFF6EDE4),
                BrandVectorLayer("M20.8 7.6a1 4.4 0 1 0 0 8.8 1 4.4 0 0 0 0-8.8z", 0xFFF6EDE4)
            )
        ),
        BrandIconSpec(
            id = "wordpress",
            displayName = "WordPress",
            brandColorArgb = 0xFF21759B,
            aliases = listOf("wordpress", "wp", "wordpress.com", "ووردبريس"),
            domainKeywords = listOf("wordpress.com", "wordpress.org"),
            layers = listOf(
                BrandVectorLayer("M12 2.5a9.5 9.5 0 1 0 0 19 9.5 9.5 0 0 0 0-19z", 0xFF21759B, isStroke = true, strokeWidth = 1.9f),
                BrandVectorLayer("M5.5 8.5l4 10.5 2.5-7 2.5 7 4-10.5", 0xFF21759B, isStroke = true, strokeWidth = 1.8f)
            )
        ),
        BrandIconSpec(
            id = "shopify",
            displayName = "Shopify",
            brandColorArgb = 0xFF95BF47,
            aliases = listOf("shopify", "شوبيفاي"),
            domainKeywords = listOf("shopify.com", "myshopify.com"),
            layers = listOf(
                BrandVectorLayer("M17.5 6.5l-1.5-.3c-.3-1.6-1.4-2.7-3-2.7h-.5c-.4-.6-1-.9-1.7-.9-1.7 0-2.8 1.6-3.3 3.4l-2 .6L4 19l11.5 2.5 4.5-1.1-2.5-13.9z", 0xFF95BF47),
                BrandVectorLayer("M13.5 11.2c-.5-.2-1.1-.3-1.6-.3-.9 0-1.2.4-1.2.7 0 .9 2.4 1.2 2.4 3.3 0 1.6-1 2.7-2.6 2.7-1 0-1.9-.3-2.5-.7l.4-1.4c.6.4 1.2.6 1.8.6.6 0 .9-.3.9-.7 0-.9-2.4-1.1-2.4-3.2 0-1.5 1-2.6 2.7-2.6.8 0 1.5.2 2 .4l.1 1.3z", 0xFFFFFFFF)
            )
        ),
        BrandIconSpec(
            id = "ebay",
            displayName = "eBay",
            brandColorArgb = 0xFFE53238,
            aliases = listOf("ebay", "اي باي"),
            domainKeywords = listOf("ebay.com"),
            layers = listOf(
                BrandVectorLayer("M3.5 12h4.2c0-1.5-.9-2.5-2.1-2.5-1.2 0-2.1 1-2.1 2.5zm0 0c0 1.6 1 2.6 2.3 2.6.8 0 1.5-.3 1.9-.9", 0xFFE53238, isStroke = true, strokeWidth = 1.9f),
                BrandVectorLayer("M9.5 7v7.5M9.5 12a2.2 2.2 0 1 1 4.4 0 2.2 2.2 0 0 1-4.4 0z", 0xFF0064D2, isStroke = true, strokeWidth = 1.9f),
                BrandVectorLayer("M16 14.5a2 2 0 1 0 0-4 2 2 0 0 0 0 4zm2-4v4.2M19.5 10l1.5 4.5 1.5-4.5", 0xFFF5AF02, isStroke = true, strokeWidth = 1.8f)
            )
        ),
        BrandIconSpec(
            id = "etsy",
            displayName = "Etsy",
            brandColorArgb = 0xFFF1641E,
            aliases = listOf("etsy"),
            domainKeywords = listOf("etsy.com"),
            layers = listOf(
                BrandVectorLayer("M6.5 5h10.5l-.3 3.5h-.9c-.4-1.6-1-2.1-2.8-2.1H9.6v4.8h2.8c1.5 0 1.9-.5 2.2-1.8h.9v4.8h-.9c-.3-1.3-.7-1.7-2.2-1.7H9.6v5.2h3.5c2 0 2.7-.6 3.3-2.5h.9L17 19H6.5v-.8c1.2-.2 1.4-.5 1.4-1.8V7.6c0-1.3-.2-1.6-1.4-1.8V5z", 0xFFF1641E)
            )
        ),
        BrandIconSpec(
            id = "aliexpress",
            displayName = "AliExpress",
            brandColorArgb = 0xFFFF4747,
            aliases = listOf("aliexpress", "alibaba", "علي اكسبريس"),
            domainKeywords = listOf("aliexpress.com", "alibaba.com"),
            layers = listOf(
                BrandVectorLayer("M4 7.5h16l-1.2 12H5.2L4 7.5z", 0xFFFF4747),
                BrandVectorLayer("M8.5 7.5a3.5 3.5 0 0 1 7 0", 0xFFFFD04B, isStroke = true, strokeWidth = 2f)
            )
        ),
        BrandIconSpec(
            id = "airbnb",
            displayName = "Airbnb",
            brandColorArgb = 0xFFFF5A5F,
            aliases = listOf("airbnb"),
            domainKeywords = listOf("airbnb.com"),
            layers = listOf(
                BrandVectorLayer("M12 3.8c-1.3 0-2.3 1-3.3 3-1.3 2.5-3.4 6.7-3.4 8.8 0 2.3 1.8 4.2 4 4.2 1.2 0 2.1-.6 2.7-1.5.6.9 1.5 1.5 2.7 1.5 2.2 0 4-1.9 4-4.2 0-2.1-2.1-6.3-3.4-8.8-1-2-2-3-3.3-3z", 0xFFFF5A5F, isStroke = true, strokeWidth = 2.1f),
                BrandVectorLayer("M12 12.2a2.1 2.1 0 1 0 0 4.2 2.1 2.1 0 0 0 0-4.2z", 0xFFFF5A5F, isStroke = true, strokeWidth = 1.9f)
            )
        ),
        BrandIconSpec(
            id = "uber",
            displayName = "Uber",
            brandColorArgb = 0xFFE5E5EA,
            aliases = listOf("uber", "uber eats", "أوبر"),
            domainKeywords = listOf("uber.com"),
            layers = listOf(
                BrandVectorLayer("M6.5 6v6.5a5.5 5.5 0 0 0 11 0V6h-2.8v6.5a2.7 2.7 0 0 1-5.4 0V6H6.5z", 0xFFF6EDE4)
            )
        ),
        BrandIconSpec(
            id = "booking",
            displayName = "Booking.com",
            brandColorArgb = 0xFF003580,
            aliases = listOf("booking", "booking.com", "بوكينج"),
            domainKeywords = listOf("booking.com"),
            layers = listOf(
                BrandVectorLayer("M5 4h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z", 0xFF003580),
                BrandVectorLayer("M8 17V7h3.8c1.7 0 2.7.9 2.7 2.4 0 1-.6 1.8-1.4 2.1 1 .3 1.7 1.1 1.7 2.3 0 1.6-1.1 2.7-2.9 2.7H8zm2.3-6h1.3c.7 0 1.1-.4 1.1-1s-.4-1-1.1-1h-1.3v2zm0 4h1.5c.8 0 1.2-.4 1.2-1.1s-.4-1.1-1.2-1.1h-1.5V15z", 0xFFFFFFFF),
                BrandVectorLayer("M17.2 15.8a1.1 1.1 0 1 1 0 2.2 1.1 1.1 0 0 1 0-2.2z", 0xFF009FE3)
            )
        ),
        BrandIconSpec(
            id = "walmart",
            displayName = "Walmart",
            brandColorArgb = 0xFFFFC220,
            aliases = listOf("walmart"),
            domainKeywords = listOf("walmart.com"),
            layers = listOf(
                BrandVectorLayer("M12 3.5v4.2M12 16.3v4.2M4.7 7.7l3.6 2.1M15.7 14.2l3.6 2.1M19.3 7.7l-3.6 2.1M8.3 14.2l-3.6 2.1", 0xFFFFC220, isStroke = true, strokeWidth = 2.6f)
            )
        )
    )
}
