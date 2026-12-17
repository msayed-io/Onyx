package com.example.brandicons

internal object BrandCatalogTech {

    val brands: List<BrandIconSpec> = listOf(
        BrandIconSpec(
            id = "google",
            displayName = "Google",
            brandColorArgb = 0xFF4285F4,
            aliases = listOf("google", "gmail", "google workspace", "gsuite", "youtube", "gcp", "google cloud", "google play", "android", "جوجل", "قوقل", "غوغل"),
            domainKeywords = listOf("google.com", "gmail.com", "googlemail.com", "withgoogle.com", "workspace.google.com"),
            layers = listOf(
                BrandVectorLayer(
                    "M21.8 12.23c0-.71-.06-1.4-.18-2.05H12v3.88h5.5a4.7 4.7 0 0 1-2.04 3.08v2.56h3.3c1.93-1.78 3.04-4.4 3.04-7.47z",
                    0xFF4285F4
                ),
                BrandVectorLayer(
                    "M12 22c2.76 0 5.07-.91 6.76-2.47l-3.3-2.56c-.91.61-2.08.98-3.46.98-2.66 0-4.91-1.8-5.72-4.21H2.87v2.64A10 10 0 0 0 12 22z",
                    0xFF34A853
                ),
                BrandVectorLayer(
                    "M6.28 13.74A6.01 6.01 0 0 1 5.96 12c0-.6.11-1.19.32-1.74V7.62H2.87A10 10 0 0 0 2 12c0 1.61.39 3.14 1.07 4.38l3.21-2.64z",
                    0xFFFBBC05
                ),
                BrandVectorLayer(
                    "M12 6.05c1.5 0 2.85.52 3.91 1.53l2.93-2.93C17.06 2.99 14.75 2 12 2A10 10 0 0 0 2.87 7.62l3.41 2.64C7.09 7.85 9.34 6.05 12 6.05z",
                    0xFFEA4335
                )
            )
        ),
        BrandIconSpec(
            id = "microsoft",
            displayName = "Microsoft",
            brandColorArgb = 0xFF00A4EF,
            aliases = listOf("microsoft", "outlook", "hotmail", "windows live", "live.com", "office 365", "office365", "microsoft office", "microsoft 365", "azure", "entra", "onedrive", "microsoft teams", "skype", "msn", "مايكروسوفت", "اوتلوك"),
            domainKeywords = listOf("microsoft.com", "live.com", "outlook.com", "hotmail.com", "office.com", "office365.com", "microsoftonline.com", "azure.com"),
            layers = listOf(
                BrandVectorLayer("M3 3h8.5v8.5H3z", 0xFFF25022),
                BrandVectorLayer("M12.5 3H21v8.5h-8.5z", 0xFF7FBA00),
                BrandVectorLayer("M3 12.5h8.5V21H3z", 0xFF00A4EF),
                BrandVectorLayer("M12.5 12.5H21V21h-8.5z", 0xFFFFB900)
            )
        ),
        BrandIconSpec(
            id = "apple",
            displayName = "Apple",
            brandColorArgb = 0xFFE5E5EA,
            aliases = listOf("apple", "icloud", "apple id", "appleid", "app store", "appstore", "itunes", "ابل", "آبل", "ايكلاود"),
            domainKeywords = listOf("apple.com", "icloud.com", "me.com", "mac.com"),
            layers = listOf(
                BrandVectorLayer(
                    "M16.36 12.7c-.03-2.55 2.08-3.78 2.18-3.84-1.19-1.74-3.04-1.98-3.7-2.01-1.56-.16-3.07.93-3.87.93-.8 0-2.03-.91-3.34-.88-1.71.03-3.3 1-4.18 2.53-1.8 3.12-.46 7.73 1.28 10.26.86 1.24 1.87 2.63 3.21 2.58 1.29-.05 1.78-.83 3.34-.83 1.56 0 2 .83 3.35.8 1.39-.02 2.27-1.25 3.12-2.5 1-1.44 1.41-2.85 1.43-2.92-.03-.01-2.79-1.07-2.82-4.02zM13.84 5.36c.71-.86 1.19-2.05 1.06-3.24-1.02.04-2.27.68-3 1.54-.65.75-1.22 1.97-1.07 3.13 1.14.09 2.3-.58 3.01-1.43z",
                    0xFFF6EDE4
                )
            )
        ),
        BrandIconSpec(
            id = "amazon",
            displayName = "Amazon",
            brandColorArgb = 0xFFFF9900,
            aliases = listOf("amazon", "amazon.com", "amazon prime", "prime video", "primevideo", "kindle", "alexa", "audible", "أمازون", "امازون"),
            domainKeywords = listOf("amazon.com", "amazon.co.uk", "amazon.de", "amazon.sa", "amazon.ae", "amazon.eg"),
            layers = listOf(
                BrandVectorLayer(
                    "M15.6 14.9c-.44.32-1.08.49-1.81.49-1.46 0-2.52-.8-2.52-2.16 0-1.62 1.41-2.28 3.22-2.28.43 0 .88.03 1.26.08v2.45c0 .57-.03 1.03-.15 1.42zm2.88 1.65c-.22.2-.53.21-.77.08-1.08-.9-1.27-1.31-1.86-2.16-1.78 1.81-3.04 2.36-5.35 2.36-2.73 0-4.85-1.68-4.85-5.06 0-2.63 1.43-4.42 3.46-5.3 1.76-.77 4.22-.91 6.1-.91v-.34c0-.76.06-1.66-.39-2.32-.39-.59-1.14-.83-1.8-.83-1.22 0-2.31.63-2.58 1.93-.05.29-.27.57-.56.59l-3.13-.34c-.26-.06-.56-.27-.48-.68C6.65 3.16 9.57 2 12.19 2c1.49 0 3.43.4 4.6 1.53 1.49 1.39 1.35 3.24 1.35 5.25v4.76c0 1.43.59 2.06 1.15 2.83.2.28.24.61-.01.82l-.8.36z",
                    0xFFF6EDE4
                ),
                BrandVectorLayer(
                    "M19.8 18.95c-2.28 1.68-5.58 2.58-8.43 2.58-3.99 0-7.59-1.47-10.31-3.93-.21-.19-.02-.46.23-.31 2.94 1.71 6.57 2.74 10.33 2.74 2.53 0 5.31-.52 7.87-1.61.39-.17.71.25.31.53z",
                    0xFFFF9900
                ),
                BrandVectorLayer(
                    "M20.76 17.85c-.29-.37-1.93-.18-2.67-.09-.22.03-.26-.17-.05-.31 1.31-.92 3.45-.65 3.7-.35.25.31-.07 2.46-1.29 3.49-.19.16-.37.07-.29-.14.27-.69.89-2.23.6-2.6z",
                    0xFFFF9900
                )
            )
        ),
        BrandIconSpec(
            id = "yahoo",
            displayName = "Yahoo",
            brandColorArgb = 0xFF6001D2,
            aliases = listOf("yahoo", "ymail", "yahoo mail", "ياهو"),
            domainKeywords = listOf("yahoo.com", "ymail.com", "rocketmail.com"),
            layers = listOf(
                BrandVectorLayer("M3.5 6h3.7l2.9 6.6L13 6h3.6l-4.9 10.6V20H8.3v-3.4L3.5 6z", 0xFF9E55FF),
                BrandVectorLayer("M17.2 14.5l1.1-8.5h3.2l-1.9 8.5h-2.4z", 0xFF9E55FF),
                BrandVectorLayer("M16.5 18.2a1.65 1.65 0 1 1 3.3 0 1.65 1.65 0 0 1-3.3 0z", 0xFF9E55FF)
            )
        ),
        BrandIconSpec(
            id = "proton",
            displayName = "Proton",
            brandColorArgb = 0xFF6D4AFF,
            aliases = listOf("proton", "protonmail", "proton mail", "protonvpn", "proton pass", "protonpass", "proton drive", "بروتون"),
            domainKeywords = listOf("proton.me", "protonmail.com", "protonmail.ch", "pm.me"),
            layers = listOf(
                BrandVectorLayer(
                    "M4 5.5A1.5 1.5 0 0 1 5.5 4h1.1l5.4 4.5L17.4 4h1.1A1.5 1.5 0 0 1 20 5.5v13a1.5 1.5 0 0 1-1.5 1.5h-13A1.5 1.5 0 0 1 4 18.5v-13z",
                    0xFF6D4AFF
                ),
                BrandVectorLayer(
                    "M4 6.8l8 6.4 8-6.4v1.9l-8 6.3-8-6.3V6.8z",
                    0xFFC4B5FD
                )
            )
        ),
        BrandIconSpec(
            id = "zoho",
            displayName = "Zoho",
            brandColorArgb = 0xFFE42527,
            aliases = listOf("zoho", "zoho mail", "zoho crm", "zoho vault"),
            domainKeywords = listOf("zoho.com", "zohomail.com"),
            layers = listOf(
                BrandVectorLayer("M3 7h7v5H3z", 0xFFE42527),
                BrandVectorLayer("M8 12h7v5H8z", 0xFF00A651),
                BrandVectorLayer("M12 6h7v5h-7z", 0xFF0072CE),
                BrandVectorLayer("M14 13h7v5h-7z", 0xFFF7B500)
            )
        ),
        BrandIconSpec(
            id = "fastmail",
            displayName = "Fastmail",
            brandColorArgb = 0xFF3E6EF7,
            aliases = listOf("fastmail", "fastmail.com"),
            domainKeywords = listOf("fastmail.com", "fastmail.fm"),
            layers = listOf(
                BrandVectorLayer("M3 6.5A2.5 2.5 0 0 1 5.5 4h13A2.5 2.5 0 0 1 21 6.5v11a2.5 2.5 0 0 1-2.5 2.5h-13A2.5 2.5 0 0 1 3 17.5v-11z", 0xFF3E6EF7),
                BrandVectorLayer("M4.5 7l7.5 5.5L19.5 7", 0xFFFFFFFF, isStroke = true, strokeWidth = 2.1f)
            )
        ),
        BrandIconSpec(
            id = "tuta",
            displayName = "Tuta",
            brandColorArgb = 0xFF840010,
            aliases = listOf("tuta", "tutanota", "tuta mail"),
            domainKeywords = listOf("tuta.com", "tuta.io", "tutanota.com"),
            layers = listOf(
                BrandVectorLayer("M4 6h16v12H4z", 0xFFC81D32),
                BrandVectorLayer("M4 6l8 6 8-6", 0xFFFFFFFF, isStroke = true, strokeWidth = 2f)
            )
        ),
        BrandIconSpec(
            id = "yandex",
            displayName = "Yandex",
            brandColorArgb = 0xFFFC3F1D,
            aliases = listOf("yandex", "yandex mail"),
            domainKeywords = listOf("yandex.com", "yandex.ru", "ya.ru"),
            layers = listOf(
                BrandVectorLayer(
                    "M13.8 4h2.5v16h-2.5v-6.5h-1.3L9.3 20H6.5l3.6-6.9C8 12.3 7 10.6 7 8.5 7 5.5 9.1 4 12.3 4h1.5zm0 2.2h-1.4c-1.8 0-2.8.9-2.8 2.4 0 1.6 1 2.6 2.8 2.6h1.4V6.2z",
                    0xFFFC3F1D
                )
            )
        ),
        BrandIconSpec(
            id = "dropbox",
            displayName = "Dropbox",
            brandColorArgb = 0xFF0061FF,
            aliases = listOf("dropbox", "دروب بوكس"),
            domainKeywords = listOf("dropbox.com"),
            layers = listOf(
                BrandVectorLayer("M7.5 4L2 7.5 7.5 11 13 7.5 7.5 4z", 0xFF0061FF),
                BrandVectorLayer("M16.5 4L11 7.5 16.5 11 22 7.5 16.5 4z", 0xFF0061FF),
                BrandVectorLayer("M2 14.5L7.5 18 13 14.5 7.5 11 2 14.5z", 0xFF0061FF),
                BrandVectorLayer("M16.5 11L11 14.5 16.5 18 22 14.5 16.5 11z", 0xFF0061FF),
                BrandVectorLayer("M7.5 19.3L12 16.4l4.5 2.9L12 22l-4.5-2.7z", 0xFF4C9AFF)
            )
        ),
        BrandIconSpec(
            id = "box",
            displayName = "Box",
            brandColorArgb = 0xFF0061D5,
            aliases = listOf("box", "box.com", "box cloud"),
            domainKeywords = listOf("box.com"),
            layers = listOf(
                BrandVectorLayer("M5.5 7.5a3 3 0 1 0 0 6 3 3 0 0 0 0-6zm0-3v6", 0xFF2E8BFF, isStroke = true, strokeWidth = 2.2f),
                BrandVectorLayer("M12 10.5a3 3 0 1 0 0 6 3 3 0 0 0 0-6z", 0xFF2E8BFF, isStroke = true, strokeWidth = 2.2f),
                BrandVectorLayer("M16.5 10.5l4.5 6M21 10.5l-4.5 6", 0xFF2E8BFF, isStroke = true, strokeWidth = 2.2f)
            )
        ),
        BrandIconSpec(
            id = "mega",
            displayName = "MEGA",
            brandColorArgb = 0xFFD9272E,
            aliases = listOf("mega", "mega.nz", "mega.io"),
            domainKeywords = listOf("mega.nz", "mega.io"),
            layers = listOf(
                BrandVectorLayer("M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20z", 0xFFD9272E),
                BrandVectorLayer("M7 16V8h2.2l2.8 4 2.8-4H17v8h-2.1v-4.5L12 15.2l-2.9-3.7V16H7z", 0xFFFFFFFF)
            )
        ),
        BrandIconSpec(
            id = "nextcloud",
            displayName = "Nextcloud",
            brandColorArgb = 0xFF0082C9,
            aliases = listOf("nextcloud", "owncloud"),
            domainKeywords = listOf("nextcloud.com"),
            layers = listOf(
                BrandVectorLayer("M12 7a5 5 0 1 0 0 10 5 5 0 0 0 0-10z", 0xFF0082C9, isStroke = true, strokeWidth = 2.4f),
                BrandVectorLayer("M5 9.5a2.5 2.5 0 1 0 0 5 2.5 2.5 0 0 0 0-5z", 0xFF0082C9, isStroke = true, strokeWidth = 2.1f),
                BrandVectorLayer("M19 9.5a2.5 2.5 0 1 0 0 5 2.5 2.5 0 0 0 0-5z", 0xFF0082C9, isStroke = true, strokeWidth = 2.1f)
            )
        ),
        BrandIconSpec(
            id = "pcloud",
            displayName = "pCloud",
            brandColorArgb = 0xFF17BEBB,
            aliases = listOf("pcloud"),
            domainKeywords = listOf("pcloud.com"),
            layers = listOf(
                BrandVectorLayer("M6.5 18h11.5a4 4 0 0 0 .6-7.95A5.5 5.5 0 0 0 8 9a4.5 4.5 0 0 0-1.5 9z", 0xFF17BEBB),
                BrandVectorLayer("M10 10.5h2.5a2 2 0 0 1 0 4H10v2H8.5v-6H10z", 0xFFFFFFFF)
            )
        ),
        BrandIconSpec(
            id = "notion",
            displayName = "Notion",
            brandColorArgb = 0xFFE5E5EA,
            aliases = listOf("notion", "نوشن"),
            domainKeywords = listOf("notion.so", "notion.site"),
            layers = listOf(
                BrandVectorLayer("M5 5.5L14.5 4l4.5 2.2v12.3L9.5 20 5 17.8V5.5z", 0xFFF6EDE4, isStroke = true, strokeWidth = 2f),
                BrandVectorLayer("M8.5 16.5V9l2.2-.3 4.3 5.5V8.3l2-.3v8.5l-2.1.3-4.4-5.7v5.4z", 0xFFF6EDE4)
            )
        ),
        BrandIconSpec(
            id = "evernote",
            displayName = "Evernote",
            brandColorArgb = 0xFF00A82D,
            aliases = listOf("evernote"),
            domainKeywords = listOf("evernote.com"),
            layers = listOf(
                BrandVectorLayer(
                    "M7.5 4h7.2l2.3 2.5V16c0 2.2-1.5 4-3.8 4-1.5 0-2.6-.7-3-1.8-.3-.8 0-1.8.8-2.2.7-.4 1.6-.2 2 .4-.3.4-.2.9.2 1.1.6.3 1.3-.1 1.4-.9V12H9.2c-1.8 0-3.2-1.3-3.2-3.2V6.5C6 5.1 6.6 4 7.5 4z",
                    0xFF00A82D
                )
            )
        ),
        BrandIconSpec(
            id = "trello",
            displayName = "Trello",
            brandColorArgb = 0xFF0079BF,
            aliases = listOf("trello", "تريلو"),
            domainKeywords = listOf("trello.com"),
            layers = listOf(
                BrandVectorLayer("M4 4h16a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z", 0xFF0079BF),
                BrandVectorLayer("M5.5 6.5h4.8v9.5H5.5z", 0xFFFFFFFF),
                BrandVectorLayer("M12.7 6.5h4.8v6h-4.8z", 0xFFFFFFFF)
            )
        ),
        BrandIconSpec(
            id = "asana",
            displayName = "Asana",
            brandColorArgb = 0xFFF06A6A,
            aliases = listOf("asana"),
            domainKeywords = listOf("asana.com"),
            layers = listOf(
                BrandVectorLayer("M12 4.5a3.3 3.3 0 1 0 0 6.6 3.3 3.3 0 0 0 0-6.6z", 0xFFF06A6A),
                BrandVectorLayer("M6.3 13.4a3.3 3.3 0 1 0 0 6.6 3.3 3.3 0 0 0 0-6.6z", 0xFFF06A6A),
                BrandVectorLayer("M17.7 13.4a3.3 3.3 0 1 0 0 6.6 3.3 3.3 0 0 0 0-6.6z", 0xFFF06A6A)
            )
        ),
        BrandIconSpec(
            id = "monday",
            displayName = "Monday.com",
            brandColorArgb = 0xFFFF3D57,
            aliases = listOf("monday", "monday.com"),
            domainKeywords = listOf("monday.com"),
            layers = listOf(
                BrandVectorLayer("M4.5 16.5L8 9", 0xFFFF3D57, isStroke = true, strokeWidth = 3.2f),
                BrandVectorLayer("M10.5 16.5L14 9", 0xFFFFCB00, isStroke = true, strokeWidth = 3.2f),
                BrandVectorLayer("M17.8 14.2a2.1 2.1 0 1 0 0 4.2 2.1 2.1 0 0 0 0-4.2z", 0xFF00CA72)
            )
        ),
        BrandIconSpec(
            id = "clickup",
            displayName = "ClickUp",
            brandColorArgb = 0xFF7B68EE,
            aliases = listOf("clickup"),
            domainKeywords = listOf("clickup.com"),
            layers = listOf(
                BrandVectorLayer("M5 10.5L12 4l7 6.5", 0xFF7B68EE, isStroke = true, strokeWidth = 2.8f),
                BrandVectorLayer("M6 15.5c1.5 2.5 3.6 3.5 6 3.5s4.5-1 6-3.5", 0xFFFF4081, isStroke = true, strokeWidth = 2.8f)
            )
        ),
        BrandIconSpec(
            id = "atlassian",
            displayName = "Atlassian",
            brandColorArgb = 0xFF0052CC,
            aliases = listOf("atlassian", "jira", "confluence", "trello"),
            domainKeywords = listOf("atlassian.com", "atlassian.net", "jira.com"),
            layers = listOf(
                BrandVectorLayer("M8.6 11.4c-.4-.5-1.1-.4-1.4.1L3.3 19c-.3.6.1 1.2.8 1.2h5.5c.4 0 .7-.2.9-.5 1.1-2.2.5-5.7-1.9-8.3z", 0xFF2684FF),
                BrandVectorLayer("M11.6 3.8c-1.4 2.4-1.5 5.4-.3 8.1l3.6 7.8c.2.3.5.5.9.5h5.5c.7 0 1.1-.7.8-1.2L13.1 3.8c-.3-.6-1.2-.6-1.5 0z", 0xFF0052CC)
            )
        ),
        BrandIconSpec(
            id = "linear",
            displayName = "Linear",
            brandColorArgb = 0xFF5E6AD2,
            aliases = listOf("linear", "linear.app"),
            domainKeywords = listOf("linear.app"),
            layers = listOf(
                BrandVectorLayer("M12 2.5a9.5 9.5 0 1 0 9.5 9.5A9.5 9.5 0 0 0 12 2.5zm-7.3 9.2l7.6 7.6a7.5 7.5 0 0 1-7.6-7.6zm2.5-4.8l9.9 9.9a7.5 7.5 0 0 1-1.6 1.6L5.6 8.5a7.5 7.5 0 0 1 1.6-1.6z", 0xFF8E9BFF)
            )
        ),
        BrandIconSpec(
            id = "slack",
            displayName = "Slack",
            brandColorArgb = 0xFFE01E5A,
            aliases = listOf("slack", "سلاك"),
            domainKeywords = listOf("slack.com"),
            layers = listOf(
                BrandVectorLayer("M6 15a2 2 0 1 1-2-2h2v2zm1 0a2 2 0 1 1 4 0v5a2 2 0 1 1-4 0v-5z", 0xFFE01E5A),
                BrandVectorLayer("M9 6a2 2 0 1 1 2-2v2H9zm0 1a2 2 0 1 1 0 4H4a2 2 0 1 1 0-4h5z", 0xFF36C5F0),
                BrandVectorLayer("M18 9a2 2 0 1 1 2 2h-2V9zm-1 0a2 2 0 1 1-4 0V4a2 2 0 1 1 4 0v5z", 0xFF2EB67D),
                BrandVectorLayer("M15 18a2 2 0 1 1-2 2v-2h2zm0-1a2 2 0 1 1 0-4h5a2 2 0 1 1 0 4h-5z", 0xFFECB22E)
            )
        ),
        BrandIconSpec(
            id = "zoom",
            displayName = "Zoom",
            brandColorArgb = 0xFF2D8CFF,
            aliases = listOf("zoom", "zoom.us", "زوم"),
            domainKeywords = listOf("zoom.us", "zoom.com"),
            layers = listOf(
                BrandVectorLayer("M3 8a2 2 0 0 1 2-2h9a3 3 0 0 1 3 3v7a2 2 0 0 1-2 2H6a3 3 0 0 1-3-3V8z", 0xFF2D8CFF),
                BrandVectorLayer("M18 10.2l3.5-2.3c.6-.4 1.5 0 1.5.8v6.6c0 .8-.9 1.2-1.5.8L18 13.8v-3.6z", 0xFF2D8CFF)
            )
        ),
        BrandIconSpec(
            id = "cisco",
            displayName = "Cisco",
            brandColorArgb = 0xFF049FD9,
            aliases = listOf("cisco", "webex", "duo", "duo security"),
            domainKeywords = listOf("cisco.com", "webex.com", "duosecurity.com"),
            layers = listOf(
                BrandVectorLayer("M4 11v4M8 8v7M12 5v12M16 8v7M20 11v4", 0xFF049FD9, isStroke = true, strokeWidth = 2.3f)
            )
        ),
        BrandIconSpec(
            id = "openai",
            displayName = "OpenAI",
            brandColorArgb = 0xFF10A37F,
            aliases = listOf("openai", "chatgpt", "gpt", "sora", "اوبن اي اي", "شات جي بي تي"),
            domainKeywords = listOf("openai.com", "chatgpt.com"),
            layers = listOf(
                BrandVectorLayer("M12 3.5l5.5 3.2v6.4L12 16.3l-5.5-3.2V6.7L12 3.5z", 0xFF10A37F, isStroke = true, strokeWidth = 2f),
                BrandVectorLayer("M12 7.5l5.5 3.2v6.4L12 20.3l-5.5-3.2v-6.4L12 7.5z", 0xFF10A37F, isStroke = true, strokeWidth = 1.8f)
            )
        ),
        BrandIconSpec(
            id = "anthropic",
            displayName = "Anthropic",
            brandColorArgb = 0xFFD97757,
            aliases = listOf("anthropic", "claude", "claude.ai"),
            domainKeywords = listOf("anthropic.com", "claude.ai"),
            layers = listOf(
                BrandVectorLayer("M13.5 5L19 19h-2.8l-1.4-3.7H9.7L11 12.6h2.7L11.6 7 6.8 19H4L9.8 5h3.7z", 0xFFD97757)
            )
        ),
        BrandIconSpec(
            id = "huggingface",
            displayName = "Hugging Face",
            brandColorArgb = 0xFFFFD21E,
            aliases = listOf("huggingface", "hugging face", "hf"),
            domainKeywords = listOf("huggingface.co"),
            layers = listOf(
                BrandVectorLayer("M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z", 0xFFFFD21E),
                BrandVectorLayer("M8.8 10.5a1.1 1.1 0 1 1 0-2.2 1.1 1.1 0 0 1 0 2.2zm6.4 0a1.1 1.1 0 1 1 0-2.2 1.1 1.1 0 0 1 0 2.2z", 0xFF2D1E00),
                BrandVectorLayer("M8.2 14c1 1.8 2.4 2.5 3.8 2.5s2.8-.7 3.8-2.5", 0xFF2D1E00, isStroke = true, strokeWidth = 1.8f)
            )
        ),
        BrandIconSpec(
            id = "salesforce",
            displayName = "Salesforce",
            brandColorArgb = 0xFF00A1E0,
            aliases = listOf("salesforce", "sfdc"),
            domainKeywords = listOf("salesforce.com"),
            layers = listOf(
                BrandVectorLayer("M6.5 18h11a4 4 0 0 0 .8-7.9A5.2 5.2 0 0 0 8.5 8.5a4.5 4.5 0 0 0-2 9.5z", 0xFF00A1E0)
            )
        ),
        BrandIconSpec(
            id = "hubspot",
            displayName = "HubSpot",
            brandColorArgb = 0xFFFF7A59,
            aliases = listOf("hubspot"),
            domainKeywords = listOf("hubspot.com"),
            layers = listOf(
                BrandVectorLayer("M15 9V5.5M15 5.5a1.8 1.8 0 1 0 0-3.6 1.8 1.8 0 0 0 0 3.6zM15 15.5a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7zM12 13.5l-4.5 3M7.5 16.5a2 2 0 1 0 0 4 2 2 0 0 0 0-4z", 0xFFFF7A59, isStroke = true, strokeWidth = 2f)
            )
        ),
        BrandIconSpec(
            id = "zendesk",
            displayName = "Zendesk",
            brandColorArgb = 0xFF03363D,
            aliases = listOf("zendesk"),
            domainKeywords = listOf("zendesk.com"),
            layers = listOf(
                BrandVectorLayer("M4 5h7l-7 9V5z", 0xFF78A300),
                BrandVectorLayer("M4 19a3.5 3.5 0 0 0 7 0H4z", 0xFF78A300),
                BrandVectorLayer("M13 19h7l-7-9v9z", 0xFFF6EDE4),
                BrandVectorLayer("M13 5a3.5 3.5 0 0 0 7 0h-7z", 0xFFF6EDE4)
            )
        ),
        BrandIconSpec(
            id = "intercom",
            displayName = "Intercom",
            brandColorArgb = 0xFF286EFA,
            aliases = listOf("intercom"),
            domainKeywords = listOf("intercom.com", "intercom.io"),
            layers = listOf(
                BrandVectorLayer("M5 4h14a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H9l-4 3v-3a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z", 0xFF286EFA),
                BrandVectorLayer("M8 8v5M12 7v7M16 8v5", 0xFFFFFFFF, isStroke = true, strokeWidth = 1.9f)
            )
        )
    )
}
