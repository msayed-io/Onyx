package com.example.brandicons

import com.example.model.OnyxAccount
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Offline, privacy-preserving brand recognition & vector icon registry (>150 built-in services).
 * Performs deterministic multi-tier matching locally with zero network requests:
 *  1. Exact normalized match on issuer (primary brand id & displayName take precedence over secondary aliases).
 *  2. Domain / URL host extraction & registrable subdomain stripping on issuer.
 *  3. Word-boundary token matching on issuer (short <=2-char aliases require whole-token or exact host match).
 *  4. Fallback to email domain in accountName (e.g. @gmail.com -> Google, @proton.me -> Proton).
 */
object BrandIconRegistry {

    val allBrands: List<BrandIconSpec> =
        BrandCatalogTech.brands +
            BrandCatalogDev.brands +
            BrandCatalogSocial.brands +
            BrandCatalogFinanceGaming.brands

    private val brandById: Map<String, BrandIconSpec> = allBrands.associateBy { it.id }

    private val exactIssuerIndex: Map<String, BrandIconSpec>
    private val domainIndex: Map<String, BrandIconSpec>
    private val tokenIndex: Map<String, BrandIconSpec>
    private val longAliases: List<Pair<String, BrandIconSpec>>

    private val NULL_SENTINEL = Any()
    private val matchCache = ConcurrentHashMap<String, Any>()

    private val KNOWN_TWO_LEVEL_TLDS = setOf(
        "co.uk", "org.uk", "ac.uk", "gov.uk",
        "com.au", "com.br", "com.sa", "com.eg", "co.jp", "co.kr", "co.in"
    )

    init {
        val exact = HashMap<String, BrandIconSpec>(allBrands.size * 6)
        val domains = HashMap<String, BrandIconSpec>(allBrands.size * 4)
        val tokens = HashMap<String, BrandIconSpec>(allBrands.size * 6)
        val substrings = ArrayList<Pair<String, BrandIconSpec>>(allBrands.size * 4)

        // Pass 1: Primary id & displayName have highest priority (e.g. YouTube wins over Google's alias).
        for (brand in allBrands) {
            val normId = normalizeKey(brand.id)
            val normDisplay = normalizeKey(brand.displayName)
            if (normId.isNotEmpty()) {
                exact.putIfAbsent(normId, brand)
                tokens.putIfAbsent(normId, brand)
            }
            if (normDisplay.isNotEmpty()) {
                exact.putIfAbsent(normDisplay, brand)
                tokens.putIfAbsent(normDisplay, brand)
                if (normDisplay.length >= 4) {
                    substrings.add(normDisplay to brand)
                }
            }
        }

        // Pass 2: Explicit domainKeywords get registered in domainIndex (and exact without TLD if unambiguous).
        for (brand in allBrands) {
            for (rawDomain in brand.domainKeywords) {
                val host = extractHost(rawDomain) ?: normalizeKey(rawDomain)
                if (host.isNotEmpty()) {
                    domains.putIfAbsent(host, brand)
                    exact.putIfAbsent(host, brand)
                }
            }
        }

        // Pass 3: Aliases registered with putIfAbsent so primary brand identities always win.
        for (brand in allBrands) {
            for (rawAlias in brand.aliases) {
                val normAlias = normalizeKey(rawAlias)
                if (normAlias.isEmpty()) continue
                exact.putIfAbsent(normAlias, brand)
                if (normAlias.contains('.')) {
                    domains.putIfAbsent(normAlias, brand)
                }
                tokens.putIfAbsent(normAlias, brand)
                if (normAlias.length >= 4) {
                    substrings.add(normAlias to brand)
                }
            }
        }

        exactIssuerIndex = exact
        domainIndex = domains
        tokenIndex = tokens
        // Sort longer phrases first so "microsoft 365" or "google cloud" wins over shorter fragments.
        longAliases = substrings
            .distinctBy { "${it.first}::${it.second.id}" }
            .sortedByDescending { it.first.length }
    }

    fun findById(id: String): BrandIconSpec? = brandById[id]

    fun match(account: OnyxAccount): BrandIconSpec? =
        match(issuer = account.issuer, accountName = account.accountName)

    fun match(issuer: String, accountName: String = ""): BrandIconSpec? {
        val rawIssuer = issuer.trim()
        val rawAccount = accountName.trim()
        if (rawIssuer.isEmpty() && rawAccount.isEmpty()) return null

        val cacheKey = "${rawIssuer.lowercase(Locale.ROOT)}\u0000${rawAccount.lowercase(Locale.ROOT)}"
        matchCache[cacheKey]?.let { cached ->
            return if (cached === NULL_SENTINEL) null else cached as BrandIconSpec
        }

        val resolved = resolveUncached(rawIssuer, rawAccount)
        if (matchCache.size < 2048) {
            matchCache[cacheKey] = resolved ?: NULL_SENTINEL
        }
        return resolved
    }

    private fun resolveUncached(rawIssuer: String, rawAccount: String): BrandIconSpec? {
        if (rawIssuer.isNotEmpty()) {
            val normIssuer = normalizeKey(rawIssuer)

            // 1. Exact normalized issuer match (handles "GitHub", "X", "EA", "Binance", "جوجل", etc.)
            exactIssuerIndex[normIssuer]?.let { return it }

            // Also try collapsed form without spaces/punctuation (e.g. "One Drive" -> "onedrive")
            val collapsedIssuer = normIssuer.replace(" ", "")
            if (collapsedIssuer.length >= 3) {
                exactIssuerIndex[collapsedIssuer]?.let { return it }
            }

            // 2. Domain / URL host lookup on issuer (e.g. "https://accounts.google.com/v3", "signin.aws.amazon.com")
            matchByHostOrDomain(rawIssuer)?.let { return it }

            // 3. Token / word-boundary lookup on issuer (safe even for 2-char tokens like "cf", "ea", "yt", "fb")
            val issuerTokens = tokenize(normIssuer)
            for (token in issuerTokens) {
                tokenIndex[token]?.let { return it }
            }

            // Adjacent token bigrams (e.g. "Google Cloud Console" -> "google cloud")
            for (i in 0 until issuerTokens.size - 1) {
                val bigram = "${issuerTokens[i]} ${issuerTokens[i + 1]}"
                exactIssuerIndex[bigram]?.let { return it }
            }

            // 4. Safe word-bounded substring search for aliases >= 4 chars (e.g. "MyGitHubEnterprise" or "GitLab-Prod")
            if (normIssuer.length >= 4) {
                for ((alias, brand) in longAliases) {
                    if (containsWordOrSegment(normIssuer, alias)) {
                        return brand
                    }
                }
            }
        }

        // 5. Fallback: email domain in accountName (e.g. "user@gmail.com", "admin@proton.me")
        inferIssuerFromAccount(rawAccount)?.let { return it }
        if (!rawAccount.contains('@') && rawAccount.contains('.')) {
            matchByHostOrDomain(rawAccount)?.let { return it }
        }

        return null
    }

    /**
     * Deterministically infers the service/provider from an account email's domain
     * using verified domain keywords (e.g., `user@gmail.com` -> Google, `dev@proton.me` -> Proton).
     * Never guesses from plain usernames or unrecognized private domains.
     */
    fun inferIssuerFromAccount(accountName: String): BrandIconSpec? {
        val raw = accountName.trim()
        if (raw.isEmpty()) return null
        val hostCandidate = when {
            raw.contains('@') -> raw.substringAfterLast('@').trim()
            raw.contains('.') && !raw.contains(' ') -> raw
            else -> return null
        }
        val host = extractHost(hostCandidate) ?: return null
        domainIndex[host]?.let { return it }
        var current = host
        while (current.contains('.')) {
            domainIndex[current]?.let { return it }
            current = current.substringAfter('.')
        }
        return null
    }

    /**
     * Fast, 100% offline autocomplete suggestions for service/issuer names (English, Arabic & domains).
     */
    fun suggestBrands(query: String, limit: Int = 5): List<BrandIconSpec> {
        val norm = normalizeKey(query)
        if (norm.isEmpty() || limit <= 0) return emptyList()
        if (norm.length == 1) {
            return exactIssuerIndex[norm]?.let { listOf(it) } ?: emptyList()
        }
        val collapsed = norm.replace(" ", "")

        val scored = ArrayList<Pair<Int, BrandIconSpec>>()
        for (brand in allBrands) {
            val normDisplay = normalizeKey(brand.displayName)
            val normId = normalizeKey(brand.id)
            val displayCollapsed = normDisplay.replace(" ", "")

            val score = when {
                normDisplay == norm || normId == norm || displayCollapsed == collapsed -> 0
                normDisplay.startsWith(norm) || normId.startsWith(norm) ||
                    (collapsed.length >= 2 && displayCollapsed.startsWith(collapsed)) -> 1
                brand.aliases.any { normalizeKey(it).startsWith(norm) } -> 2
                brand.domainKeywords.any {
                    val h = extractHost(it) ?: normalizeKey(it)
                    h.startsWith(norm)
                } -> 3
                norm.length >= 3 && (
                    normDisplay.contains(norm) ||
                        brand.aliases.any { normalizeKey(it).contains(norm) }
                    ) -> 4
                else -> -1
            }
            if (score >= 0) {
                scored.add(score to brand)
            }
        }

        return scored
            .sortedWith(compareBy<Pair<Int, BrandIconSpec>> { it.first }
                .thenBy { it.second.displayName.length }
                .thenBy { it.second.displayName })
            .take(limit)
            .map { it.second }
    }

    private fun matchByHostOrDomain(input: String): BrandIconSpec? {
        val host = extractHost(input) ?: return null
        domainIndex[host]?.let { return it }

        // Walk subdomains rightwards: "id.auth.github.com" -> "auth.github.com" -> "github.com"
        var current = host
        while (current.contains('.')) {
            domainIndex[current]?.let { return it }
            current = current.substringAfter('.')
        }

        // Match the registrable domain label itself (e.g. "portal.figma.io" -> "figma")
        val sld = extractSecondLevelLabel(host)
        if (sld != null && sld.length >= 3) {
            exactIssuerIndex[sld]?.let { return it }
            tokenIndex[sld]?.let { return it }
        }

        return null
    }

    private fun extractSecondLevelLabel(host: String): String? {
        val parts = host.split('.').filter { it.isNotEmpty() }
        if (parts.size < 2) return null
        val tail2 = "${parts[parts.size - 2]}.${parts.last()}"
        return if (tail2 in KNOWN_TWO_LEVEL_TLDS && parts.size >= 3) {
            parts[parts.size - 3]
        } else {
            parts[parts.size - 2]
        }
    }

    private fun extractHost(raw: String): String? {
        var s = raw.trim().lowercase(Locale.ROOT)
        if (s.isEmpty()) return null
        if (s.contains("://")) {
            s = s.substringAfter("://")
        }
        if (s.contains('@')) {
            s = s.substringAfterLast('@')
        }
        s = s.substringBefore('/').substringBefore('?').substringBefore('#').substringBefore(':')
        s = s.removePrefix("www.")
        if (!s.contains('.') || s.contains(' ')) return null
        return s.trim('.')
    }

    private fun normalizeKey(raw: String): String {
        val lower = raw.trim().lowercase(Locale.ROOT)
        val sb = StringBuilder(lower.length)
        var lastWasSpace = true
        for (ch in lower) {
            when {
                ch.isLetterOrDigit() || ch == '.' -> {
                    sb.append(ch)
                    lastWasSpace = false
                }
                else -> {
                    if (!lastWasSpace) {
                        sb.append(' ')
                        lastWasSpace = true
                    }
                }
            }
        }
        return sb.toString().trim()
    }

    private fun tokenize(normalized: String): List<String> {
        val rawParts = normalized.split(' ', '.', '-', '_', '/', ':')
        return rawParts.filter { it.isNotEmpty() }
    }

    private fun containsWordOrSegment(haystack: String, needle: String): Boolean {
        val idx = haystack.indexOf(needle)
        if (idx < 0) return false
        val beforeOk = idx == 0 || !haystack[idx - 1].isLetterOrDigit()
        val endIdx = idx + needle.length
        val afterOk = endIdx == haystack.length || !haystack[endIdx].isLetterOrDigit()
        return beforeOk && afterOk
    }
}
