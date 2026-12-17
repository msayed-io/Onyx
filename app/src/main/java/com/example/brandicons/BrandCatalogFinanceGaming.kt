package com.example.brandicons

internal object BrandCatalogFinanceGaming {

    val brands: List<BrandIconSpec> = listOf(
        // ---- Crypto & Exchanges ----
        BrandIconSpec(
            id = "binance",
            displayName = "Binance",
            brandColorArgb = 0xFFF0B90B,
            aliases = listOf("binance", "binance.com", "bnb", "باينانس", "بينانس"),
            domainKeywords = listOf("binance.com", "binance.us"),
            layers = listOf(
                BrandVectorLayer("M12 4.8L8.4 8.4l-1.9-1.9L12 1l5.5 5.5-1.9 1.9L12 4.8z", 0xFFF0B90B),
                BrandVectorLayer("M4.8 12l1.9-1.9L8.6 12l-1.9 1.9L4.8 12zM15.4 12l1.9-1.9L19.2 12l-1.9 1.9L15.4 12z", 0xFFF0B90B),
                BrandVectorLayer("M12 19.2l3.6-3.6 1.9 1.9L12 23l-5.5-5.5 1.9-1.9 3.6 3.6z", 0xFFF0B90B),
                BrandVectorLayer("M12 9.5L14.5 12 12 14.5 9.5 12 12 9.5z", 0xFFF0B90B)
            )
        ),
        BrandIconSpec(
            id = "coinbase",
            displayName = "Coinbase",
            brandColorArgb = 0xFF0052FF,
            aliases = listOf("coinbase", "coinbase pro", "كوين بيز"),
            domainKeywords = listOf("coinbase.com"),
            layers = listOf(
                BrandVectorLayer("M12 2.5a9.5 9.5 0 1 0 0 19 9.5 9.5 0 0 0 0-19zm0 14.2a4.7 4.7 0 1 1 3.7-7.5h-2.5a2.6 2.6 0 1 0 0 5.6h2.5a4.7 4.7 0 0 1-3.7 1.9z", 0xFF0052FF, isEvenOdd = true)
            )
        ),
        BrandIconSpec(
            id = "kraken",
            displayName = "Kraken",
            brandColorArgb = 0xFF5741D9,
            aliases = listOf("kraken"),
            domainKeywords = listOf("kraken.com"),
            layers = listOf(
                BrandVectorLayer("M12 3.5a8 8 0 0 0-8 8v5.5h2.4v-4.5c0-.6.5-1 1-1s1 .4 1 1V17h2.4v-4.5c0-.6.5-1 1-1s1 .4 1 1V17h2.4v-4.5c0-.6.5-1 1-1s1 .4 1 1V17H20v-5.5a8 8 0 0 0-8-8z", 0xFF7B61FF)
            )
        ),
        BrandIconSpec(
            id = "bybit",
            displayName = "Bybit",
            brandColorArgb = 0xFFF7A600,
            aliases = listOf("bybit"),
            domainKeywords = listOf("bybit.com"),
            layers = listOf(
                BrandVectorLayer("M4 6.5h4.2c1.8 0 3 .9 3 2.4 0 .9-.5 1.6-1.3 2 1 .3 1.7 1.1 1.7 2.2 0 1.6-1.3 2.6-3.2 2.6H4V6.5zm2.4 3.5h1.5c.6 0 1-.3 1-.9s-.4-.9-1-.9H6.4v1.8zm0 3.7h1.7c.7 0 1.1-.4 1.1-1s-.4-1-1.1-1H6.4v2z", 0xFFF6EDE4),
                BrandVectorLayer("M14 5h2.5v9H14z", 0xFFF7A600),
                BrandVectorLayer("M18 6.5h2.5v11H18z", 0xFFF6EDE4)
            )
        ),
        BrandIconSpec(
            id = "okx",
            displayName = "OKX",
            brandColorArgb = 0xFFE5E5EA,
            aliases = listOf("okx", "okex"),
            domainKeywords = listOf("okx.com", "okex.com"),
            layers = listOf(
                BrandVectorLayer("M4 4h4.8v4.8H4zM15.2 4H20v4.8h-4.8zM9.6 9.6h4.8v4.8H9.6zM4 15.2h4.8V20H4zM15.2 15.2H20V20h-4.8z", 0xFFF6EDE4)
            )
        ),
        BrandIconSpec(
            id = "kucoin",
            displayName = "KuCoin",
            brandColorArgb = 0xFF23AF91,
            aliases = listOf("kucoin"),
            domainKeywords = listOf("kucoin.com"),
            layers = listOf(
                BrandVectorLayer("M6 4v16M9 12l7.5-7.5M9 12l7.5 7.5", 0xFF23AF91, isStroke = true, strokeWidth = 2.8f),
                BrandVectorLayer("M15.5 10.5a1.5 1.5 0 1 0 0 3 1.5 1.5 0 0 0 0-3z", 0xFF23AF91)
            )
        ),
        BrandIconSpec(
            id = "bitget",
            displayName = "Bitget",
            brandColorArgb = 0xFF00F0FF,
            aliases = listOf("bitget"),
            domainKeywords = listOf("bitget.com"),
            layers = listOf(
                BrandVectorLayer("M13.5 4H7.8l5.7 5.7-4.3 4.3h5.7L20.5 8.3 13.5 4z", 0xFF00D8E8),
                BrandVectorLayer("M10.5 20h5.7l-5.7-5.7 4.3-4.3H9.1L3.5 15.7 10.5 20z", 0xFF00F0FF)
            )
        ),
        BrandIconSpec(
            id = "gateio",
            displayName = "Gate.io",
            brandColorArgb = 0xFF17E6A1,
            aliases = listOf("gate.io", "gateio", "gate"),
            domainKeywords = listOf("gate.io"),
            layers = listOf(
                BrandVectorLayer("M12 4a8 8 0 1 0 8 8h-4a4 4 0 1 1-4-4V4z", 0xFF2354E6),
                BrandVectorLayer("M12 4v8h8a8 8 0 0 0-8-8z", 0xFF17E6A1)
            )
        ),
        BrandIconSpec(
            id = "cryptocom",
            displayName = "Crypto.com",
            brandColorArgb = 0xFF103F68,
            aliases = listOf("crypto.com", "cryptocom"),
            domainKeywords = listOf("crypto.com"),
            layers = listOf(
                BrandVectorLayer("M12 2.5l8 4.6v9.8l-8 4.6-8-4.6V7.1l8-4.6z", 0xFF1199FA),
                BrandVectorLayer("M8.5 7.5h7l-.7 2.5H9.2l-.7-2.5zM9 11h6l-1 5.5h-4L9 11z", 0xFFFFFFFF)
            )
        ),
        BrandIconSpec(
            id = "ledger",
            displayName = "Ledger",
            brandColorArgb = 0xFFE5E5EA,
            aliases = listOf("ledger", "ledger live"),
            domainKeywords = listOf("ledger.com"),
            layers = listOf(
                BrandVectorLayer("M4 4h5v3H7v2H4V4zm11 0h5v5h-3V7h-2V4zM4 15h3v2h2v3H4v-5zm13 0h3v5h-5v-3h2v-2z", 0xFFF6EDE4),
                BrandVectorLayer("M10 9.5h2v5h3v1.5h-5V9.5z", 0xFFFF883E)
            )
        ),
        BrandIconSpec(
            id = "trezor",
            displayName = "Trezor",
            brandColorArgb = 0xFF00854D,
            aliases = listOf("trezor"),
            domainKeywords = listOf("trezor.io"),
            layers = listOf(
                BrandVectorLayer("M8 9V7a4 4 0 0 1 8 0v2", 0xFF00B86B, isStroke = true, strokeWidth = 2.2f),
                BrandVectorLayer("M5.5 9h13v8.5L12 21l-6.5-3.5V9z", 0xFF00854D)
            )
        ),
        BrandIconSpec(
            id = "metamask",
            displayName = "MetaMask",
            brandColorArgb = 0xFFF6851B,
            aliases = listOf("metamask"),
            domainKeywords = listOf("metamask.io"),
            layers = listOf(
                BrandVectorLayer("M19.5 4L13 8.8l1.2-2.9L19.5 4zM4.5 4l6.4 4.9L9.8 5.9 4.5 4z", 0xFFE2761B),
                BrandVectorLayer("M17 15.5l-1.7 2.6 3.7 1 1-3.5-3-.1zM4 15.6l1 3.5 3.7-1-1.7-2.6-3 .1z", 0xFFE4761B),
                BrandVectorLayer("M8.8 11.2L7.7 13l3.7.2-.1-4-2.5 2zm6.4 0l-2.6-2-.1 4 3.7-.2-1-1.8z", 0xFFF6851B),
                BrandVectorLayer("M8.7 18.1l2.2-1.1-1.9-1.5-.3 2.6zm4.4-1.1l2.2 1.1-.3-2.6-1.9 1.5z", 0xFFD7C1B3)
            )
        ),
        BrandIconSpec(
            id = "phantom",
            displayName = "Phantom",
            brandColorArgb = 0xFFAB9FF2,
            aliases = listOf("phantom", "phantom wallet"),
            domainKeywords = listOf("phantom.app"),
            layers = listOf(
                BrandVectorLayer("M12 3.5c-4.7 0-8 3.6-8 8.4 0 3.7 1.6 6.8 3 6.8 1 0 1.4-1.4 2.4-1.4s1.5 1.4 2.6 1.4 1.6-1.4 2.6-1.4 1.4 1.4 2.4 1.4c1.4 0 3-3.1 3-6.8 0-4.8-3.3-8.4-8-8.4z", 0xFFAB9FF2),
                BrandVectorLayer("M9.5 10.5a1.2 1.5 0 1 0 0 3 1.2 1.5 0 0 0 0-3zm5 0a1.2 1.5 0 1 0 0 3 1.2 1.5 0 0 0 0-3z", 0xFF1F1638)
            )
        ),
        // ---- Finance & Payments ----
        BrandIconSpec(
            id = "paypal",
            displayName = "PayPal",
            brandColorArgb = 0xFF0070BA,
            aliases = listOf("paypal", "باي بال", "بايبال"),
            domainKeywords = listOf("paypal.com"),
            layers = listOf(
                BrandVectorLayer("M8.2 4h5.6c2.6 0 4.2 1.3 3.8 3.9-.4 2.7-2.2 4.1-4.8 4.1H10.5l-.8 5H6.2L8.2 4z", 0xFF0070BA),
                BrandVectorLayer("M10.5 7.5h4.8c2.2 0 3.5 1.1 3.2 3.3-.4 2.3-1.9 3.5-4.1 3.5h-2l-.7 4.7H8.5l2-11.5z", 0xFF003087)
            )
        ),
        BrandIconSpec(
            id = "stripe",
            displayName = "Stripe",
            brandColorArgb = 0xFF635BFF,
            aliases = listOf("stripe", "سترايب"),
            domainKeywords = listOf("stripe.com"),
            layers = listOf(
                BrandVectorLayer("M4 5.5A1.5 1.5 0 0 1 5.5 4h13A1.5 1.5 0 0 1 20 5.5v13a1.5 1.5 0 0 1-1.5 1.5h-13A1.5 1.5 0 0 1 4 18.5v-13z", 0xFF635BFF),
                BrandVectorLayer("M11.6 10.1c0-.6.5-.9 1.4-.9 1.2 0 2.7.4 3.9 1V7.4c-1.3-.5-2.6-.7-3.9-.7-3.2 0-5.3 1.7-5.3 4.4 0 4.3 5.9 3.6 5.9 5.5 0 .7-.6 1-1.5 1-1.3 0-3-.5-4.3-1.3v2.9c1.5.6 2.9.9 4.3.9 3.3 0 5.5-1.6 5.5-4.4 0-4.6-6-3.8-6-5.6z", 0xFFFFFFFF)
            )
        ),
        BrandIconSpec(
            id = "wise",
            displayName = "Wise",
            brandColorArgb = 0xFF9FE870,
            aliases = listOf("wise", "transferwise", "وايز"),
            domainKeywords = listOf("wise.com", "transferwise.com"),
            layers = listOf(
                BrandVectorLayer("M8.2 5l2.8 3.6L6.8 12h6.8l-1.2 2.4H4l4.5-4L5.5 6.8 8.2 5zm6.5 0h5.2L14 19.5h-3.1L16 7.4h-2.5L14.7 5z", 0xFF9FE870)
            )
        ),
        BrandIconSpec(
            id = "revolut",
            displayName = "Revolut",
            brandColorArgb = 0xFF0075EB,
            aliases = listOf("revolut", "ريفولوت"),
            domainKeywords = listOf("revolut.com"),
            layers = listOf(
                BrandVectorLayer("M6 4h6.8c3 0 5 1.7 5 4.4 0 2.2-1.3 3.7-3.4 4.2l3.8 7.4h-3.5l-3.4-7H9v7H6V4zm3 2.5v4h3.5c1.5 0 2.4-.8 2.4-2s-.9-2-2.4-2H9z", 0xFFF6EDE4)
            )
        ),
        BrandIconSpec(
            id = "payoneer",
            displayName = "Payoneer",
            brandColorArgb = 0xFFFF4800,
            aliases = listOf("payoneer", "بايونير"),
            domainKeywords = listOf("payoneer.com"),
            layers = listOf(
                BrandVectorLayer("M12 3.5a8.5 8.5 0 1 0 0 17 8.5 8.5 0 0 0 0-17z", 0xFFFF4800, isStroke = true, strokeWidth = 3.2f)
            )
        ),
        BrandIconSpec(
            id = "skrill",
            displayName = "Skrill",
            brandColorArgb = 0xFF811E68,
            aliases = listOf("skrill"),
            domainKeywords = listOf("skrill.com"),
            layers = listOf(
                BrandVectorLayer("M16.2 8.2c-1.1-.6-2.5-.9-4-.9-2.8 0-4.7 1.3-4.7 3.3 0 1.9 1.3 2.7 3.6 3.2 1.6.4 2.1.7 2.1 1.4 0 .7-.7 1.1-1.9 1.1-1.3 0-2.6-.4-3.7-1.1v2.9c1.2.6 2.5.9 4 .9 3 0 5-1.3 5-3.5 0-1.9-1.2-2.8-3.5-3.3-1.7-.4-2.2-.7-2.2-1.3 0-.6.6-1 1.6-1 1.2 0 2.3.3 3.3.8l.4-2.5z", 0xFFD145AB)
            )
        ),
        BrandIconSpec(
            id = "cashapp",
            displayName = "Cash App",
            brandColorArgb = 0xFF00D632,
            aliases = listOf("cashapp", "cash app", "square"),
            domainKeywords = listOf("cash.app", "squareup.com"),
            layers = listOf(
                BrandVectorLayer("M6 3h12a3 3 0 0 1 3 3v12a3 3 0 0 1-3 3H6a3 3 0 0 1-3-3V6a3 3 0 0 1 3-3z", 0xFF00D632),
                BrandVectorLayer("M12 6.2v11.6M15.2 9.2c-.8-.6-1.8-.9-3-.9-1.5 0-2.5.7-2.5 1.7 0 2.2 5.7 1.4 5.7 4 0 1.1-1.1 1.9-2.8 1.9-1.3 0-2.4-.4-3.3-1", 0xFFFFFFFF, isStroke = true, strokeWidth = 2f)
            )
        ),
        BrandIconSpec(
            id = "robinhood",
            displayName = "Robinhood",
            brandColorArgb = 0xFF00C805,
            aliases = listOf("robinhood"),
            domainKeywords = listOf("robinhood.com"),
            layers = listOf(
                BrandVectorLayer("M18 3.5C13 4.8 9 9.5 7.2 15.5l-1.5 5 1.5-.8c2.6-1.4 4.8-2.6 6.2-4.6-1.8.4-3.2.2-3.2.2 3-1.8 5.2-4.2 6.4-7.2-1.4.4-2.5.3-2.5.3C16.2 6.6 17.4 5 18 3.5z", 0xFF00C805)
            )
        ),
        BrandIconSpec(
            id = "ibkr",
            displayName = "Interactive Brokers",
            brandColorArgb = 0xFFD81B2B,
            aliases = listOf("ibkr", "interactive brokers"),
            domainKeywords = listOf("interactivebrokers.com"),
            layers = listOf(
                BrandVectorLayer("M9.5 3.5v17l7.5-4.3-7.5-4.2 5.5-3.2-5.5-5.3z", 0xFFD81B2B),
                BrandVectorLayer("M6.5 17a1.8 1.8 0 1 0 0 3.6 1.8 1.8 0 0 0 0-3.6z", 0xFFD81B2B)
            )
        ),
        // ---- Gaming ----
        BrandIconSpec(
            id = "steam",
            displayName = "Steam",
            brandColorArgb = 0xFF66C0F4,
            aliases = listOf("steam", "steampowered", "steam guard", "valve", "ستيم"),
            domainKeywords = listOf("steampowered.com", "steamcommunity.com"),
            layers = listOf(
                BrandVectorLayer("M12 2.5a9.5 9.5 0 1 0 0 19 9.5 9.5 0 0 0 0-19z", 0xFF1B3A5C),
                BrandVectorLayer("M14.5 6.8a3.2 3.2 0 1 0 0 6.4 3.2 3.2 0 0 0 0-6.4zm-6 6.2a2.5 2.5 0 1 0 0 5 2.5 2.5 0 0 0 0-5z", 0xFF66C0F4, isStroke = true, strokeWidth = 1.9f),
                BrandVectorLayer("M9.5 13.5l3.2-2.8M3.2 12.5l4.2 2", 0xFFFFFFFF, isStroke = true, strokeWidth = 2.2f)
            )
        ),
        BrandIconSpec(
            id = "epicgames",
            displayName = "Epic Games",
            brandColorArgb = 0xFFE5E5EA,
            aliases = listOf("epic", "epic games", "epicgames", "fortnite", "ايبيك قيمز"),
            domainKeywords = listOf("epicgames.com"),
            layers = listOf(
                BrandVectorLayer("M5 3.5h14v13l-7 4.2-7-4.2v-13z", 0xFF2B2B2E, isStroke = true, strokeWidth = 1.8f),
                BrandVectorLayer("M8.5 7h7v2h-4.5v1.8h3.8v2h-3.8v1.8h4.5v2h-7V7z", 0xFFF6EDE4)
            )
        ),
        BrandIconSpec(
            id = "playstation",
            displayName = "PlayStation",
            brandColorArgb = 0xFF0070CC,
            aliases = listOf("playstation", "psn", "sony", "ps5", "ps4", "بلايستيشن"),
            domainKeywords = listOf("playstation.com", "sonyentertainmentnetwork.com"),
            layers = listOf(
                BrandVectorLayer("M10.3 4.5v15l2.8.9V7.8c0-.9.5-1.3 1.2-1 .9.3 1.3 1.1 1.3 2.1 0 1.4-.6 2.1-1.5 1.8v2.5c2 .6 3.7-.3 3.7-3.4 0-2.7-1.4-4.2-4-5-1.3-.4-2.5-.5-3.5-.3z", 0xFF0070CC),
                BrandVectorLayer("M3.5 16.4c0 1.1 1.6 1.8 4 1.5l2.2-.7v-2l-2 .7c-1.1.3-2 .1-2-.4s.7-.9 1.6-1.2l2.4-.8v-2l-3.6 1.2c-1.8.6-2.6 1.7-2.6 3.7zm10.2-.2l2 .7c1.2.4 2.4.2 3.4-.3 1.3-.6 1.5-1.6.1-2.1-1-.4-2.1-.4-3.3 0l-2.2.7v2z", 0xFF4CA6FF)
            )
        ),
        BrandIconSpec(
            id = "xbox",
            displayName = "Xbox",
            brandColorArgb = 0xFF107C10,
            aliases = listOf("xbox", "xbox live", "اكس بوكس"),
            domainKeywords = listOf("xbox.com", "xboxlive.com"),
            layers = listOf(
                BrandVectorLayer("M12 2.5a9.5 9.5 0 1 0 0 19 9.5 9.5 0 0 0 0-19z", 0xFF107C10),
                BrandVectorLayer("M6.5 6.5c2.2 1.2 4.3 3.2 5.5 5.5 1.2-2.3 3.3-4.3 5.5-5.5M5.8 17.5c1.5-2.3 3.6-4.3 6.2-5.5 2.6 1.2 4.7 3.2 6.2 5.5", 0xFFFFFFFF, isStroke = true, strokeWidth = 2f)
            )
        ),
        BrandIconSpec(
            id = "nintendo",
            displayName = "Nintendo",
            brandColorArgb = 0xFFE60012,
            aliases = listOf("nintendo", "switch", "نينتندو"),
            domainKeywords = listOf("nintendo.com", "nintendo.net"),
            layers = listOf(
                BrandVectorLayer("M7.5 4h3.2v16H7.5A3.5 3.5 0 0 1 4 16.5v-9A3.5 3.5 0 0 1 7.5 4z", 0xFFE60012, isStroke = true, strokeWidth = 2f),
                BrandVectorLayer("M13.3 4h3.2A3.5 3.5 0 0 1 20 7.5v9a3.5 3.5 0 0 1-3.5 3.5h-3.2V4z", 0xFFE60012),
                BrandVectorLayer("M7.5 8.5a1.2 1.2 0 1 0 0 2.4 1.2 1.2 0 0 0 0-2.4z", 0xFFE60012),
                BrandVectorLayer("M16.5 13a1.3 1.3 0 1 0 0 2.6 1.3 1.3 0 0 0 0-2.6z", 0xFFFFFFFF)
            )
        ),
        BrandIconSpec(
            id = "ubisoft",
            displayName = "Ubisoft",
            brandColorArgb = 0xFF0070FF,
            aliases = listOf("ubisoft", "uplay", "يوبي سوفت"),
            domainKeywords = listOf("ubisoft.com"),
            layers = listOf(
                BrandVectorLayer("M12 3.5a8.5 8.5 0 1 0 8.5 8.5c0-3.8-2.6-6.2-6-6.2-2.8 0-4.8 1.9-4.8 4.4 0 2.2 1.6 3.8 3.6 3.8 1.6 0 2.8-1.1 2.8-2.5 0-1.2-.9-2-2-2", 0xFF3390FF, isStroke = true, strokeWidth = 2.2f)
            )
        ),
        BrandIconSpec(
            id = "ea",
            displayName = "EA",
            brandColorArgb = 0xFFFF4747,
            aliases = listOf("ea", "electronic arts", "origin"),
            domainKeywords = listOf("ea.com", "origin.com"),
            layers = listOf(
                BrandVectorLayer("M4.5 9h6v2H6.5v1.5h3.5v2H6.5V16h4v2h-6V9zm9.8 0h2.4l3.5 9h-2.3l-.7-2h-3.4l-.7 2H10.8l3.5-9zm1.2 2.7l-1.1 2.8h2.2l-1.1-2.8z", 0xFFFF4747)
            )
        ),
        BrandIconSpec(
            id = "riotgames",
            displayName = "Riot Games",
            brandColorArgb = 0xFFD32936,
            aliases = listOf("riot", "riot games", "riotgames", "valorant", "league of legends"),
            domainKeywords = listOf("riotgames.com", "playvalorant.com", "leagueoflegends.com"),
            layers = listOf(
                BrandVectorLayer("M4 8.5L13.5 4l6.5 4.2-2 8.8-5.5 2.5-1.5-4.5-2.5 3.5L5.5 17 4 8.5z", 0xFFD32936),
                BrandVectorLayer("M8 10.5l1.5 3.5M11.5 9l1.2 4.5M15 8.5l.8 4.5", 0xFFFFFFFF, isStroke = true, strokeWidth = 1.6f)
            )
        ),
        BrandIconSpec(
            id = "battlenet",
            displayName = "Battle.net",
            brandColorArgb = 0xFF00AEFF,
            aliases = listOf("battlenet", "battle.net", "blizzard", "بليزارد"),
            domainKeywords = listOf("battle.net", "blizzard.com"),
            layers = listOf(
                BrandVectorLayer("M12 4.5c4.5 0 8 2.2 8 4.8 0 1.4-.9 2.6-2.5 3.4", 0xFF00AEFF, isStroke = true, strokeWidth = 1.9f),
                BrandVectorLayer("M17.5 16.5c-2.2 3.8-6 5.5-8.2 4.2-1.2-.7-1.7-2.2-1.5-4", 0xFF00AEFF, isStroke = true, strokeWidth = 1.9f),
                BrandVectorLayer("M6.5 16.5c-2.2-3.8-2.2-7.8 0-9.1 1.2-.7 2.8-.4 4.3.7", 0xFF00AEFF, isStroke = true, strokeWidth = 1.9f),
                BrandVectorLayer("M12 10.5a1.5 1.5 0 1 0 0 3 1.5 1.5 0 0 0 0-3z", 0xFFFFFFFF)
            )
        ),
        BrandIconSpec(
            id = "roblox",
            displayName = "Roblox",
            brandColorArgb = 0xFFE5E5EA,
            aliases = listOf("roblox", "روبلوكس"),
            domainKeywords = listOf("roblox.com"),
            layers = listOf(
                BrandVectorLayer("M7.2 3.2l13.6 3.6-3.6 13.6L3.6 16.8 7.2 3.2zm3.4 7.4l-.8 3 3 .8.8-3-3-.8z", 0xFFF6EDE4, isEvenOdd = true)
            )
        ),
        BrandIconSpec(
            id = "minecraft",
            displayName = "Minecraft",
            brandColorArgb = 0xFF62B47A,
            aliases = listOf("minecraft", "mojang", "ماينكرافت"),
            domainKeywords = listOf("minecraft.net", "mojang.com"),
            layers = listOf(
                BrandVectorLayer("M4 4h16v16H4z", 0xFF62B47A),
                BrandVectorLayer("M6.5 7.5h3.5v3.5H6.5zM14 7.5h3.5v3.5H14zM10 11h4v2h1.5v4.5h-2v-2h-3v2h-2V13H10v-2z", 0xFF1A291E)
            )
        ),
        BrandIconSpec(
            id = "rockstar",
            displayName = "Rockstar Games",
            brandColorArgb = 0xFFFCAB10,
            aliases = listOf("rockstar", "rockstar games", "social club"),
            domainKeywords = listOf("rockstargames.com"),
            layers = listOf(
                BrandVectorLayer("M4 4h16v16H4z", 0xFFFCAB10),
                BrandVectorLayer("M7 16V7.5h4.5c1.8 0 2.8.8 2.8 2.2 0 1.1-.7 1.8-1.8 2.1l1.8 4.2h-2.5l-1.5-3.8H9.2V16H7zm9 1l.9-1.9.9 1.9 2.1.3-1.5 1.4.4 2-1.8-1-1.8 1 .4-2-1.5-1.4 1.9-.3z", 0xFF111111)
            )
        ),
        // ---- Security, Password Managers & VPNs ----
        BrandIconSpec(
            id = "onepassword",
            displayName = "1Password",
            brandColorArgb = 0xFF0094F5,
            aliases = listOf("1password", "onepassword"),
            domainKeywords = listOf("1password.com"),
            layers = listOf(
                BrandVectorLayer("M12 2.5a9.5 9.5 0 1 0 0 19 9.5 9.5 0 0 0 0-19zm0 15.5a6 6 0 1 1 0-12 6 6 0 0 1 0 12z", 0xFF0094F5, isEvenOdd = true),
                BrandVectorLayer("M10.8 7.5h2.4v9h-2.4z", 0xFFFFFFFF)
            )
        ),
        BrandIconSpec(
            id = "bitwarden",
            displayName = "Bitwarden",
            brandColorArgb = 0xFF175DDC,
            aliases = listOf("bitwarden", "بيت واردن"),
            domainKeywords = listOf("bitwarden.com"),
            layers = listOf(
                BrandVectorLayer("M4.5 4h15v8.5c0 4.5-3.2 7.8-7.5 9.5-4.3-1.7-7.5-5-7.5-9.5V4z", 0xFF175DDC),
                BrandVectorLayer("M12 6v13.8c3.1-1.4 5.3-4 5.3-7.3V6H12z", 0xFFFFFFFF)
            )
        ),
        BrandIconSpec(
            id = "dashlane",
            displayName = "Dashlane",
            brandColorArgb = 0xFF0E353D,
            aliases = listOf("dashlane"),
            domainKeywords = listOf("dashlane.com"),
            layers = listOf(
                BrandVectorLayer("M5 4h9a6 6 0 0 1 0 12H5V4z", 0xFF14C293),
                BrandVectorLayer("M8 8h5a2 2 0 0 1 0 4H8V8z", 0xFF0E353D)
            )
        ),
        BrandIconSpec(
            id = "lastpass",
            displayName = "LastPass",
            brandColorArgb = 0xFFD32D27,
            aliases = listOf("lastpass"),
            domainKeywords = listOf("lastpass.com"),
            layers = listOf(
                BrandVectorLayer("M6 10a2 2 0 1 0 0 4 2 2 0 0 0 0-4zm5 0a2 2 0 1 0 0 4 2 2 0 0 0 0-4zm5 0a2 2 0 1 0 0 4 2 2 0 0 0 0-4z", 0xFFD32D27),
                BrandVectorLayer("M19.5 7.5v9", 0xFFD32D27, isStroke = true, strokeWidth = 2.2f)
            )
        ),
        BrandIconSpec(
            id = "nordvpn",
            displayName = "NordVPN",
            brandColorArgb = 0xFF4687FF,
            aliases = listOf("nordvpn", "nord", "nordpass"),
            domainKeywords = listOf("nordvpn.com", "nordaccount.com"),
            layers = listOf(
                BrandVectorLayer("M12 3.5a8.5 8.5 0 0 0-6.8 13.6l3.3-5.6 2.5 3.6 2-3.2 2.5 4.2 3.3-5.4A8.5 8.5 0 0 0 12 3.5z", 0xFF4687FF)
            )
        ),
        BrandIconSpec(
            id = "mullvad",
            displayName = "Mullvad",
            brandColorArgb = 0xFFFFCD00,
            aliases = listOf("mullvad", "mullvad vpn"),
            domainKeywords = listOf("mullvad.net"),
            layers = listOf(
                BrandVectorLayer("M12 3.5a8.5 8.5 0 1 0 0 17 8.5 8.5 0 0 0 0-17z", 0xFF294D73),
                BrandVectorLayer("M7.5 14.5c1.5-3 3-4.5 4.5-4.5s3 1.5 4.5 4.5", 0xFFFFCD00, isStroke = true, strokeWidth = 2.4f)
            )
        ),
        BrandIconSpec(
            id = "expressvpn",
            displayName = "ExpressVPN",
            brandColorArgb = 0xFFDA3940,
            aliases = listOf("expressvpn"),
            domainKeywords = listOf("expressvpn.com"),
            layers = listOf(
                BrandVectorLayer("M12 3.5a8.5 8.5 0 1 0 0 17 8.5 8.5 0 0 0 0-17z", 0xFFDA3940),
                BrandVectorLayer("M8 10h6M8 12h4.5M8 14h6", 0xFFFFFFFF, isStroke = true, strokeWidth = 1.8f)
            )
        ),
        BrandIconSpec(
            id = "surfshark",
            displayName = "Surfshark",
            brandColorArgb = 0xFF1E9E9E,
            aliases = listOf("surfshark"),
            domainKeywords = listOf("surfshark.com"),
            layers = listOf(
                BrandVectorLayer("M5 17C6 9 11 5 18 4c-2 4.5-1.8 9.5.5 14-3.8-2.2-8.2-2.5-13.5-1z", 0xFF1EC8C8)
            )
        ),
        BrandIconSpec(
            id = "okta",
            displayName = "Okta",
            brandColorArgb = 0xFF007DC1,
            aliases = listOf("okta"),
            domainKeywords = listOf("okta.com"),
            layers = listOf(
                BrandVectorLayer("M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z", 0xFF007DC1, isStroke = true, strokeWidth = 4.2f)
            )
        ),
        BrandIconSpec(
            id = "auth0",
            displayName = "Auth0",
            brandColorArgb = 0xFFEB5424,
            aliases = listOf("auth0"),
            domainKeywords = listOf("auth0.com"),
            layers = listOf(
                BrandVectorLayer("M16.5 4h-9L5 11.5 12 20l7-8.5L16.5 4z", 0xFFEB5424),
                BrandVectorLayer("M12 7.5l1.1 3.3h3.4l-2.8 2 1.1 3.2L12 14l-2.8 2 1.1-3.2-2.8-2h3.4L12 7.5z", 0xFFFFFFFF)
            )
        ),
        BrandIconSpec(
            id = "jumpcloud",
            displayName = "JumpCloud",
            brandColorArgb = 0xFF28B5A8,
            aliases = listOf("jumpcloud"),
            domainKeywords = listOf("jumpcloud.com"),
            layers = listOf(
                BrandVectorLayer("M12 3l8 4.6v8.8L12 21l-8-4.6V7.6L12 3z", 0xFF28B5A8, isStroke = true, strokeWidth = 2.2f),
                BrandVectorLayer("M12 8.5a3.5 3.5 0 1 0 0 7 3.5 3.5 0 0 0 0-7z", 0xFF28B5A8)
            )
        )
    )
}
