package com.example.brandicons

internal object BrandCatalogDev {

    val brands: List<BrandIconSpec> = listOf(
        BrandIconSpec(
            id = "github",
            displayName = "GitHub",
            brandColorArgb = 0xFFF0F6FC,
            aliases = listOf("github", "git hub", "جيت هب", "جيتهوب", "غيت هب"),
            domainKeywords = listOf("github.com", "githubusercontent.com", "ghcr.io"),
            layers = listOf(
                BrandVectorLayer(
                    "M12 2C6.48 2 2 6.58 2 12.23c0 4.52 2.87 8.35 6.84 9.7.5.1.68-.22.68-.49 0-.24-.01-1.04-.01-1.89-2.78.62-3.37-1.21-3.37-1.21-.46-1.18-1.11-1.49-1.11-1.49-.91-.63.07-.62.07-.62 1 .07 1.53 1.05 1.53 1.05.89 1.56 2.34 1.11 2.91.85.09-.66.35-1.11.63-1.37-2.22-.26-4.56-1.14-4.56-5.06 0-1.12.39-2.03 1.03-2.75-.1-.26-.45-1.3.1-2.71 0 0 .84-.27 2.75 1.05a9.4 9.4 0 0 1 5 0c1.91-1.32 2.75-1.05 2.75-1.05.55 1.41.2 2.45.1 2.71.64.72 1.03 1.63 1.03 2.75 0 3.93-2.34 4.8-4.57 5.05.36.32.68.94.68 1.9 0 1.37-.01 2.48-.01 2.82 0 .27.18.6.69.49A10.22 10.22 0 0 0 22 12.23C22 6.58 17.52 2 12 2z",
                    0xFFF6EDE4
                )
            )
        ),
        BrandIconSpec(
            id = "gitlab",
            displayName = "GitLab",
            brandColorArgb = 0xFFFC6D26,
            aliases = listOf("gitlab", "git lab", "جيت لاب"),
            domainKeywords = listOf("gitlab.com"),
            layers = listOf(
                BrandVectorLayer("M22 13.5l-1.2-3.7-2.4-7.3c-.1-.4-.7-.4-.8 0l-2.4 7.3H8.8L6.4 2.5c-.1-.4-.7-.4-.8 0L3.2 9.8 2 13.5c-.1.4 0 .8.4 1L12 21.5l9.6-7c.4-.2.5-.6.4-1z", 0xFFFC6D26),
                BrandVectorLayer("M12 21.5l3.2-11.7H8.8L12 21.5z", 0xFFE24329),
                BrandVectorLayer("M12 21.5l9.6-7-2.8-4.7H15.2L12 21.5z", 0xFFFCA326),
                BrandVectorLayer("M12 21.5L2.4 14.5l2.8-4.7h3.6L12 21.5z", 0xFFFCA326)
            )
        ),
        BrandIconSpec(
            id = "bitbucket",
            displayName = "Bitbucket",
            brandColorArgb = 0xFF2684FF,
            aliases = listOf("bitbucket"),
            domainKeywords = listOf("bitbucket.org"),
            layers = listOf(
                BrandVectorLayer("M3.2 4.5c-.4 0-.7.4-.6.8l2.7 14c.1.4.4.7.8.7h12c.4 0 .7-.3.8-.7l2.5-14c.1-.4-.2-.8-.6-.8H3.2zm11.2 10.2H9.6l-1-4.8h6.8l-1 4.8z", 0xFF2684FF, isEvenOdd = true)
            )
        ),
        BrandIconSpec(
            id = "cloudflare",
            displayName = "Cloudflare",
            brandColorArgb = 0xFFF38020,
            aliases = listOf("cloudflare", "cf", "كلاود فلير"),
            domainKeywords = listOf("cloudflare.com", "dash.cloudflare.com"),
            layers = listOf(
                BrandVectorLayer(
                    "M16.6 17.5H6.1a3.6 3.6 0 0 1-.5-7.15A5.3 5.3 0 0 1 15.8 9a3.9 3.9 0 0 1 3.7 3.9 3.8 3.8 0 0 1-2.9 4.6z",
                    0xFFF38020
                ),
                BrandVectorLayer(
                    "M18.2 17.5h2.2a2.6 2.6 0 0 0 .3-5.18 3.4 3.4 0 0 0-3.2-2.32",
                    0xFFFAAE40
                )
            )
        ),
        BrandIconSpec(
            id = "aws",
            displayName = "AWS",
            brandColorArgb = 0xFFFF9900,
            aliases = listOf("aws", "amazon web services", "aws console", "ec2", "s3"),
            domainKeywords = listOf("aws.amazon.com", "signin.aws.amazon.com", "console.aws.amazon.com"),
            layers = listOf(
                BrandVectorLayer(
                    "M6.5 13.5l-1.5-5h1.8l1 3.5L9 8.5h1.6l1.1 3.5 1-3.5h1.7l-1.6 5h-1.6L10 10l-1.2 3.5H6.5zM15.8 13.6c-.8 0-1.5-.2-2-.5l.3-1.2c.5.3 1 .5 1.6.5.6 0 .9-.2.9-.5s-.2-.5-.9-.7c-1-.3-1.6-.8-1.6-1.6 0-.9.8-1.5 2-1.5.7 0 1.3.1 1.7.4l-.3 1.1c-.4-.2-.9-.4-1.4-.4-.5 0-.8.2-.8.5 0 .3.3.4 1 .7 1 .3 1.6.8 1.6 1.6 0 .9-.8 1.6-2.1 1.6z",
                    0xFFF6EDE4
                ),
                BrandVectorLayer(
                    "M19.5 16.5c-2.2 1.6-5.2 2.4-7.8 2.4-3.7 0-7-1.3-9.5-3.5-.2-.2 0-.4.2-.3 2.7 1.5 6 2.5 9.5 2.5 2.3 0 4.9-.5 7.2-1.5.4-.1.7.2.4.4z",
                    0xFFFF9900
                ),
                BrandVectorLayer(
                    "M20.3 15.6c-.3-.3-1.8-.1-2.5 0-.2 0-.2-.2 0-.3 1.2-.8 3.2-.6 3.4-.3.2.3-.1 2.2-1.2 3.1-.2.1-.3.1-.2-.1.2-.6.8-2 .5-2.4z",
                    0xFFFF9900
                )
            )
        ),
        BrandIconSpec(
            id = "digitalocean",
            displayName = "DigitalOcean",
            brandColorArgb = 0xFF0080FF,
            aliases = listOf("digitalocean", "digital ocean", "do"),
            domainKeywords = listOf("digitalocean.com"),
            layers = listOf(
                BrandVectorLayer("M12 20v-3.5a4.5 4.5 0 1 0-4.5-4.5H4a8 8 0 1 1 8 8z", 0xFF0080FF),
                BrandVectorLayer("M8.5 16.5H12V20H8.5z", 0xFF0080FF),
                BrandVectorLayer("M5.8 14.2H8.5v2.7H5.8z", 0xFF0080FF),
                BrandVectorLayer("M4 12h1.8v1.8H4z", 0xFF0080FF)
            )
        ),
        BrandIconSpec(
            id = "vercel",
            displayName = "Vercel",
            brandColorArgb = 0xFFE5E5EA,
            aliases = listOf("vercel", "zeit", "nextjs", "next.js"),
            domainKeywords = listOf("vercel.com", "vercel.app"),
            layers = listOf(
                BrandVectorLayer("M12 4L21.5 20H2.5L12 4z", 0xFFF6EDE4)
            )
        ),
        BrandIconSpec(
            id = "netlify",
            displayName = "Netlify",
            brandColorArgb = 0xFF00C7B7,
            aliases = listOf("netlify"),
            domainKeywords = listOf("netlify.com", "netlify.app"),
            layers = listOf(
                BrandVectorLayer("M12 3l9 9-9 9-9-9 9-9z", 0xFF00C7B7),
                BrandVectorLayer("M7.5 12h9M12 7.5v9", 0xFFFFFFFF, isStroke = true, strokeWidth = 1.8f)
            )
        ),
        BrandIconSpec(
            id = "heroku",
            displayName = "Heroku",
            brandColorArgb = 0xFF6762A6,
            aliases = listOf("heroku"),
            domainKeywords = listOf("heroku.com"),
            layers = listOf(
                BrandVectorLayer("M5 3h14a1.5 1.5 0 0 1 1.5 1.5v15A1.5 1.5 0 0 1 19 21H5a1.5 1.5 0 0 1-1.5-1.5v-15A1.5 1.5 0 0 1 5 3z", 0xFF6762A6),
                BrandVectorLayer("M8.5 18V6h2.2v4.8c1.5-.8 3.2-1 4.8-.6V18h-2.2v-5.7c-1.2-.2-2.1.2-2.6.8V18H8.5z", 0xFFFFFFFF),
                BrandVectorLayer("M13.8 6h2.3l-1.3 2.3h-2.1L13.8 6z", 0xFFFFFFFF)
            )
        ),
        BrandIconSpec(
            id = "supabase",
            displayName = "Supabase",
            brandColorArgb = 0xFF3ECF8E,
            aliases = listOf("supabase"),
            domainKeywords = listOf("supabase.com", "supabase.co"),
            layers = listOf(
                BrandVectorLayer("M13.2 21.3c-.6.7-1.7.3-1.7-.6V13h7.8c1.1 0 1.7 1.3 1 2.1l-7.1 6.2z", 0xFF3ECF8E),
                BrandVectorLayer("M10.8 2.7c.6-.7 1.7-.3 1.7.6V11H4.7c-1.1 0-1.7-1.3-1-2.1l7.1-6.2z", 0xFF249361)
            )
        ),
        BrandIconSpec(
            id = "firebase",
            displayName = "Firebase",
            brandColorArgb = 0xFFFFCA28,
            aliases = listOf("firebase"),
            domainKeywords = listOf("firebase.google.com", "firebaseapp.com"),
            layers = listOf(
                BrandVectorLayer("M5.5 17.5L8 4.2c.2-.9 1.3-1.1 1.8-.3L12.5 9 5.5 17.5z", 0xFFFFA000),
                BrandVectorLayer("M5.5 17.5l9-9.5 1.8 3.5-10.8 6z", 0xFFF57C00),
                BrandVectorLayer("M18.5 17.5L12 21.5l-6.5-4 11.1-10.3c.6-.6 1.7-.3 1.9.6v9.7z", 0xFFFFCA28)
            )
        ),
        BrandIconSpec(
            id = "docker",
            displayName = "Docker",
            brandColorArgb = 0xFF2496ED,
            aliases = listOf("docker", "docker hub", "dockerhub"),
            domainKeywords = listOf("docker.com", "hub.docker.com"),
            layers = listOf(
                BrandVectorLayer("M5 10h2.5v2.2H5zm3 0h2.5v2.2H8zm3 0h2.5v2.2H11zm-3-2.8h2.5v2.2H8zm3 0h2.5v2.2H11zm3 2.8h2.5v2.2H14zm-3-5.6h2.5v2.2H11z", 0xFF2496ED),
                BrandVectorLayer("M2.5 13h15c1.3-.3 2.3-1 2.8-2 .8.6 1.2 1.5 1 2.5 1.1.1 1.8.8 1.9 1.7-1.1.9-2.4 1.2-3.6 1.1-1.3 2.8-4.2 4.5-8 4.5-5 0-8.6-3-9.1-7.8z", 0xFF2496ED)
            )
        ),
        BrandIconSpec(
            id = "kubernetes",
            displayName = "Kubernetes",
            brandColorArgb = 0xFF326CE5,
            aliases = listOf("kubernetes", "k8s"),
            domainKeywords = listOf("kubernetes.io"),
            layers = listOf(
                BrandVectorLayer("M12 2.5l7.5 3.6 1.8 8.1-5.2 6.5H7.9L2.7 14.2 4.5 6.1 12 2.5z", 0xFF326CE5),
                BrandVectorLayer("M12 7a5 5 0 1 0 0 10 5 5 0 0 0 0-10z", 0xFFFFFFFF, isStroke = true, strokeWidth = 1.6f),
                BrandVectorLayer("M12 5v14M6 8.5l12 7M18 8.5l-12 7", 0xFFFFFFFF, isStroke = true, strokeWidth = 1.4f)
            )
        ),
        BrandIconSpec(
            id = "npm",
            displayName = "npm",
            brandColorArgb = 0xFFCB3837,
            aliases = listOf("npm", "npmjs"),
            domainKeywords = listOf("npmjs.com", "npmjs.org"),
            layers = listOf(
                BrandVectorLayer("M3 7h18v10H12v2H8.5v-2H3V7z", 0xFFCB3837),
                BrandVectorLayer("M4.8 8.8v6.4h2.5v-4.5h1.4v4.5h1.4V8.8H4.8zm6.5 0v8h2.4v-1.6h2.6V8.8h-5zm2.4 1.6h1.2v3.2h-1.2v-3.2zm3.8-1.6v6.4h2.2v-4.5h.9v4.5h1.1v-4.5h.8v4.5H20V8.8h-2.5z", 0xFFFFFFFF)
            )
        ),
        BrandIconSpec(
            id = "pypi",
            displayName = "PyPI",
            brandColorArgb = 0xFF3775A9,
            aliases = listOf("pypi", "python", "python package index"),
            domainKeywords = listOf("pypi.org", "python.org"),
            layers = listOf(
                BrandVectorLayer("M12 3c-2.8 0-4.5 1.2-4.5 3.2V8h4.6v.8H6.5C4.5 8.8 3 10.1 3 12.5s1.4 3.6 3.2 3.6H8v-2.1c0-1.7 1.3-3.1 3.1-3.1h4.6c1.5 0 2.7-1.2 2.7-2.7V6.2C18.4 4.2 16 3 12 3z", 0xFF3775A9),
                BrandVectorLayer("M12 21c2.8 0 4.5-1.2 4.5-3.2V16h-4.6v-.8h5.6c2 0 3.5-1.3 3.5-3.7s-1.4-3.6-3.2-3.6H16V10c0 1.7-1.3 3.1-3.1 3.1H8.3c-1.5 0-2.7 1.2-2.7 2.7v2C5.6 19.8 8 21 12 21z", 0xFFFFD43B)
            )
        ),
        BrandIconSpec(
            id = "jetbrains",
            displayName = "JetBrains",
            brandColorArgb = 0xFFFF318C,
            aliases = listOf("jetbrains", "intellij", "pycharm", "webstorm", "android studio"),
            domainKeywords = listOf("jetbrains.com"),
            layers = listOf(
                BrandVectorLayer("M4 4h16v16H4z", 0xFF1F1D24),
                BrandVectorLayer("M4 4l16 4-4 12L4 15V4z", 0xFFFF318C),
                BrandVectorLayer("M7.5 15.5h5.5", 0xFFFFFFFF, isStroke = true, strokeWidth = 2f)
            )
        ),
        BrandIconSpec(
            id = "figma",
            displayName = "Figma",
            brandColorArgb = 0xFFA259FF,
            aliases = listOf("figma", "فيغما", "فيجما"),
            domainKeywords = listOf("figma.com"),
            layers = listOf(
                BrandVectorLayer("M9 3h3v6H9a3 3 0 0 1 0-6z", 0xFFF24E1E),
                BrandVectorLayer("M12 3h3a3 3 0 0 1 0 6h-3V3z", 0xFFFF7262),
                BrandVectorLayer("M9 9h3v6H9a3 3 0 0 1 0-6z", 0xFFA259FF),
                BrandVectorLayer("M15 9a3 3 0 1 1 0 6 3 3 0 0 1 0-6z", 0xFF1ABCFE),
                BrandVectorLayer("M9 15h3v3a3 3 0 1 1-3-3z", 0xFF0ACF83)
            )
        ),
        BrandIconSpec(
            id = "adobe",
            displayName = "Adobe",
            brandColorArgb = 0xFFFF0000,
            aliases = listOf("adobe", "creative cloud", "photoshop", "illustrator", "ادوبي"),
            domainKeywords = listOf("adobe.com"),
            layers = listOf(
                BrandVectorLayer("M14.5 4H21v16l-6.5-16zM9.5 4H3v16L9.5 4zM12 9.8l3.8 10.2h-2.5l-1.1-3H9.5l2.5-7.2z", 0xFFFF2B2B)
            )
        ),
        BrandIconSpec(
            id = "canva",
            displayName = "Canva",
            brandColorArgb = 0xFF00C4CC,
            aliases = listOf("canva", "كانفا"),
            domainKeywords = listOf("canva.com"),
            layers = listOf(
                BrandVectorLayer("M12 2.5a9.5 9.5 0 1 0 0 19 9.5 9.5 0 0 0 0-19z", 0xFF00C4CC),
                BrandVectorLayer("M15.6 14.8c-.9 1.3-2.2 2-3.7 2-2.6 0-4.4-2-4.4-4.8s1.9-5 4.6-5c1.5 0 2.6.6 3.2 1.5l-1.5 1.2c-.5-.6-1-.9-1.7-.9-1.5 0-2.5 1.2-2.5 3.1 0 1.8.9 2.9 2.3 2.9.8 0 1.5-.4 2.1-1.2l1.6 1.2z", 0xFFFFFFFF)
            )
        ),
        BrandIconSpec(
            id = "namecheap",
            displayName = "Namecheap",
            brandColorArgb = 0xFFDE3723,
            aliases = listOf("namecheap", "نيم شيب"),
            domainKeywords = listOf("namecheap.com"),
            layers = listOf(
                BrandVectorLayer("M4 16L8.5 7l4 6.5L16.5 7 20 16l-3.8 1-1.8-4.2L11.5 17 8.5 12.2 6.8 17 4 16z", 0xFFFF5722)
            )
        ),
        BrandIconSpec(
            id = "godaddy",
            displayName = "GoDaddy",
            brandColorArgb = 0xFF1BDBDB,
            aliases = listOf("godaddy", "go daddy", "جودادي"),
            domainKeywords = listOf("godaddy.com"),
            layers = listOf(
                BrandVectorLayer("M7.5 10.5c-2.5 0-4.5 1.8-4.5 4.2 0 2.2 1.8 4 4.2 4 2.8 0 4.5-2.1 5.6-4.5 1.1-2.3 2.2-4.2 4.3-4.2 1.5 0 2.7 1.1 2.7 2.6 0 1.6-1.2 2.8-2.8 2.8-1.1 0-1.9-.6-2.2-1.4", 0xFF1BDBDB, isStroke = true, strokeWidth = 2.4f)
            )
        ),
        BrandIconSpec(
            id = "porkbun",
            displayName = "Porkbun",
            brandColorArgb = 0xFFEF7472,
            aliases = listOf("porkbun"),
            domainKeywords = listOf("porkbun.com"),
            layers = listOf(
                BrandVectorLayer("M12 4.5c-4.5 0-8 3-8 7.2 0 3.7 3.2 6.8 8 6.8s8-3.1 8-6.8c0-4.2-3.5-7.2-8-7.2z", 0xFFEF7472),
                BrandVectorLayer("M12 11a3.2 2.3 0 1 0 0 4.6 3.2 2.3 0 0 0 0-4.6z", 0xFFFFB7B2)
            )
        ),
        BrandIconSpec(
            id = "hetzner",
            displayName = "Hetzner",
            brandColorArgb = 0xFFD50C2D,
            aliases = listOf("hetzner"),
            domainKeywords = listOf("hetzner.com", "hetzner.de"),
            layers = listOf(
                BrandVectorLayer("M3.5 4h17v16h-17z", 0xFFD50C2D),
                BrandVectorLayer("M7.5 7v10M16.5 7v10M7.5 12h9", 0xFFFFFFFF, isStroke = true, strokeWidth = 2.6f)
            )
        ),
        BrandIconSpec(
            id = "linode",
            displayName = "Linode",
            brandColorArgb = 0xFF00A95C,
            aliases = listOf("linode", "akamai"),
            domainKeywords = listOf("linode.com", "akamai.com"),
            layers = listOf(
                BrandVectorLayer("M12 3l8 4.6v8.8L12 21l-8-4.6V7.6L12 3z", 0xFF00A95C),
                BrandVectorLayer("M12 7v10M7.5 14.5L12 17l4.5-2.5", 0xFFFFFFFF, isStroke = true, strokeWidth = 1.9f)
            )
        ),
        BrandIconSpec(
            id = "vultr",
            displayName = "Vultr",
            brandColorArgb = 0xFF007BFC,
            aliases = listOf("vultr"),
            domainKeywords = listOf("vultr.com"),
            layers = listOf(
                BrandVectorLayer("M3.5 5.5L12 19.5l8.5-14h-4.2L12 13.2 7.7 5.5H3.5z", 0xFF007BFC)
            )
        ),
        BrandIconSpec(
            id = "ovh",
            displayName = "OVHcloud",
            brandColorArgb = 0xFF0050D7,
            aliases = listOf("ovh", "ovhcloud"),
            domainKeywords = listOf("ovh.com", "ovhcloud.com"),
            layers = listOf(
                BrandVectorLayer("M4.5 18L9 6h3.5L8 18H4.5z", 0xFF287EFF),
                BrandVectorLayer("M12.5 18L17 6h3l-4.5 12h-3z", 0xFF6BA6FF),
                BrandVectorLayer("M9.5 14.5L13 6h2.2l-3.5 8.5H9.5z", 0xFF287EFF)
            )
        ),
        BrandIconSpec(
            id = "oracle",
            displayName = "Oracle",
            brandColorArgb = 0xFFF80000,
            aliases = listOf("oracle", "oci", "oracle cloud"),
            domainKeywords = listOf("oracle.com"),
            layers = listOf(
                BrandVectorLayer("M7.5 8h9a4 4 0 0 1 0 8h-9a4 4 0 0 1 0-8z", 0xFFF80000, isStroke = true, strokeWidth = 2.6f)
            )
        ),
        BrandIconSpec(
            id = "ibm",
            displayName = "IBM",
            brandColorArgb = 0xFF0F62FE,
            aliases = listOf("ibm", "ibm cloud"),
            domainKeywords = listOf("ibm.com"),
            layers = listOf(
                BrandVectorLayer("M4 7h16M4 10.3h16M4 13.7h16M4 17h16", 0xFF4589FF, isStroke = true, strokeWidth = 1.9f)
            )
        ),
        BrandIconSpec(
            id = "tailscale",
            displayName = "Tailscale",
            brandColorArgb = 0xFFE5E5EA,
            aliases = listOf("tailscale"),
            domainKeywords = listOf("tailscale.com"),
            layers = listOf(
                BrandVectorLayer("M6 6a1.7 1.7 0 1 0 0 3.4A1.7 1.7 0 0 0 6 6zm6 0a1.7 1.7 0 1 0 0 3.4A1.7 1.7 0 0 0 12 6zm6 0a1.7 1.7 0 1 0 0 3.4A1.7 1.7 0 0 0 18 6z", 0xFF6B6E75),
                BrandVectorLayer("M6 10.5a1.7 1.7 0 1 0 0 3.4 1.7 1.7 0 0 0 0-3.4zm6 0a1.7 1.7 0 1 0 0 3.4 1.7 1.7 0 0 0 0-3.4zm6 0a1.7 1.7 0 1 0 0 3.4 1.7 1.7 0 0 0 0-3.4z", 0xFFF6EDE4),
                BrandVectorLayer("M12 15a1.7 1.7 0 1 0 0 3.4A1.7 1.7 0 0 0 12 15z", 0xFFF6EDE4),
                BrandVectorLayer("M6 15a1.7 1.7 0 1 0 0 3.4A1.7 1.7 0 0 0 6 15zm12 0a1.7 1.7 0 1 0 0 3.4A1.7 1.7 0 0 0 18 15z", 0xFF6B6E75)
            )
        ),
        BrandIconSpec(
            id = "sentry",
            displayName = "Sentry",
            brandColorArgb = 0xFF7553FF,
            aliases = listOf("sentry", "sentry.io"),
            domainKeywords = listOf("sentry.io"),
            layers = listOf(
                BrandVectorLayer("M13.3 4.2a1.5 1.5 0 0 0-2.6 0L3.3 17.1a1.5 1.5 0 0 0 1.3 2.2h4v-2H5.6l6.4-11 4.2 7.2c-.8-.3-1.7-.5-2.6-.5v2c2 0 3.8.9 5 2.3H19.4a1.5 1.5 0 0 0 1.3-2.2L13.3 4.2z", 0xFF8B6EFF),
                BrandVectorLayer("M11 19.3h2.2v-3.5c0-1.6-1-3-2.4-3.6l-.8 1.8c.6.3 1 .9 1 1.7v3.6z", 0xFF8B6EFF)
            )
        ),
        BrandIconSpec(
            id = "datadog",
            displayName = "Datadog",
            brandColorArgb = 0xFF632CA6,
            aliases = listOf("datadog"),
            domainKeywords = listOf("datadoghq.com"),
            layers = listOf(
                BrandVectorLayer("M12 3L4.5 7.5v9L12 21l7.5-4.5v-9L12 3z", 0xFF774AA4),
                BrandVectorLayer("M9 11a1.2 1.2 0 1 0 0-2.4A1.2 1.2 0 0 0 9 11zm6 0a1.2 1.2 0 1 0 0-2.4A1.2 1.2 0 0 0 15 11zm-5.5 4.2c1.2 1 3.8 1 5 0", 0xFFFFFFFF, isStroke = false)
            )
        ),
        BrandIconSpec(
            id = "postman",
            displayName = "Postman",
            brandColorArgb = 0xFFFF6C37,
            aliases = listOf("postman"),
            domainKeywords = listOf("postman.com", "getpostman.com"),
            layers = listOf(
                BrandVectorLayer("M12 2.5a9.5 9.5 0 1 0 0 19 9.5 9.5 0 0 0 0-19z", 0xFFFF6C37),
                BrandVectorLayer("M15.5 8.5l-5.5 4 1.5 1.5 4-5.5zM9.2 15.8l2-2", 0xFFFFFFFF, isStroke = true, strokeWidth = 2f)
            )
        ),
        BrandIconSpec(
            id = "replit",
            displayName = "Replit",
            brandColorArgb = 0xFFF26207,
            aliases = listOf("replit"),
            domainKeywords = listOf("replit.com"),
            layers = listOf(
                BrandVectorLayer("M5 4h6.5a1.5 1.5 0 0 1 1.5 1.5V9H5a1.5 1.5 0 0 1-1.5-1.5v-2A1.5 1.5 0 0 1 5 4z", 0xFFF26207),
                BrandVectorLayer("M13 9h6.5A1.5 1.5 0 0 1 21 10.5v2a1.5 1.5 0 0 1-1.5 1.5H13V9z", 0xFFF26207),
                BrandVectorLayer("M5 14h8v3.5a1.5 1.5 0 0 1-1.5 1.5H5a1.5 1.5 0 0 1-1.5-1.5v-2A1.5 1.5 0 0 1 5 14z", 0xFFF26207)
            )
        ),
        BrandIconSpec(
            id = "render",
            displayName = "Render",
            brandColorArgb = 0xFF46E3B7,
            aliases = listOf("render", "render.com"),
            domainKeywords = listOf("render.com"),
            layers = listOf(
                BrandVectorLayer("M5 5h10a5 5 0 0 1 0 10H10v5H5V5z", 0xFF46E3B7),
                BrandVectorLayer("M12 10a2.5 2.5 0 1 1 5 0 2.5 2.5 0 0 1-5 0z", 0xFF121212)
            )
        ),
        BrandIconSpec(
            id = "railway",
            displayName = "Railway",
            brandColorArgb = 0xFFE5E5EA,
            aliases = listOf("railway", "railway.app"),
            domainKeywords = listOf("railway.app", "railway.com"),
            layers = listOf(
                BrandVectorLayer("M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z", 0xFFF6EDE4, isStroke = true, strokeWidth = 1.8f),
                BrandVectorLayer("M6 12.5h12M8 9.5h8l1.5 3H6.5L8 9.5zM8.5 15.5h7", 0xFFF6EDE4, isStroke = true, strokeWidth = 1.7f)
            )
        ),
        BrandIconSpec(
            id = "hashicorp",
            displayName = "HashiCorp",
            brandColorArgb = 0xFF844FBA,
            aliases = listOf("hashicorp", "terraform", "hashicorp vault", "vaultproject"),
            domainKeywords = listOf("hashicorp.com", "terraform.io", "vaultproject.io"),
            layers = listOf(
                BrandVectorLayer("M10.5 3L5 6.2v11.6l3 1.7V7.9l2.5-1.4V3zM13.5 3v3.5l2.5 1.4v11.6l3-1.7V6.2L13.5 3zM8.5 10.5v3h7v-3h-7z", 0xFF9C6ADE)
            )
        ),
        BrandIconSpec(
            id = "grafana",
            displayName = "Grafana",
            brandColorArgb = 0xFFF46800,
            aliases = listOf("grafana"),
            domainKeywords = listOf("grafana.com"),
            layers = listOf(
                BrandVectorLayer("M12 5a7 7 0 1 0 6.8 8.6", 0xFFF46800, isStroke = true, strokeWidth = 2.4f),
                BrandVectorLayer("M12 8.5a3.5 3.5 0 1 0 3.5 3.5", 0xFFFF9830, isStroke = true, strokeWidth = 2.2f)
            )
        ),
        BrandIconSpec(
            id = "synology",
            displayName = "Synology",
            brandColorArgb = 0xFF2875C6,
            aliases = listOf("synology", "synology dsm", "synology nas", "diskstation"),
            domainKeywords = listOf("synology.com"),
            layers = listOf(
                BrandVectorLayer("M6 5h12v14H6z", 0xFF2875C6, isStroke = true, strokeWidth = 2f),
                BrandVectorLayer("M9 9h6M9 12h6M9 15h3", 0xFF2875C6, isStroke = true, strokeWidth = 1.8f)
            )
        ),
        BrandIconSpec(
            id = "ubiquiti",
            displayName = "Ubiquiti",
            brandColorArgb = 0xFF006FFF,
            aliases = listOf("ubiquiti", "unifi", "ui.com"),
            domainKeywords = listOf("ui.com", "ubnt.com"),
            layers = listOf(
                BrandVectorLayer("M6 5v9a6 6 0 0 0 12 0V5h-3v9a3 3 0 0 1-6 0V5H6z", 0xFF006FFF),
                BrandVectorLayer("M6 5h3M15 5h3", 0xFF70B2FF, isStroke = true, strokeWidth = 2f)
            )
        ),
        BrandIconSpec(
            id = "homeassistant",
            displayName = "Home Assistant",
            brandColorArgb = 0xFF18BCF2,
            aliases = listOf("home assistant", "homeassistant", "hass"),
            domainKeywords = listOf("home-assistant.io"),
            layers = listOf(
                BrandVectorLayer("M12 3.5L3.5 11H6v8.5h12V11h2.5L12 3.5z", 0xFF18BCF2),
                BrandVectorLayer("M12 17v-5M12 12l-2.5-2M12 12l2.5-2", 0xFFFFFFFF, isStroke = true, strokeWidth = 1.7f)
            )
        ),
        BrandIconSpec(
            id = "twilio",
            displayName = "Twilio",
            brandColorArgb = 0xFFF22F46,
            aliases = listOf("twilio", "sendgrid"),
            domainKeywords = listOf("twilio.com", "sendgrid.com"),
            layers = listOf(
                BrandVectorLayer("M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z", 0xFFF22F46, isStroke = true, strokeWidth = 2.4f),
                BrandVectorLayer("M9.5 8a1.5 1.5 0 1 0 0 3 1.5 1.5 0 0 0 0-3zm5 0a1.5 1.5 0 1 0 0 3 1.5 1.5 0 0 0 0-3zm-5 5a1.5 1.5 0 1 0 0 3 1.5 1.5 0 0 0 0-3zm5 0a1.5 1.5 0 1 0 0 3 1.5 1.5 0 0 0 0-3z", 0xFFF22F46)
            )
        ),
        BrandIconSpec(
            id = "mailchimp",
            displayName = "Mailchimp",
            brandColorArgb = 0xFFFFE01B,
            aliases = listOf("mailchimp"),
            domainKeywords = listOf("mailchimp.com"),
            layers = listOf(
                BrandVectorLayer("M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z", 0xFFFFE01B),
                BrandVectorLayer("M8.5 10.5c1.5-2 5.5-2 7 0 .7 1 .8 2.8-.2 4-1 .8-5.6.8-6.6 0-1-1.2-.9-3-.2-4z", 0xFF241C15)
            )
        )
    )
}
